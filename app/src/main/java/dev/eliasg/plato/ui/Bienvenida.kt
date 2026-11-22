package dev.eliasg.plato.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.eliasg.plato.Acciones
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.datos.Aviso
import dev.eliasg.plato.datos.Bloque
import dev.eliasg.plato.datos.Reto
import dev.eliasg.plato.datos.TipoBloque

@Composable
fun PantallaBienvenida(acciones: Acciones) {
    val ctx = LocalContext.current
    val almacen = Almacen.de(ctx)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Encabezado(
                "Plato",
                { Titulo("Comer bien, dormir y cumplir tu día aunque vivas en la calle") },
                "Con estos datos calculo cuánto comer, a qué horas y qué pedir en la tienda, la panadería o el corrientazo. Todo se queda en tu celular.",
            )
            Spacer(Modifier.height(12.dp))
            FormularioPerfil(null, "Ver mi plan") { perfil ->
                almacen.guardarPeso(Almacen.hoy(), perfil.peso)
                // Agenda inicial: alarma de despertar entre semana y aviso para ir a dormir todos los días.
                if (almacen.bloques().isEmpty()) {
                    almacen.guardarBloques(
                        listOf(
                            Bloque(nombre = "Despertar", tipo = TipoBloque.DESPERTAR, dias = (1..5).toSet(), inicio = perfil.despertar, aviso = Aviso.ALARMA, reto = Reto.PASOS, cantidad = 30, activo = false),
                            Bloque(nombre = "Ir a dormir", tipo = TipoBloque.DORMIR, dias = (1..7).toSet(), inicio = (perfil.dormir - 30 + 1440) % 1440, aviso = Aviso.NOTIFICACION),
                        ),
                    )
                }
                almacen.guardarPerfil(perfil)
                acciones.aviso("Listo. Revisa tu agenda para activar la alarma.")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
