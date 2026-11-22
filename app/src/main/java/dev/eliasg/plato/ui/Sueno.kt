package dev.eliasg.plato.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.eliasg.plato.datos.Pantalla
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun duracion(min: Int) = "${min / 60} h ${"%02d".format(min % 60)}"

/** Parte de sueño dentro de Progreso. */
@Composable
fun SeccionSueno() {
    val ctx = LocalContext.current
    val zona = ZoneId.systemDefault()
    val es = Locale.forLanguageTag("es-CO")

    if (!Pantalla.tienePermiso(ctx)) {
        Seccion("Sueño") {}
        Nota("Plato mira a qué horas se apaga y se prende tu pantalla para estimar cuándo te dormiste y cuándo te despertaste. Nada sale del celular.")
        Spacer(Modifier.height(12.dp))
        BotonPrincipal("Dar acceso al uso", Modifier.fillMaxWidth()) {
            runCatching {
                ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        Nota("En la lista que se abre, busca Plato y activa \"Permitir acceso al uso\".")
        return
    }

    val episodios = Pantalla.episodios(ctx, 14).reversed()
    if (episodios.isEmpty()) {
        Seccion("Sueño") {}
        Nota("Todavía no hay datos. Android guarda unos días de historial de pantalla; si acabas de dar el permiso, vuelve mañana.")
        return
    }
    val promedio = episodios.map { it.minutos }.average().toInt()
    val horaDe = { ms: Long -> Instant.ofEpochMilli(ms).atZone(zona) }
    val minutoDe = { ms: Long -> horaDe(ms).let { it.hour * 60 + it.minute } }
    // Promedio circular simple: horas de dormir después de mediodía se cuentan como "antes de medianoche".
    val dormirProm = episodios.map { minutoDe(it.dormiste).let { m -> if (m >= 720) m - 1440 else m } }.average().toInt()
    val despertarProm = episodios.map { minutoDe(it.despertaste) }.average().toInt()

    Seccion("Sueño · últimos ${episodios.size} días") {
        Text("${duracion(promedio)} por noche", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(
            "En promedio te duermes a las ${dev.eliasg.plato.logica.hora12(dormirProm)} y te levantas a las ${dev.eliasg.plato.logica.hora12(despertarProm)}.",
            color = tenue, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp),
        )
    }
    if (promedio < 420) {
        Nota(
            "Lo recomendado para un adulto son 7 a 9 horas. Dormir poco sube el hambre y los antojos de dulce, " +
                "así que es de las cosas que más ayudan a bajar de peso. Si puedes, adelanta un poco la hora de dormir con un bloque \"Ir a dormir\" en la agenda.",
        )
    }

    Seccion("Noche por noche") {
        // Barra de 18:00 a 14:00 del día siguiente (20 h) para ver dónde cae cada sueño.
        val inicioVentana = 18 * 60
        val ventana = 20 * 60
        episodios.forEach { e ->
            val a = horaDe(e.dormiste)
            val b = horaDe(e.despertaste)
            fun pos(m: Int) = (((m - inicioVentana) + 1440) % 1440).toFloat() / ventana
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(92.dp)) {
                    Text(b.format(DateTimeFormatter.ofPattern("EEE d", es)).replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text(duracion(e.minutos), color = if (e.minutos < 360) MaterialTheme.colorScheme.error else tenue, fontSize = 13.sp)
                }
                BoxWithConstraints(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    val x0 = pos(a.hour * 60 + a.minute).coerceIn(0f, 1f)
                    val x1 = pos(b.hour * 60 + b.minute).coerceIn(0f, 1f)
                    val ancho = (x1 - x0).coerceAtLeast(0.02f)
                    Box(Modifier.offset(x = maxWidth * x0).width(maxWidth * ancho).height(10.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary))
                }
            }
            Text(
                "${dev.eliasg.plato.logica.hora12(a.hour * 60 + a.minute)} → ${dev.eliasg.plato.logica.hora12(b.hour * 60 + b.minute)}",
                color = tenue, fontSize = 12.sp, modifier = Modifier.padding(start = 92.dp, bottom = 6.dp),
            )
            Linea()
        }
        Row(Modifier.fillMaxWidth().padding(start = 92.dp, top = 6.dp)) {
            Text("6 p. m.", color = tenue, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("2 a. m.", color = tenue, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text("10 a. m.", color = tenue, fontSize = 11.sp)
        }
    }
    Nota("Es una estimación: si dejas el celular quieto pero estás despierto, cuenta como sueño. Las miradas rápidas a la hora (menos de 5 min) no lo cortan.")
    Spacer(Modifier.height(16.dp))
}
