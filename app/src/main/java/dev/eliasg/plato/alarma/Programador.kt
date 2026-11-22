package dev.eliasg.plato.alarma

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.eliasg.plato.MainActivity
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.datos.Aviso
import dev.eliasg.plato.datos.Bloque
import dev.eliasg.plato.datos.contexto
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Un aviso programado: qué es y cuándo suena. */
data class Programado(val uri: Uri, val cuando: Long, val titulo: String, val esAlarma: Boolean)

object Programador {
    const val CANAL_ALARMA = "alarmas"
    const val CANAL_RECORDATORIO = "recordatorios"
    const val CANAL_SERVICIO = "servicio"

    fun crearCanales(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CANAL_ALARMA, "Alarmas", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alarmas que se apagan caminando o sacudiendo el celular"
                setSound(null, null)
                enableVibration(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CANAL_RECORDATORIO, "Comidas y bloques", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Hora de comer y comienzo de cada bloque de tu agenda"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CANAL_SERVICIO, "Modo concentración", NotificationManager.IMPORTANCE_LOW),
        )
    }

    /** Próxima vez que toca un minuto del día en alguno de los días de la semana indicados. */
    fun proxima(minuto: Int, dias: Set<Int>, desde: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        if (dias.isEmpty()) return null
        for (i in 0..7) {
            val fecha = desde.toLocalDate().plusDays(i.toLong())
            val t = fecha.atStartOfDay().plusMinutes(minuto.toLong())
            if (fecha.dayOfWeek.value in dias && t.isAfter(desde)) return t
        }
        return null
    }

    private fun ms(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Todo lo que debería sonar, en orden. */
    fun calcular(ctx: Context): List<Programado> {
        val almacen = Almacen.de(ctx)
        val lista = mutableListOf<Programado>()
        for (b in almacen.bloques().filter { it.activo }) {
            if (b.aviso != Aviso.NINGUNO || b.noMolestar) {
                proxima(b.inicio, b.dias)?.let {
                    lista += Programado(uri("bloque", b.id, "inicio"), ms(it), b.nombre, b.aviso == Aviso.ALARMA)
                }
            }
            if (b.noMolestar && b.fin != null) {
                // Si el bloque cruza la medianoche, el fin cae al día siguiente del inicio.
                val diasFin = if (b.fin <= b.inicio) b.dias.map { it % 7 + 1 }.toSet() else b.dias
                proxima(b.fin, diasFin)?.let { lista += Programado(uri("bloque", b.id, "fin"), ms(it), "Fin de ${b.nombre}", false) }
            }
        }
        // Comidas de hoy que faltan.
        contexto(ctx)?.let { c ->
            val base = c.fecha.atStartOfDay()
            val ahora = LocalDateTime.now()
            c.comidas.filter { (c.porComida[it.comida] ?: 0) == 0 }.forEach { m ->
                val t = base.plusMinutes(m.min.toLong())
                if (t.isAfter(ahora)) lista += Programado(uri("comida", m.comida.name, m.kcal.toString()), ms(t), m.comida.nombre, false)
            }
            // Rutinas de hoy que faltan.
            c.habitos.filter { it.hecho == null && it.habito.avisar }.forEach { h ->
                val t = base.plusMinutes(h.min.toLong())
                if (t.isAfter(ahora)) lista += Programado(uri("habito", h.habito.id, "x"), ms(t), h.habito.nombre, false)
            }
            // Mientras no se sepa a qué hora te levantaste, se revisa la pantalla cada 20 min
            // (de 2 a. m. a 2 p. m.) para correr las rutinas de la mañana si te levantaste a otra hora.
            if (!c.confirmado && c.fuenteDespertar != "según tu pantalla" && ahora.hour in 2..13) {
                lista += Programado(uri("revisar", "dia", "x"), ms(ahora.plusMinutes(20)), "Revisar si ya te levantaste", false)
            }
        }
        // Cada madrugada se vuelve a armar el día.
        val replan = LocalDate.now().plusDays(if (LocalDateTime.now().hour >= 2) 1 else 0).atTime(2, 5)
        lista += Programado(uri("replan", "dia", "x"), ms(replan), "Planear el día", false)
        return lista.sortedBy { it.cuando }
    }

    fun programarTodo(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val prefs = ctx.getSharedPreferences("programador", Context.MODE_PRIVATE)
        prefs.getStringSet("uris", emptySet())!!.forEach { am.cancel(pendiente(ctx, Uri.parse(it))) }

        val lista = calcular(ctx)
        val exactas = am.canScheduleExactAlarms()
        for (p in lista) {
            val pi = pendiente(ctx, p.uri)
            when {
                p.esAlarma -> {
                    val mostrar = PendingIntent.getActivity(
                        ctx, 0, Intent(ctx, MainActivity::class.java).putExtra("vista", "agenda"),
                        PendingIntent.FLAG_IMMUTABLE,
                    )
                    am.setAlarmClock(AlarmManager.AlarmClockInfo(p.cuando, mostrar), pi)
                }
                exactas -> am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.cuando, pi)
                else -> am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.cuando, pi)
            }
        }
        prefs.edit().putStringSet("uris", lista.map { it.uri.toString() }.toSet()).apply()
    }

    /** Vuelve a avisar de una rutina dentro de 15 minutos. */
    fun posponer(ctx: Context, idHabito: String) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val cuando = System.currentTimeMillis() + 15 * 60_000L
        val pi = pendiente(ctx, uri("habito", idHabito, "pospuesto"))
        if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pi)
    }

    /** Alarma de prueba que suena una sola vez dentro de un minuto, para probarla con el celular bloqueado. */
    fun probarEnUnMinuto(ctx: Context, idBloque: String) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val cuando = System.currentTimeMillis() + 60_000
        val mostrar = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(cuando, mostrar), pendiente(ctx, uri("prueba", idBloque, "x")))
    }

    fun uri(tipo: String, id: String, extra: String) = Uri.parse("plato://$tipo/$id/$extra")

    fun pendiente(ctx: Context, uri: Uri) = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, Disparador::class.java).setData(uri),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun bloque(ctx: Context, id: String): Bloque? = Almacen.de(ctx).bloques().find { it.id == id }
}
