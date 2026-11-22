package dev.eliasg.plato.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.eliasg.plato.logica.hora12
import java.text.NumberFormat
import java.util.Locale

val Azul = Color(0xFF2563EB)
val Rojo = Color(0xFFDC2626)
val Verde = Color(0xFF15803D)

@Composable
fun Tema(contenido: @Composable () -> Unit) {
    val oscuro = isSystemInDarkTheme()
    val colores = if (oscuro) {
        darkColorScheme(
            primary = Color(0xFF3B82F6), onPrimary = Color.White, background = Color(0xFF0A0A0B), surface = Color(0xFF0A0A0B),
            onBackground = Color(0xFFF2F2F3), onSurface = Color(0xFFF2F2F3), onSurfaceVariant = Color(0xFF9A9CA3),
            surfaceVariant = Color(0xFF161619), outline = Color(0xFF26272B), outlineVariant = Color(0xFF26272B),
            surfaceContainer = Color(0xFF111113), secondaryContainer = Color(0xFF14213D), error = Color(0xFFF87171),
        )
    } else {
        lightColorScheme(
            primary = Azul, onPrimary = Color.White, background = Color.White, surface = Color.White,
            onBackground = Color(0xFF111113), onSurface = Color(0xFF111113), onSurfaceVariant = Color(0xFF6B6F76),
            surfaceVariant = Color(0xFFF4F5F7), outline = Color(0xFFE6E7EA), outlineVariant = Color(0xFFE6E7EA),
            surfaceContainer = Color(0xFFF7F8FA), secondaryContainer = Color(0xFFE8EFFD), error = Rojo,
        )
    }
    MaterialTheme(colorScheme = colores, content = contenido)
}

private val formato = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"))
fun num(n: Number): String = formato.format(n.toLong())
fun dec(n: Double): String = "%.1f".format(Locale.forLanguageTag("es-CO"), n)

val tenue @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
fun Encabezado(marca: String, titulo: @Composable () -> Unit, subtitulo: String? = null) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(marca.replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        titulo()
        if (subtitulo != null) {
            Spacer(Modifier.height(6.dp))
            Text(subtitulo, color = tenue, fontSize = 15.sp, lineHeight = 21.sp)
        }
    }
}

@Composable
fun Titulo(texto: String) = Text(texto, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 31.sp)

@Composable
fun Seccion(titulo: String, accion: (@Composable () -> Unit)? = null, contenido: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = 30.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(titulo, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            accion?.invoke()
        }
        Spacer(Modifier.height(4.dp))
        contenido()
    }
}

@Composable
fun FilaDato(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, color = tenue)
        Text(valor, fontWeight = FontWeight.Medium)
    }
    Linea()
}

@Composable
fun Linea() = HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)

@Composable
fun Nota(texto: String, modifier: Modifier = Modifier) =
    Text(texto, color = tenue, fontSize = 14.sp, lineHeight = 20.sp, modifier = modifier.padding(top = 10.dp))

@Composable
fun BotonPrincipal(texto: String, modifier: Modifier = Modifier, habilitado: Boolean = true, onClick: () -> Unit) =
    Button(
        onClick = onClick, enabled = habilitado, modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 18.dp),
    ) { Text(texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }

@Composable
fun BotonSecundario(texto: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, onClick: () -> Unit) =
    OutlinedButton(
        onClick = onClick, modifier = modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), contentPadding = PaddingValues(horizontal = 16.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color),
    ) { Text(texto, fontSize = 15.sp, fontWeight = FontWeight.Medium) }

/** Fila de "chips" deslizable; el elegido va en negro. */
@Composable
fun <T> Chips(opciones: List<T>, elegido: T?, texto: (T) -> String, onElegir: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { o ->
            val sel = o == elegido
            val fondo = if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface
            val color = if (sel) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
            OutlinedButton(
                onClick = { onElegir(o) }, shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, if (sel) fondo else MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = fondo, contentColor = color),
                contentPadding = PaddingValues(horizontal = 14.dp), modifier = Modifier.height(38.dp),
            ) { Text(texto(o), fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }
    }
}

/** Muestra una hora y abre el reloj del sistema para cambiarla. */
@Composable
fun CampoHora(etiqueta: String, minuto: Int?, modifier: Modifier = Modifier, vacio: String = "Elegir", onCambio: (Int) -> Unit) {
    val ctx = LocalContext.current
    Column(modifier) {
        Text(etiqueta, color = tenue, fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            minuto?.let { hora12(it) } ?: vacio,
            fontSize = 17.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    val m = minuto ?: 360
                    TimePickerDialog(ctx, { _, h, mm -> onCambio(h * 60 + mm) }, m / 60, m % 60, false).show()
                }
                .padding(vertical = 4.dp),
        )
        Linea()
    }
}
