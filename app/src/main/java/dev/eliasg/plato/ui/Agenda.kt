package dev.eliasg.plato.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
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
import androidx.core.content.ContextCompat
import dev.eliasg.plato.Acciones
import dev.eliasg.plato.alarma.AlarmaServicio
import dev.eliasg.plato.alarma.NoMolestar
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.datos.Aviso
import dev.eliasg.plato.datos.Bloque
import dev.eliasg.plato.datos.Reto
import dev.eliasg.plato.datos.TipoBloque
import dev.eliasg.plato.logica.hora12

private val LETRAS = listOf("L", "M", "X", "J", "V", "S", "D")

fun resumenDias(d: Set<Int>) = when (d) {
    (1..7).toSet() -> "Todos los días"
    (1..5).toSet() -> "Lunes a viernes"
    setOf(6, 7) -> "Fines de semana"
    else -> d.sorted().joinToString(" ") { LETRAS[it - 1] }
}

@Composable
fun PantallaAgenda(acciones: Acciones) {
    val ctx = LocalContext.current
    val almacen = Almacen.de(ctx)
    val bloques = almacen.bloques()
    var editando by remember { mutableStateOf<Bloque?>(null) }

    Encabezado("Agenda", { Titulo("Tu día") }, "Tu rutina diaria se acomoda a la hora en que te levantas. Los bloques (trabajo, estudio, ejercicio) pueden avisarte con una notificación o con una alarma que se apaga moviéndote.")

    Permisos()

    SeccionRutinas(acciones)

    Seccion("Bloques", accion = {
        Text("Agregar", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable {
            editando = Bloque(nombre = "", tipo = TipoBloque.TRABAJO, dias = (1..5).toSet(), inicio = 8 * 60, fin = 12 * 60)
        }.padding(8.dp))
    }) {
        if (bloques.isEmpty()) Nota("Aún no hay bloques. Empieza con tu alarma de despertar.")
        bloques.forEach { b ->
            Row(Modifier.fillMaxWidth().clickable { editando = b }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(96.dp)) {
                    Text(hora12(b.inicio), fontWeight = FontWeight.SemiBold, color = if (b.activo) MaterialTheme.colorScheme.onSurface else tenue)
                    b.fin?.let { Text(hora12(it), color = tenue, fontSize = 13.sp) }
                }
                Column(Modifier.weight(1f)) {
                    Text(b.nombre, fontWeight = FontWeight.Medium, color = if (b.activo) MaterialTheme.colorScheme.onSurface else tenue)
                    Text(
                        listOfNotNull(
                            resumenDias(b.dias),
                            when (b.aviso) {
                                Aviso.ALARMA -> if (b.reto == Reto.NINGUNO) "Alarma" else "Alarma: ${b.reto.nombre.lowercase()} ${b.cantidad}"
                                Aviso.NOTIFICACION -> "Notificación"
                                Aviso.NINGUNO -> null
                            },
                            if (b.noMolestar) "No molestar" else null,
                        ).joinToString(" · "),
                        color = tenue, fontSize = 13.sp,
                    )
                }
                Switch(b.activo, { almacen.guardarBloque(b.copy(activo = it)) })
            }
            Linea()
        }
    }
    Nota("Las comidas se avisan solas según la hora en que te despiertes; no hace falta crearlas aquí.")
    Spacer(Modifier.height(16.dp))

    editando?.let { b ->
        EditorBloque(
            inicial = b,
            nuevo = bloques.none { it.id == b.id },
            onCerrar = { editando = null },
            onGuardar = { almacen.guardarBloque(it); acciones.aviso("Guardado"); editando = null },
            onBorrar = { almacen.borrarBloque(b.id); acciones.aviso("Bloque borrado"); editando = null },
            onProbar = {
                almacen.guardarBloque(it)
                ContextCompat.startForegroundService(ctx, Intent(ctx, AlarmaServicio::class.java).putExtra("bloque", it.id).putExtra("prueba", true))
            },
            onProbarLuego = {
                almacen.guardarBloque(it)
                dev.eliasg.plato.alarma.Programador.probarEnUnMinuto(ctx, it.id)
                acciones.aviso("Sonará en 1 minuto. Bloquea el celular y espera.")
                editando = null
            },
        )
    }
}

@Composable
private fun EditorBloque(
    inicial: Bloque, nuevo: Boolean, onCerrar: () -> Unit, onGuardar: (Bloque) -> Unit, onBorrar: () -> Unit, onProbar: (Bloque) -> Unit, onProbarLuego: (Bloque) -> Unit,
) {
    var b by remember { mutableStateOf(inicial) }
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (nuevo) "Nuevo bloque" else "Editar bloque", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("Cerrar", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onCerrar).padding(8.dp))
                }

                Text("Tipo", color = tenue, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp))
                Chips(TipoBloque.entries, b.tipo, { it.nombre }) { t ->
                    val nombreViejo = b.nombre.isBlank() || TipoBloque.entries.any { it.nombre == b.nombre }
                    b = b.copy(
                        tipo = t,
                        nombre = if (nombreViejo) t.nombre else b.nombre,
                        aviso = if (t == TipoBloque.DESPERTAR) Aviso.ALARMA else b.aviso,
                        reto = if (t == TipoBloque.DESPERTAR && b.reto == Reto.NINGUNO) Reto.PASOS else b.reto,
                        fin = if (t == TipoBloque.DESPERTAR || t == TipoBloque.DORMIR) null else b.fin,
                        noMolestar = if (t == TipoBloque.CONCENTRACION) true else b.noMolestar,
                    )
                }
                OutlinedTextField(b.nombre, { b = b.copy(nombre = it.take(40)) }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))

                Text("Días", color = tenue, fontSize = 14.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LETRAS.forEachIndexed { i, l ->
                        val d = i + 1
                        val sel = d in b.dias
                        Box(
                            Modifier.size(42.dp).clip(CircleShape)
                                .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { b = b.copy(dias = if (sel) b.dias - d else b.dias + d) },
                            contentAlignment = Alignment.Center,
                        ) { Text(l, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
                    }
                }

                Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CampoHora("Empieza", b.inicio, Modifier.weight(1f)) { b = b.copy(inicio = it) }
                    if (b.tipo != TipoBloque.DESPERTAR && b.tipo != TipoBloque.DORMIR) {
                        CampoHora("Termina", b.fin, Modifier.weight(1f), vacio = "Sin hora") { b = b.copy(fin = it) }
                    }
                }

                Text("Aviso", color = tenue, fontSize = 14.sp, modifier = Modifier.padding(top = 18.dp))
                Chips(Aviso.entries, b.aviso, { it.nombre }) { b = b.copy(aviso = it) }

                if (b.aviso == Aviso.ALARMA) {
                    Text("Para apagarla", color = tenue, fontSize = 14.sp, modifier = Modifier.padding(top = 14.dp))
                    Chips(Reto.entries, b.reto, { it.nombre }) { b = b.copy(reto = it) }
                    if (b.reto != Reto.NINGUNO) {
                        val cantidades = if (b.reto == Reto.PASOS) listOf(20, 30, 50, 80) else listOf(20, 30, 40, 60)
                        Chips(cantidades, b.cantidad, { "$it ${b.reto.unidad}" }) { b = b.copy(cantidad = it) }
                    }
                    Nota(
                        when (b.reto) {
                            Reto.PASOS -> "Suena hasta que camines esos pasos. Necesita el permiso de actividad física; si no lo das, toca sacudir."
                            Reto.SACUDIR -> "Suena hasta que sacudas el celular esas veces."
                            Reto.NINGUNO -> "Se apaga con un botón. Fácil de apagar dormido."
                        },
                    )
                }

                if (b.fin != null) {
                    Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Activar No molestar", fontWeight = FontWeight.Medium)
                            Text("Silencia notificaciones mientras dura el bloque y las devuelve al terminar.", color = tenue, fontSize = 13.sp)
                        }
                        Switch(b.noMolestar, { b = b.copy(noMolestar = it) })
                    }
                }

                Spacer(Modifier.height(24.dp))
                BotonPrincipal("Guardar", Modifier.fillMaxWidth(), habilitado = b.dias.isNotEmpty() && b.nombre.isNotBlank()) { onGuardar(b) }
                if (b.aviso == Aviso.ALARMA) {
                    Spacer(Modifier.height(8.dp))
                    BotonSecundario("Probar la alarma ahora", Modifier.fillMaxWidth()) { onProbar(b) }
                    Spacer(Modifier.height(8.dp))
                    BotonSecundario("Probar en 1 minuto (con el celular bloqueado)", Modifier.fillMaxWidth()) { onProbarLuego(b) }
                }
                if (!nuevo) {
                    Spacer(Modifier.height(8.dp))
                    BotonSecundario("Borrar bloque", Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, onClick = onBorrar)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Lista de permisos que faltan, cada uno con su botón para activarlo. */
@Composable
fun Permisos(mostrarTodos: Boolean = false) {
    val ctx = LocalContext.current
    var refresco by remember { mutableStateOf(0) }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresco++ }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { refresco++ }
    refresco.let { }

    val nm = ctx.getSystemService(NotificationManager::class.java)
    val am = ctx.getSystemService(AlarmManager::class.java)
    fun concedido(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
    fun abrir(accion: String, conPaquete: Boolean = true) = runCatching {
        ctx.startActivity(Intent(accion).apply { if (conPaquete) data = Uri.parse("package:${ctx.packageName}") }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.recover { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

    data class P(val nombre: String, val para: String, val ok: Boolean, val activar: () -> Unit)
    val lista = listOf(
        P("Notificaciones", "Para avisarte de comidas y bloques", Build.VERSION.SDK_INT < 33 || concedido(Manifest.permission.POST_NOTIFICATIONS)) {
            if (Build.VERSION.SDK_INT >= 33) lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
        P("Alarmas exactas", "Para que suenen a la hora exacta", am.canScheduleExactAlarms()) {
            abrir(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        },
        P("Pantalla completa", "Para que la alarma aparezca con el celular bloqueado", Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent()) {
            if (Build.VERSION.SDK_INT >= 34) abrir(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
        },
        P("Mostrar sobre otras apps", "Para que la alarma vuelva a aparecer si sales de ella", Settings.canDrawOverlays(ctx)) {
            abrir(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        },
        P("Actividad física", "Para contar pasos al apagar la alarma", concedido(Manifest.permission.ACTIVITY_RECOGNITION)) {
            lanzador.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        },
        P("Acceso al uso", "Para saber a qué hora te dormiste y te despertaste según la pantalla", dev.eliasg.plato.datos.Pantalla.tienePermiso(ctx)) {
            abrir(Settings.ACTION_USAGE_ACCESS_SETTINGS, conPaquete = true)
        },
        P("No molestar", "Para silenciar el celular en los bloques de concentración", NoMolestar.permitido(ctx)) {
            abrir(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, conPaquete = false)
        },
        P("Sin límite de batería", "Para que Samsung no duerma la app y se pierdan alarmas", ctx.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)) {
            abrir(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        },
    )
    val faltan = lista.filter { !it.ok }
    if (faltan.isEmpty() && !mostrarTodos) return
    Seccion(if (faltan.isEmpty()) "Permisos" else "Falta activar") {
        (if (mostrarTodos) lista else faltan).forEach { p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.nombre, fontWeight = FontWeight.Medium)
                    Text(p.para, color = tenue, fontSize = 13.sp)
                }
                if (p.ok) Text("Listo", color = Verde, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                else BotonSecundario("Activar", onClick = p.activar)
            }
            Linea()
        }
    }
}
