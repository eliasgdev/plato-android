package dev.eliasg.plato.alarma

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dev.eliasg.plato.MainActivity
import dev.eliasg.plato.R
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.datos.Aviso
import dev.eliasg.plato.datos.TipoBloque

/** Recibe las alarmas programadas y decide qué hacer con cada una. */
class Disparador : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val uri = intent.data ?: return
        val partes = uri.pathSegments
        when (uri.host) {
            "bloque" -> {
                val b = Programador.bloque(ctx, partes[0]) ?: return Programador.programarTodo(ctx)
                if (partes.getOrNull(1) == "fin") {
                    NoMolestar.restaurar(ctx)
                } else {
                    if (b.noMolestar) NoMolestar.activar(ctx)
                    when (b.aviso) {
                        Aviso.ALARMA -> ContextCompat.startForegroundService(
                            ctx, Intent(ctx, AlarmaServicio::class.java).putExtra("bloque", b.id),
                        )
                        Aviso.NOTIFICACION -> notificar(
                            ctx, b.id.hashCode(), b.nombre,
                            when (b.tipo) {
                                TipoBloque.DORMIR -> "Hora de soltar el celular. Dormir bien baja el hambre de mañana."
                                TipoBloque.CONCENTRACION, TipoBloque.ESTUDIO ->
                                    if (b.noMolestar) "No molestar activado hasta que termine el bloque." else "Empieza tu bloque."
                                else -> "Empieza ahora."
                            },
                            "agenda",
                        )
                        Aviso.NINGUNO -> Unit
                    }
                }
            }
            "prueba" -> ContextCompat.startForegroundService(
                ctx, Intent(ctx, AlarmaServicio::class.java).putExtra("bloque", partes[0]).putExtra("prueba", true),
            )
            "habito" -> {
                val id = partes[0]
                val h = Almacen.de(ctx).habitos().find { it.id == id && it.activo }
                val hecho = Almacen.de(ctx).hechos(Almacen.hoy()).containsKey(id)
                if (h != null && !hecho) notificarHabito(ctx, h.id, h.nombre)
            }
            "hecho" -> {
                Almacen.de(ctx).marcar(Almacen.hoy(), partes[0], System.currentTimeMillis())
                cancelar(ctx, partes[0])
            }
            "posponer" -> {
                Programador.posponer(ctx, partes[0])
                cancelar(ctx, partes[0])
            }
            // "revisar" no hace nada más: al final se vuelve a programar todo con la hora de despertar al día.
            "comida" -> {
                val kcal = partes.getOrNull(1)
                val nombre = runCatching { dev.eliasg.plato.logica.Comida.valueOf(partes[0]).nombre }.getOrDefault("Comida")
                notificar(ctx, partes[0].hashCode(), "Hora de: $nombre", "Unas $kcal kcal. Toca para ver qué pedir donde estés.", "comer")
            }
        }
        Programador.programarTodo(ctx)
    }

    companion object {
        private fun idNotificacion(idHabito: String) = ("habito:" + idHabito).hashCode()

        private fun cancelar(ctx: Context, idHabito: String) =
            ctx.getSystemService(NotificationManager::class.java).cancel(idNotificacion(idHabito))

        /** Aviso de una rutina con botones para marcarla hecha o posponerla sin abrir la app. */
        fun notificarHabito(ctx: Context, idHabito: String, nombre: String) {
            val n = idNotificacion(idHabito)
            fun accion(tipo: String) = PendingIntent.getBroadcast(
                ctx, 0, Intent(ctx, Disparador::class.java).setData(Programador.uri(tipo, idHabito, "x")),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val abrir = PendingIntent.getActivity(
                ctx, n, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val notif = NotificationCompat.Builder(ctx, Programador.CANAL_RECORDATORIO)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle(nombre)
                .setContentText("Es la hora de tu rutina.")
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .addAction(0, "Hecho", accion("hecho"))
                .addAction(0, "En 15 min", accion("posponer"))
                .build()
            runCatching { ctx.getSystemService(NotificationManager::class.java).notify(n, notif) }
        }

        fun notificar(ctx: Context, id: Int, titulo: String, texto: String, vista: String) {
            val abrir = PendingIntent.getActivity(
                ctx, id, Intent(ctx, MainActivity::class.java).putExtra("vista", vista).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = NotificationCompat.Builder(ctx, Programador.CANAL_RECORDATORIO)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle(titulo)
                .setContentText(texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .build()
            runCatching { ctx.getSystemService(NotificationManager::class.java).notify(id, n) }
        }
    }
}

/** Vuelve a programar todo después de reiniciar, cambiar la hora o actualizar la app. */
class Reprogramar : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Programador.crearCanales(ctx)
        Programador.programarTodo(ctx)
    }
}

object NoMolestar {
    fun permitido(ctx: Context) = ctx.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

    fun activar(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) return
        val almacen = Almacen.de(ctx)
        if (almacen.filtroPrevio == -1) almacen.filtroPrevio = nm.currentInterruptionFilter
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
    }

    fun restaurar(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!nm.isNotificationPolicyAccessGranted) return
        val almacen = Almacen.de(ctx)
        val previo = almacen.filtroPrevio
        nm.setInterruptionFilter(if (previo > 0) previo else NotificationManager.INTERRUPTION_FILTER_ALL)
        almacen.filtroPrevio = -1
    }
}
