package dev.eliasg.plato.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.eliasg.plato.Acciones
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.datos.Peso
import dev.eliasg.plato.logica.Actividad
import dev.eliasg.plato.logica.Perfil
import dev.eliasg.plato.logica.categoriaImc
import dev.eliasg.plato.logica.plan
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PantallaYo(acciones: Acciones) {
    val ctx = LocalContext.current
    val almacen = Almacen.de(ctx)
    val perfil = almacen.perfil() ?: return
    val p = plan(perfil)
    val pesos = almacen.pesos()
    val actual = pesos.lastOrNull()?.kg ?: perfil.peso
    val cambio = actual - perfil.pesoInicial
    var nuevoPeso by remember { mutableStateOf("") }
    var confirmarBorrado by remember { mutableStateOf(false) }

    Encabezado(
        "Progreso",
        { Text("${dec(actual)} kg", fontSize = 44.sp, fontWeight = FontWeight.Bold) },
        when {
            cambio < -0.05 -> "Has bajado ${dec(-cambio)} kg desde que empezaste."
            cambio > 0.05 -> "${dec(cambio)} kg más que al empezar. El peso sube y baja unos días; mira la tendencia."
            else -> "Este es tu punto de partida."
        },
    )
    Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            nuevoPeso, { nuevoPeso = it.replace(',', '.').filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
            label = { Text("Peso de hoy (kg)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        BotonPrincipal("Guardar", Modifier.padding(top = 6.dp), habilitado = (nuevoPeso.toDoubleOrNull() ?: 0.0) in 35.0..300.0) {
            val kg = nuevoPeso.toDouble()
            almacen.guardarPeso(Almacen.hoy(), kg)
            almacen.guardarPerfil(perfil.copy(peso = kg))
            acciones.aviso("Peso guardado. Tu meta se ajustó.")
        }
    }
    if (pesos.size >= 2) GraficaPeso(pesos) else Nota("Pésate una vez por semana, en la mañana y en ayunas. Con dos registros aparece la gráfica.")

    Seccion("Tu plan") {
        FilaDato("Meta diaria", "${num(p.meta)} kcal")
        FilaDato("Proteína", "${p.proteina} g")
        FilaDato("IMC", "${dec(p.imc)} · ${categoriaImc(p.imc)}")
        FilaDato("Ritmo esperado", "~${dec(p.ritmo)} kg por semana")
    }

    Seccion("Tus datos") { FormularioPerfil(perfil, "Guardar cambios") { almacen.guardarPerfil(it); acciones.aviso("Guardado. Tu plan se recalculó.") } }

    Permisos(mostrarTodos = true)

    Seccion("Borrar") {
        Nota("Tus datos viven solo en este celular. Android los incluye en la copia de seguridad de Google si la tienes activa.")
        Spacer(Modifier.height(10.dp))
        BotonSecundario("Borrar todo", color = MaterialTheme.colorScheme.error) { confirmarBorrado = true }
    }
    Nota("Plato es una guía general, no reemplaza a un médico o nutricionista. Si tienes alguna condición (diabetes, presión alta, tiroides) o tomas medicamentos, consúltalo antes de bajar calorías.", Modifier.padding(top = 24.dp, bottom = 16.dp))

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Borrar todo?") },
            text = { Text("Se borran perfil, agenda, comidas y pesos de este celular. No se puede deshacer.") },
            confirmButton = { TextButton({ almacen.borrarTodo(); confirmarBorrado = false }) { Text("Borrar", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ confirmarBorrado = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun GraficaPeso(pesos: List<Peso>) {
    val color = MaterialTheme.colorScheme.primary
    val guia = MaterialTheme.colorScheme.outline
    val min = pesos.minOf { it.kg } - 1
    val max = pesos.maxOf { it.kg } + 1
    val t0 = pesos.first().fecha.toEpochDay()
    val rango = (pesos.last().fecha.toEpochDay() - t0).coerceAtLeast(1)
    val es = Locale.forLanguageTag("es-CO")
    Column(Modifier.padding(top = 20.dp)) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            fun x(d: Long) = (d - t0).toFloat() / rango * size.width
            fun y(v: Double) = ((1 - (v - min) / (max - min)) * size.height).toFloat()
            drawLine(guia, Offset(0f, 0f), Offset(size.width, 0f))
            drawLine(guia, Offset(0f, size.height), Offset(size.width, size.height))
            val camino = Path()
            pesos.forEachIndexed { i, p ->
                val o = Offset(x(p.fecha.toEpochDay()), y(p.kg))
                if (i == 0) camino.moveTo(o.x, o.y) else camino.lineTo(o.x, o.y)
                drawCircle(color, 3.dp.toPx(), o)
            }
            drawPath(camino, color, style = Stroke(2.5.dp.toPx()))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            val f = DateTimeFormatter.ofPattern("d MMM", es)
            Text(pesos.first().fecha.format(f), color = tenue, fontSize = 12.sp)
            Text("${dec(min + 1)} – ${dec(max - 1)} kg", color = tenue, fontSize = 12.sp)
            Text(pesos.last().fecha.format(f), color = tenue, fontSize = 12.sp)
        }
    }
}

@Composable
fun FormularioPerfil(inicial: Perfil?, boton: String, onGuardar: (Perfil) -> Unit) {
    var hombre by remember { mutableStateOf(inicial?.hombre ?: true) }
    var edad by remember { mutableStateOf(inicial?.edad?.toString() ?: "") }
    var altura by remember { mutableStateOf(inicial?.altura?.toString() ?: "") }
    var peso by remember { mutableStateOf(inicial?.peso?.let { dec(it).replace(',', '.') } ?: "") }
    var actividad by remember { mutableStateOf(inicial?.actividad ?: Actividad.SEDENTARIO) }
    var despertar by remember { mutableStateOf(inicial?.despertar ?: 3 * 60) }
    var dormir by remember { mutableStateOf(inicial?.dormir ?: 23 * 60) }

    val e = edad.toIntOrNull()
    val a = altura.toIntOrNull()
    val k = peso.toDoubleOrNull()
    val valido = e in 14..90 && a in 130..220 && k != null && k in 35.0..300.0

    Column(Modifier.padding(top = 8.dp)) {
        Chips(listOf(true, false), hombre, { if (it) "Hombre" else "Mujer" }) { hombre = it }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val num = KeyboardOptions(keyboardType = KeyboardType.Number)
            OutlinedTextField(edad, { edad = it.filter(Char::isDigit).take(2) }, label = { Text("Edad") }, singleLine = true, keyboardOptions = num, modifier = Modifier.weight(1f))
            OutlinedTextField(altura, { altura = it.filter(Char::isDigit).take(3) }, label = { Text("Estatura cm") }, singleLine = true, keyboardOptions = num, modifier = Modifier.weight(1f))
            OutlinedTextField(
                peso, { peso = it.replace(',', '.').filter { c -> c.isDigit() || c == '.' }.take(5) }, label = { Text("Peso kg") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
            )
        }
        Text("¿Cuánto te mueves hoy en día?", color = tenue, fontSize = 14.sp, modifier = Modifier.padding(top = 18.dp))
        Actividad.entries.forEach { act ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(actividad == act, { actividad = act })
                Column { Text(act.texto, fontWeight = FontWeight.Medium); Text(act.detalle, color = tenue, fontSize = 13.sp) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CampoHora("Me levanto casi siempre", despertar, Modifier.weight(1f)) { despertar = it }
            CampoHora("Me duermo casi siempre", dormir, Modifier.weight(1f)) { dormir = it }
        }
        Nota("Si das el acceso al uso, Plato usa la hora real en que prendiste la pantalla cada día. Estas horas son solo el respaldo.")
        Spacer(Modifier.height(16.dp))
        BotonPrincipal(boton, Modifier.fillMaxWidth(), habilitado = valido) {
            onGuardar(
                Perfil(
                    hombre = hombre, edad = e!!, altura = a!!, peso = k!!, actividad = actividad,
                    despertar = despertar, dormir = dormir, pesoInicial = inicial?.pesoInicial ?: k,
                ),
            )
        }
    }
}
