package dev.eliasg.plato.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.eliasg.plato.Acciones
import dev.eliasg.plato.Vista
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.datos.Registro
import dev.eliasg.plato.datos.contexto
import dev.eliasg.plato.logica.Comida
import dev.eliasg.plato.logica.EVITAR
import dev.eliasg.plato.logica.Lugar
import dev.eliasg.plato.logica.TAMANOS
import dev.eliasg.plato.logica.comidaActual
import dev.eliasg.plato.logica.hora12
import dev.eliasg.plato.logica.presupuesto
import dev.eliasg.plato.logica.recomendar

@Composable
fun PantallaComer(elegida: Comida?, acciones: Acciones, onElegir: (Comida) -> Unit) {
    val ctx = LocalContext.current
    val almacen = Almacen.de(ctx)
    val c = contexto(ctx) ?: return
    val ahora = minutosAhora(c.despertar)
    val actual = c.comidas.find { it.comida == elegida }
        ?: comidaActual(c.comidas, ahora, c.porComida.filterValues { it > 0 }.keys)
    val tope = presupuesto(c.comidas, actual.comida, c.porComida, c.plan.meta)
    var lugar by remember { mutableStateOf(almacen.lugar) }
    val opciones = recomendar(lugar, actual.comida.tipo, tope)
    val yaComido = c.porComida[actual.comida] ?: 0
    var otraCosa by remember { mutableStateOf(false) }

    fun registrar(nombre: String, kcal: Int, prot: Int) {
        almacen.guardarDia(c.fecha, c.dia.copy(registros = c.dia.registros + Registro(actual.comida, nombre, kcal, prot, System.currentTimeMillis())))
        acciones.aviso("Registrado: $nombre")
        acciones.ir(Vista.HOY)
    }

    Encabezado(
        marca = hora12(actual.min),
        titulo = { Titulo(actual.comida.nombre) },
        subtitulo = if (yaComido > 0) "Ya llevas ${num(yaComido)} kcal en esta comida. Si quieres algo más, hasta ~${num(tope)} kcal."
        else "Para esta comida: hasta ~${num(tope)} kcal.",
    )
    Spacer(Modifier.height(16.dp))
    Chips(c.comidas.map { it.comida }, actual.comida, { it.nombre }) { onElegir(it) }

    Text("¿DÓNDE ESTÁS?", color = tenue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 18.dp, bottom = 4.dp))
    Chips(Lugar.entries, lugar, { it.corto }) { lugar = it; almacen.lugar = it }

    Seccion("Mejor opción en ${lugar.nombre.lowercase()}") {
        opciones.forEachIndexed { i, s ->
            val o = s.opcion
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(o.nombre, fontWeight = FontWeight.SemiBold, fontSize = if (i == 0) 18.sp else 16.sp, lineHeight = 22.sp)
                    Text(o.detalle, color = tenue, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp))
                    Row(Modifier.padding(top = 6.dp)) {
                        Text("${num(o.kcal)} kcal · ${o.prot} g proteína", fontSize = 13.sp)
                        if (!s.cabe) Text(" · más de lo que te queda", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.width(12.dp))
                if (i == 0) BotonPrincipal("Lo comí") { registrar(o.nombre, o.kcal, o.prot) }
                else BotonSecundario("Lo comí") { registrar(o.nombre, o.kcal, o.prot) }
            }
            Linea()
        }
    }

    Column(Modifier.padding(top = 24.dp)) {
        if (!otraCosa) {
            BotonSecundario("Comí otra cosa", Modifier.fillMaxWidth()) { otraCosa = true }
        } else {
            var nombre by remember { mutableStateOf("") }
            var kcal by remember { mutableStateOf("") }
            var tam by remember { mutableStateOf(1) }
            Text("¿Qué comiste?", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(nombre, { nombre = it.take(60) }, label = { Text("Nombre (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            Text("Más o menos de qué tamaño", color = tenue, fontSize = 14.sp, modifier = Modifier.padding(top = 14.dp))
            TAMANOS.forEachIndexed { i, t ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = tam == i, onClick = { tam = i })
                    Column { Text("${t.nombre} · ~${num(t.kcal)} kcal", fontWeight = FontWeight.Medium); Text(t.ejemplo, color = tenue, fontSize = 13.sp) }
                }
            }
            OutlinedTextField(
                kcal, { kcal = it.filter(Char::isDigit).take(4) }, label = { Text("O escribe las calorías si las sabes") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            Row(Modifier.padding(top = 12.dp)) {
                BotonPrincipal("Registrar") {
                    val t = TAMANOS[tam]
                    registrar(nombre.trim().ifEmpty { t.nombre }, kcal.toIntOrNull() ?: t.kcal, 0)
                }
                Spacer(Modifier.width(8.dp))
                BotonSecundario("Cancelar") { otraCosa = false }
            }
        }
    }

    Seccion("Mejor evita") {
        EVITAR[lugar].orEmpty().forEach { t ->
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("•  ", color = MaterialTheme.colorScheme.error)
                Text(t, color = tenue, lineHeight = 21.sp)
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}
