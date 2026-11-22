package dev.eliasg.plato.datos

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import dev.eliasg.plato.logica.Comida
import dev.eliasg.plato.logica.ComidaDelDia
import dev.eliasg.plato.logica.Encendido
import dev.eliasg.plato.logica.Episodio
import dev.eliasg.plato.logica.Perfil
import dev.eliasg.plato.logica.Plan
import dev.eliasg.plato.logica.detectarSueno
import dev.eliasg.plato.logica.horario
import dev.eliasg.plato.logica.plan
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Lee cuándo estuvo encendida la pantalla (permiso "Acceso al uso") para estimar el sueño. */
object Pantalla {
    fun tienePermiso(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) ==
            AppOpsManager.MODE_ALLOWED
    }

    fun encendidos(ctx: Context, desde: Long, hasta: Long = System.currentTimeMillis()): List<Encendido> {
        if (!tienePermiso(ctx)) return emptyList()
        val usm = ctx.getSystemService(UsageStatsManager::class.java)
        val eventos = usm.queryEvents(desde, hasta)
        val e = UsageEvents.Event()
        val lista = mutableListOf<Encendido>()
        var abierto: Long? = null
        var primero = true
        while (eventos.hasNextEvent()) {
            eventos.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.SCREEN_INTERACTIVE -> {
                    if (abierto == null) abierto = e.timeStamp
                    primero = false
                }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    // Si el primer evento es "apagó", la pantalla venía encendida desde antes.
                    val inicio = abierto ?: if (primero) desde else null
                    if (inicio != null) lista += Encendido(inicio, e.timeStamp)
                    abierto = null
                    primero = false
                }
            }
        }
        abierto?.let { lista += Encendido(it, hasta) }
        return lista
    }

    fun episodios(ctx: Context, dias: Int = 14): List<Episodio> {
        val ahora = System.currentTimeMillis()
        val encendidos = encendidos(ctx, ahora - dias * 86_400_000L, ahora)
        if (encendidos.isEmpty()) return emptyList()
        // Se agrega "ahora" como encendido para cerrar el último hueco.
        return detectarSueno(encendidos + Encendido(ahora, ahora))
    }

    /** Minuto del día en que te despertaste hoy según la pantalla, o null si no se sabe. */
    fun despertarHoy(ctx: Context): Int? {
        val zona = ZoneId.systemDefault()
        val inicioDia = Almacen.hoy().atStartOfDay(zona).toInstant().toEpochMilli()
        val ep = episodios(ctx, 2).lastOrNull { it.despertaste >= inicioDia - 3 * 3600_000L } ?: return null
        val t = Instant.ofEpochMilli(ep.despertaste).atZone(zona)
        if (t.toLocalDate() != LocalDate.now(zona) && t.toLocalDate() != Almacen.hoy()) return null
        return t.hour * 60 + t.minute
    }
}

data class Contexto(
    val perfil: Perfil,
    val plan: Plan,
    val fecha: LocalDate,
    val dia: Dia,
    val despertar: Int,
    /** De dónde salió la hora de despertar, para mostrarlo. */
    val fuenteDespertar: String,
    val dormir: Int,
    val comidas: List<ComidaDelDia>,
    val porComida: Map<Comida, Int>,
    val kcal: Int,
    val prot: Int,
)

/** Arma todo lo del día: hora de despertar (pantalla > alarma de hoy > perfil), horario y lo registrado. */
fun contexto(ctx: Context): Contexto? {
    val almacen = Almacen.de(ctx)
    val perfil = almacen.perfil() ?: return null
    val p = plan(perfil)
    val fecha = Almacen.hoy()
    val dia = almacen.dia(fecha)
    val diaSemana = fecha.dayOfWeek.value
    val bloques = almacen.bloques().filter { it.activo && diaSemana in it.dias }
    val alarma = bloques.firstOrNull { it.tipo == TipoBloque.DESPERTAR }?.inicio
    val pantalla = Pantalla.despertarHoy(ctx)
    val (despertar, fuente) = when {
        pantalla != null -> pantalla to "según tu pantalla"
        alarma != null -> alarma to "según tu alarma"
        else -> perfil.despertar to "según tu perfil"
    }
    // El aviso de "Ir a dormir" suena 30 min antes de acostarse.
    val dormir = bloques.firstOrNull { it.tipo == TipoBloque.DORMIR }?.let { (it.inicio + 30) % 1440 } ?: perfil.dormir
    val comidas = horario(despertar, dormir, p.meta, almacen.fijas())
    val porComida = dia.registros.groupBy { it.comida }.mapValues { (_, r) -> r.sumOf { it.kcal } }
    return Contexto(
        perfil, p, fecha, dia, despertar, fuente, dormir, comidas, porComida,
        dia.registros.sumOf { it.kcal }, dia.registros.sumOf { it.prot },
    )
}
