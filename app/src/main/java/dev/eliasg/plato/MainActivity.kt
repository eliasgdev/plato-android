package dev.eliasg.plato

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.eliasg.plato.alarma.Programador
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.logica.Comida
import dev.eliasg.plato.ui.PantallaAgenda
import dev.eliasg.plato.ui.PantallaBienvenida
import dev.eliasg.plato.ui.PantallaComer
import dev.eliasg.plato.ui.PantallaHoy
import dev.eliasg.plato.ui.PantallaProgreso
import dev.eliasg.plato.ui.PantallaYo
import dev.eliasg.plato.ui.Tema
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vistaPedida = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Programador.crearCanales(this)
        vistaPedida.value = intent.getStringExtra("vista")
        setContent { Tema { App(vistaPedida.value) { vistaPedida.value = null } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vistaPedida.value = intent.getStringExtra("vista")
    }
}

enum class Vista(val nombre: String) { HOY("Hoy"), AGENDA("Agenda"), COMER("Qué como"), PROGRESO("Progreso"), YO("Yo") }

/** Lo que cada pantalla necesita para avisar o navegar. */
class Acciones(val aviso: (String) -> Unit, val irAComer: (Comida?) -> Unit, val ir: (Vista) -> Unit)

@Composable
fun App(vistaPedida: String?, onVistaUsada: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val almacen = remember { Almacen.de(ctx) }
    val version by almacen.version.collectAsState()
    var vista by remember { mutableStateOf(Vista.HOY) }
    var comida by remember { mutableStateOf<Comida?>(null) }
    // Se redibuja cada minuto y al volver a la app (puede haber cambiado el día o la pantalla).
    var reloj by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); reloj++ } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        reloj++
        Programador.programarTodo(ctx)
    }
    LaunchedEffect(version) { Programador.programarTodo(ctx) }
    LaunchedEffect(vistaPedida) {
        when (vistaPedida) {
            "comer" -> { comida = null; vista = Vista.COMER }
            "agenda" -> vista = Vista.AGENDA
        }
        if (vistaPedida != null) onVistaUsada()
    }

    val snack = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    val acciones = remember {
        Acciones(
            aviso = { t -> alcance.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(t) } },
            irAComer = { c -> comida = c; vista = Vista.COMER },
            ir = { v -> vista = v },
        )
    }

    if (almacen.perfil() == null) {
        key(version) { PantallaBienvenida(acciones) }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                Vista.entries.forEach { v ->
                    NavigationBarItem(
                        selected = vista == v,
                        onClick = { if (v == Vista.COMER) comida = null; vista = v },
                        icon = { IconoVista(v) },
                        label = { Text(v.nombre) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    )
                }
            }
        },
    ) { relleno ->
        Box(Modifier.fillMaxSize().padding(relleno), contentAlignment = Alignment.TopCenter) {
            key(vista, version, reloj, comida) {
                Column(
                    Modifier.widthIn(max = 600.dp).fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    when (vista) {
                        Vista.HOY -> PantallaHoy(acciones)
                        Vista.AGENDA -> PantallaAgenda(acciones)
                        Vista.COMER -> PantallaComer(comida, acciones) { comida = it }
                        Vista.PROGRESO -> PantallaProgreso(acciones)
                        Vista.YO -> PantallaYo(acciones)
                    }
                }
            }
        }
    }
}

@Composable
private fun IconoVista(v: Vista) {
    val vector: ImageVector? = when (v) {
        Vista.HOY -> Icons.Filled.Home
        Vista.AGENDA -> Icons.Filled.DateRange
        Vista.YO -> Icons.Filled.Person
        Vista.PROGRESO -> Icons.Filled.CheckCircle
        else -> null
    }
    if (vector != null) Icon(vector, contentDescription = null)
    else Icon(painterResource(if (v == Vista.COMER) R.drawable.ic_comida else R.drawable.ic_luna), contentDescription = null)
}
