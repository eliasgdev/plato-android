package dev.eliasg.plato.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.eliasg.plato.Acciones
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.datos.Pantalla
import dev.eliasg.plato.datos.TipoBloque
import dev.eliasg.plato.logica.Ancla
import dev.eliasg.plato.logica.duracionCorta
import dev.eliasg.plato.logica.hora12
import dev.eliasg.plato.logica.racha
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val ES = Locale.forLanguageTag("es-CO")

private fun minutoDe(ms: Long): Int = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).let { it.hour * 60 + it.minute }

/** Seguimiento de la constancia: a qué hora te levantas, qué rutinas cumples y cuánto duermes. */
@Composable
fun PantallaProgreso(acciones: Acciones) {
    val ctx = LocalContext.current
    val almacen = Almacen.de(ctx)
    val zona = ZoneId.systemDefault()
    val hoy = Almacen.hoy()
    val semana = (6 downTo 0).map { hoy.minusDays(it.toLong()) }
    val habitos = almacen.habitos().filter { it.activo }
    val cacheHechos = HashMap<LocalDate, Map<String, Long>>()
    fun hechos(d: LocalDate) = cacheHechos.getOrPut(d) { almacen.hechos(d) }

    // Hora real de levantarte cada día: lo confirmado (alarma o botón) y si no, lo que diga la pantalla.
    val episodios = Pantalla.episodios(ctx, 8)
    fun levantado(d: LocalDate): Pair<Int, String>? {
        almacen.levantado(d)?.let { return minutoDe(it.ms) to if (it.como == "alarma") "alarma" else "marcado" }
        val desde = d.atStartOfDay(zona).toInstant().toEpochMilli()
        val hasta = d.atTime(14, 0).atZone(zona).toInstant().toEpochMilli()
        val ep = episodios.filter { it.despertaste in desde until hasta }.maxByOrNull { it.minutos } ?: return null
        return minutoDe(ep.despertaste) to "pantalla"
    }

    // Cumplimiento de la semana. Lo de hoy que aún no haces no cuenta como fallado.
    var tocaron = 0
    var cumplidas = 0
    semana.forEach { d ->
        habitos.filter { d.dayOfWeek.value in it.dias }.forEach { h ->
            val hecho = h.id in hechos(d)
            if (d == hoy && !hecho) return@forEach
            tocaron++
            if (hecho) cumplidas++
        }
    }

    if (habitos.isEmpty()) {
        Encabezado("Progreso", { Titulo("Tu constancia, día a día") }, "Cuando agregues rutinas en la Agenda, aquí verás cuáles cumples, tus rachas y a qué hora las haces.")
        Spacer(Modifier.height(16.dp))
        BotonSecundario("Ir a la Agenda") { acciones.ir(dev.eliasg.plato.Vista.AGENDA) }
    } else {
        val pct = if (tocaron > 0) cumplidas * 100 / tocaron else 0
        Encabezado(
            "Progreso · últimos 7 días",
            { Text("$pct %", fontSize = 44.sp, fontWeight = FontWeight.Bold) },
            if (tocaron > 0) "Cumpliste $cumplidas de $tocaron rutinas." else "Todavía no hay días para medir.",
        )
    }

    // ---------- Levantarte ----------
    Seccion("Levantarte") {
        val filas = semana.reversed().mapNotNull { d -> levantado(d)?.let { d to it } }
        if (filas.isEmpty()) Nota("Aún no hay datos. Se registra al apagar la alarma de despertar o al tocar \"Ya me levanté\" en Hoy.")
        filas.forEach { (d, l) ->
            val (min, fuente) = l
            val objetivo = almacen.bloques().filter { it.activo && it.tipo == TipoBloque.DESPERTAR && d.dayOfWeek.value in it.dias }.minOfOrNull { it.inicio }
            Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(nombreDia(d, hoy), fontWeight = FontWeight.Medium, fontSize = 14.sp, modifier = Modifier.width(92.dp))
                Text(hora12(min), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                val detalle = if (objetivo != null) {
                    val dif = min - objetivo
                    when {
                        abs(dif) <= 5 -> "A tiempo"
                        dif > 0 -> "${duracionCorta(dif)} tarde"
                        else -> "${duracionCorta(-dif)} antes"
                    }
                } else when (fuente) {
                    "pantalla" -> "Según la pantalla"
                    "alarma" -> "Al apagar la alarma"
                    else -> "Marcado por ti"
                }
                Text(detalle, color = tenue, fontSize = 13.sp)
            }
            Linea()
        }
    }

    // ---------- Rutinas ----------
    if (habitos.isNotEmpty()) {
        Seccion("Rutinas") {
            // Encabezado con la letra de cada día.
            Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp)) {
                Spacer(Modifier.weight(1f))
                semana.forEach { d ->
                    Text(
                        d.format(DateTimeFormatter.ofPattern("EEEEE", ES)).uppercase(),
                        color = if (d == hoy) MaterialTheme.colorScheme.onSurface else tenue,
                        fontSize = 11.sp, fontWeight = if (d == hoy) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center, modifier = Modifier.width(22.dp),
                    )
                }
            }
            habitos.forEach { h ->
                val r = racha(h, hoy) { h.id in hechos(it) }
                // Hora promedio en que la haces y, si va atada al despertar, cuánto después de levantarte.
                val dias14 = (0 until 14).map { hoy.minusDays(it.toLong()) }
                val horas = dias14.mapNotNull { d -> hechos(d)[h.id]?.let { d to minutoDe(it) } }
                val promedio = horas.takeIf { it.isNotEmpty() }?.map { (_, m) -> if (m < 120) m + 1440 else m }?.average()?.toInt()
                val despues = if (h.ancla == Ancla.DESPERTAR) {
                    horas.mapNotNull { (d, m) -> levantado(d)?.first?.let { w -> m - w }?.takeIf { it in 0..600 } }
                        .takeIf { it.isNotEmpty() }?.average()?.toInt()
                } else null

                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(h.nombre, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    semana.forEach { d ->
                        val toca = d.dayOfWeek.value in h.dias
                        val hecho = h.id in hechos(d)
                        Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.size(14.dp).clip(CircleShape)
                                    .background(if (hecho) Verde else MaterialTheme.colorScheme.surface)
                                    .border(1.5.dp, if (hecho) Verde else if (toca) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                            )
                        }
                    }
                }
                Text(
                    listOfNotNull(
                        if (r > 0) "Racha de $r ${if (r == 1) "día" else "días"}" else "Sin racha",
                        promedio?.let { "Sueles hacerla a las ${hora12(it)}" },
                        despues?.let { "${duracionCorta(it)} después de levantarte" },
                    ).joinToString(" · "),
                    color = tenue, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp),
                )
                Linea()
            }
        }
    }

    SeccionSueno()
}

private fun nombreDia(d: LocalDate, hoy: LocalDate) = when (d) {
    hoy -> "Hoy"
    hoy.minusDays(1) -> "Ayer"
    else -> d.format(DateTimeFormatter.ofPattern("EEE d", ES)).replaceFirstChar { it.uppercase() }
}
