package dev.eliasg.plato.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.eliasg.plato.Acciones
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.logica.Ancla
import dev.eliasg.plato.logica.Habito
import dev.eliasg.plato.logica.SUGERENCIAS
import dev.eliasg.plato.logica.describirAncla
import dev.eliasg.plato.logica.duracionCorta
import dev.eliasg.plato.logica.rutinaBasica

private val LETRAS_DIAS = listOf("L", "M", "X", "J", "V", "S", "D")

/** Lista de rutinas en la Agenda, con su editor. */
@Composable
fun SeccionRutinas(acciones: Acciones) {
    val ctx = LocalContext.current
    val almacen = Almacen.de(ctx)
    val habitos = almacen.habitos().sortedWith(compareBy({ it.ancla.ordinal }, { if (it.ancla == Ancla.DORMIR) -it.minutos else it.minutos }))
    var editando by remember { mutableStateOf<Habito?>(null) }

    Seccion("Rutinas", accion = {
        Text("Agregar", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable {
            editando = Habito(nombre = "", ancla = Ancla.DESPERTAR, minutos = 15)
        }.padding(8.dp))
    }) {
        if (habitos.isEmpty()) {
            Nota("Lo que haces cada día: bañarte, tender la cama, el medicamento. Casi todo se cuenta desde que te levantas, así que si te levantas más tarde, la rutina se corre sola.")
            Spacer(Modifier.height(10.dp))
            BotonSecundario("Empezar con una rutina básica", Modifier.fillMaxWidth()) {
                almacen.guardarHabitos(rutinaBasica())
                acciones.aviso("Rutina básica agregada. Toca cada una para ajustarla.")
            }
        }
        habitos.forEach { h ->
            Row(Modifier.fillMaxWidth().clickable { editando = h }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(h.nombre, fontWeight = FontWeight.Medium, color = if (h.activo) MaterialTheme.colorScheme.onSurface else tenue)
                    Text(
                        listOfNotNull(describirAncla(h), resumenDias(h.dias).takeIf { h.dias.size < 7 }, "Sin aviso".takeIf { !h.avisar })
                            .joinToString(" · "),
                        color = tenue, fontSize = 13.sp,
                    )
                }
                Switch(h.activo, { almacen.guardarHabito(h.copy(activo = it)) })
            }
            Linea()
        }
    }

    editando?.let { h ->
        EditorHabito(
            inicial = h,
            nuevo = habitos.none { it.id == h.id },
            onCerrar = { editando = null },
            onGuardar = { almacen.guardarHabito(it); acciones.aviso("Guardado"); editando = null },
            onBorrar = { almacen.borrarHabito(h.id); acciones.aviso("Rutina borrada"); editando = null },
        )
    }
}

@Composable
private fun EditorHabito(inicial: Habito, nuevo: Boolean, onCerrar: () -> Unit, onGuardar: (Habito) -> Unit, onBorrar: () -> Unit) {
    var h by remember { mutableStateOf(inicial) }
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (nuevo) "Nueva rutina" else "Editar rutina", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("Cerrar", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onCerrar).padding(8.dp))
                }

                OutlinedTextField(
                    h.nombre, { h = h.copy(nombre = it.take(40)) }, label = { Text("Qué es") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
                if (nuevo) Chips(SUGERENCIAS, h.nombre, { it }) { h = h.copy(nombre = it) }

                Text("Cuándo", color = tenue, fontSize = 14.sp, modifier = Modifier.padding(top = 18.dp))
                Chips(Ancla.entries, h.ancla, { it.nombre }) { a ->
                    h = h.copy(
                        ancla = a,
                        minutos = when (a) {
                            Ancla.DESPERTAR -> 15
                            Ancla.DORMIR -> 30
                            Ancla.FIJA -> 8 * 60
                        },
                    )
                }
                when (h.ancla) {
                    Ancla.DESPERTAR -> {
                        Chips(listOf(0, 5, 10, 15, 20, 30, 45, 60, 90, 120), h.minutos, { if (it == 0) "Apenas" else "+${duracionCorta(it)}" }) {
                            h = h.copy(minutos = it)
                        }
                        Nota("Se cuenta desde que apagas la alarma o tocas \"Ya me levanté\". Si no, desde lo que diga la pantalla del celular.")
                    }
                    Ancla.DORMIR -> {
                        Chips(listOf(15, 30, 45, 60, 90, 120), h.minutos, { "−${duracionCorta(it)}" }) { h = h.copy(minutos = it) }
                        Nota("Se cuenta desde tu hora de dormir (la del bloque \"Ir a dormir\" o la de tu perfil).")
                    }
                    Ancla.FIJA -> CampoHora("Hora", h.minutos, Modifier.fillMaxWidth().padding(top = 8.dp)) { h = h.copy(minutos = it) }
                }

                Text("Días", color = tenue, fontSize = 14.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LETRAS_DIAS.forEachIndexed { i, l ->
                        val d = i + 1
                        val sel = d in h.dias
                        Box(
                            Modifier.size(42.dp).clip(CircleShape)
                                .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { h = h.copy(dias = if (sel) h.dias - d else h.dias + d) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(l, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        }
                    }
                }

                Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Avisarme", fontWeight = FontWeight.Medium)
                        Text("Notificación a la hora, con botones \"Hecho\" y \"En 15 min\".", color = tenue, fontSize = 13.sp)
                    }
                    Switch(h.avisar, { h = h.copy(avisar = it) })
                }

                Spacer(Modifier.height(24.dp))
                BotonPrincipal("Guardar", Modifier.fillMaxWidth(), habilitado = h.nombre.isNotBlank() && h.dias.isNotEmpty()) {
                    onGuardar(h.copy(nombre = h.nombre.trim()))
                }
                if (!nuevo) {
                    Spacer(Modifier.height(8.dp))
                    BotonSecundario("Borrar rutina", Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, onClick = onBorrar)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
