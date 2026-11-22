package dev.eliasg.plato.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.eliasg.plato.Acciones
import dev.eliasg.plato.Vista
import dev.eliasg.plato.alarma.Programador
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.datos.Pantalla
import dev.eliasg.plato.datos.contexto
import dev.eliasg.plato.logica.CONSEJOS
import dev.eliasg.plato.logica.comidaActual
import dev.eliasg.plato.logica.hora12
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun minutosAhora(despertar: Int): Int {
    val t = LocalDateTime.now()
    val m = t.hour * 60 + t.minute
    return if (m < despertar - 180) m + 1440 else m
}

@Composable
fun PantallaHoy(acciones: Acciones) {
    val ctx = LocalContext.current
    val almacen = Almacen.de(ctx)
    val c = contexto(ctx) ?: return
    val restante = c.plan.meta - c.kcal
    val ahora = minutosAhora(c.despertar)
    val registradas = c.porComida.filterValues { it > 0 }.keys
    val actual = comidaActual(c.comidas, ahora, registradas)
    val fecha = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-CO")))
    val ultimoSueno = Pantalla.episodios(ctx, 2).lastOrNull()

    Encabezado(
        marca = fecha,
        titulo = {
            Text(
                buildAnnotatedString {
                    append(if (restante >= 0) "Te quedan " else "Te pasaste ")
                    withStyle(SpanStyle(fontSize = 44.sp, fontWeight = FontWeight.Bold, color = if (restante < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)) {
                        append(num(kotlin.math.abs(restante)))
                    }
                    append(" kcal")
                },
                fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
            )
        },
        subtitulo = "Llevas ${num(c.kcal)} de ${num(c.plan.meta)} · Proteína ${num(c.prot)} de ${c.plan.proteina} g",
    )
    Spacer(Modifier.height(14.dp))
    LinearProgressIndicator(
        progress = { (c.kcal.toFloat() / c.plan.meta).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
        color = if (restante < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant, strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
    )

    Nota("Te levantaste a las ${hora12(c.despertar)} ${c.fuenteDespertar}.")
    if (ultimoSueno != null && ultimoSueno.minutos < 360) {
        val h = ultimoSueno.minutos / 60
        val m = ultimoSueno.minutos % 60
        Nota("Dormiste $h h $m min. Con poco sueño da más hambre: hoy dale prioridad a la proteína y al agua.")
    }

    // Lo que viene en la agenda.
    val proximos = Programador.calcular(ctx).filter { !it.uri.host.equals("replan") && it.uri.host == "bloque" }.take(2)
    if (proximos.isNotEmpty()) {
        Seccion("Lo que sigue", accion = { Text("Agenda", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, modifier = Modifier.clickable { acciones.ir(Vista.AGENDA) }) }) {
            proximos.forEach { p ->
                val t = Instant.ofEpochMilli(p.cuando).atZone(ZoneId.systemDefault())
                val dia = when (t.toLocalDate()) {
                    LocalDate.now() -> ""
                    LocalDate.now().plusDays(1) -> "Mañana "
                    else -> t.format(DateTimeFormatter.ofPattern("EEE ", Locale.forLanguageTag("es-CO")))
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$dia${hora12(t.hour * 60 + t.minute)}", color = tenue, fontSize = 14.sp, modifier = Modifier.width(120.dp))
                    Text(p.titulo, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    if (p.esAlarma) Text("Alarma", color = tenue, fontSize = 13.sp)
                }
                Linea()
            }
        }
    }

    Seccion("Comidas") {
        c.comidas.forEach { m ->
            val hecha = (c.porComida[m.comida] ?: 0) > 0
            val esAhora = m.comida == actual.comida && !hecha
            val pasada = !hecha && m.min < ahora - 90
            Row(
                Modifier.fillMaxWidth().clickable { acciones.irAComer(m.comida) }.padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(hora12(m.min), color = if (hecha) Verde else tenue, fontSize = 14.sp, modifier = Modifier.width(88.dp))
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(m.comida.nombre, fontWeight = FontWeight.Medium, color = if (pasada) tenue else MaterialTheme.colorScheme.onSurface)
                    if (esAhora) Etiqueta("Ahora", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                    if (pasada) Etiqueta("Sin registrar", MaterialTheme.colorScheme.surfaceVariant, tenue)
                }
                Text(
                    if (hecha) num(c.porComida[m.comida] ?: 0) else "~${num(m.kcal)}",
                    fontWeight = if (hecha) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (hecha) MaterialTheme.colorScheme.onSurface else tenue,
                )
                Text(" kcal", fontSize = 13.sp, color = tenue)
                Icon(Icons.Filled.KeyboardArrowRight, null, tint = tenue, modifier = Modifier.size(18.dp))
            }
            c.dia.registros.withIndex().filter { it.value.comida == m.comida }.forEach { (i, r) ->
                Row(Modifier.fillMaxWidth().padding(start = 88.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.nombre, color = tenue, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(num(r.kcal), color = tenue, fontSize = 14.sp)
                    IconButton(onClick = {
                        almacen.guardarDia(c.fecha, c.dia.copy(registros = c.dia.registros.filterIndexed { j, _ -> j != i }))
                    }) { Icon(Icons.Filled.Close, "Quitar ${r.nombre}", tint = tenue, modifier = Modifier.size(16.dp)) }
                }
            }
            Linea()
        }
    }

    Seccion("Agua") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${c.dia.agua} de 8 vasos", color = tenue, modifier = Modifier.weight(1f))
            OutlinedIconButton(onClick = { almacen.guardarDia(c.fecha, c.dia.copy(agua = (c.dia.agua - 1).coerceAtLeast(0))) }) {
                Text("−", fontSize = 22.sp)
            }
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = { almacen.guardarDia(c.fecha, c.dia.copy(agua = (c.dia.agua + 1).coerceAtMost(16))) }) {
                Icon(Icons.Filled.Add, "Agregar un vaso")
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(8) { i ->
                Box(
                    Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50))
                        .background(if (i < c.dia.agua) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                )
            }
        }
    }

    val consejo = CONSEJOS[(LocalDate.now().dayOfYear) % CONSEJOS.size]
    Row(Modifier.padding(top = 32.dp, bottom = 16.dp)) {
        Box(Modifier.width(2.dp).height(40.dp).background(MaterialTheme.colorScheme.primary))
        Spacer(Modifier.width(12.dp))
        Text(consejo, color = tenue, fontSize = 15.sp, lineHeight = 21.sp)
    }
}

@Composable
fun Etiqueta(texto: String, fondo: androidx.compose.ui.graphics.Color, color: androidx.compose.ui.graphics.Color) {
    Spacer(Modifier.width(8.dp))
    Text(
        texto, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(fondo).padding(horizontal = 8.dp, vertical = 1.dp),
    )
}
