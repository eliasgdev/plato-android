package dev.eliasg.plato.alarma

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import dev.eliasg.plato.datos.Almacen
import dev.eliasg.plato.datos.Bloque
import dev.eliasg.plato.datos.Levantado
import dev.eliasg.plato.datos.Reto
import dev.eliasg.plato.datos.TipoBloque
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.sqrt

/**
 * Pantalla de la alarma: aparece encima del bloqueo y no se puede cerrar con "atrás".
 * Solo se apaga cumpliendo el reto: caminar N pasos o sacudir el celular N veces.
 */
class AlarmaActivity : ComponentActivity(), SensorEventListener {
    private val cuenta = mutableIntStateOf(0)
    private var sensores: SensorManager? = null
    private var ultimaSacudida = 0L
    private var reto = Reto.NINGUNO

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        val bloque = intent.getStringExtra("bloque")?.let { Programador.bloque(this, it) }
        reto = elegirReto(bloque?.reto ?: Reto.NINGUNO)
        iniciarSensor()

        setContent {
            PantallaAlarma(bloque, reto, cuenta.intValue, onApagar = ::apagar)
        }
    }

    /** Si no hay contador de pasos o falta el permiso, se cambia a sacudir. */
    private fun elegirReto(pedido: Reto): Reto {
        val sm = getSystemService(SensorManager::class.java)
        if (pedido == Reto.PASOS) {
            val permiso = ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
            if (!permiso || sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) == null) return Reto.SACUDIR
        }
        if (pedido == Reto.SACUDIR && sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) == null) return Reto.NINGUNO
        return pedido
    }

    private fun iniciarSensor() {
        val sm = getSystemService(SensorManager::class.java)
        sensores = sm
        when (reto) {
            Reto.PASOS -> sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR), SensorManager.SENSOR_DELAY_FASTEST)
            Reto.SACUDIR -> sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_GAME)
            Reto.NINGUNO -> Unit
        }
    }

    override fun onSensorChanged(e: SensorEvent) {
        when (e.sensor.type) {
            Sensor.TYPE_STEP_DETECTOR -> cuenta.intValue++
            Sensor.TYPE_ACCELEROMETER -> {
                val (x, y, z) = Triple(e.values[0], e.values[1], e.values[2])
                val fuerza = sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH
                val ahora = SystemClock.elapsedRealtime()
                if (fuerza > 13f && ahora - ultimaSacudida > 300) {
                    ultimaSacudida = ahora
                    cuenta.intValue++
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    // Los botones de volumen no hacen nada mientras suena la alarma.
    private fun esVolumen(k: Int) = k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_VOLUME_MUTE
    override fun onKeyDown(keyCode: Int, event: KeyEvent?) = esVolumen(keyCode) || super.onKeyDown(keyCode, event)
    override fun onKeyUp(keyCode: Int, event: KeyEvent?) = esVolumen(keyCode) || super.onKeyUp(keyCode, event)
    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?) = esVolumen(keyCode) || super.onKeyLongPress(keyCode, event)

    override fun onStart() {
        super.onStart()
        alFrente = true
    }

    override fun onStop() {
        alFrente = false
        super.onStop()
    }

    companion object {
        /** El servicio la vuelve a abrir si no está al frente. */
        @Volatile var alFrente = false
        /** Se cumplió el reto: el servicio ya no debe volver a abrirla. */
        @Volatile var apagando = false
    }

    private fun apagar() {
        apagando = true
        registrarLevantado()
        sensores?.unregisterListener(this)
        AlarmaServicio.detener(this)
        finish()
    }

    /** Apagar la alarma de despertar es la señal más clara de que ya te levantaste. */
    private fun registrarLevantado() {
        if (intent.getBooleanExtra("prueba", false)) return
        val bloque = intent.getStringExtra("bloque")?.let { Programador.bloque(this, it) } ?: return
        if (bloque.tipo != TipoBloque.DESPERTAR) return
        val almacen = Almacen.de(this)
        val fecha = Almacen.diaDeDespertar()
        // Si hay varias alarmas de despertar, cuenta la primera que apagaste.
        if (almacen.levantado(fecha) == null) almacen.guardarLevantado(fecha, Levantado(System.currentTimeMillis(), "alarma"))
        Programador.programarTodo(this)
    }

    override fun onDestroy() {
        sensores?.unregisterListener(this)
        super.onDestroy()
    }
}

private val Azul = Color(0xFF2563EB)

@Composable
private fun PantallaAlarma(bloque: Bloque?, reto: Reto, cuenta: Int, onApagar: () -> Unit) {
    val meta = if (reto == Reto.NINGUNO) 0 else (bloque?.cantidad ?: 30)
    val listo = cuenta >= meta
    var hora by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) { while (true) { hora = LocalTime.now(); delay(1000) } }
    LaunchedEffect(listo) { if (listo && reto != Reto.NINGUNO) { delay(600); onApagar() } }

    Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0B)).safeDrawingPadding().padding(28.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(bloque?.nombre ?: "Alarma", color = Azul, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(hora.format(DateTimeFormatter.ofPattern("h:mm")), color = Color.White, fontSize = 88.sp, fontWeight = FontWeight.Bold)
                Text(
                    when (bloque?.tipo) {
                        TipoBloque.DESPERTAR -> "Arriba. Toma un vaso de agua apenas te pares."
                        TipoBloque.EJERCICIO -> "Hora de moverse."
                        TipoBloque.DORMIR -> "Hora de soltar el celular."
                        else -> "Empieza tu bloque."
                    },
                    color = Color(0xFF9A9CA3), fontSize = 17.sp,
                )
            }

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (reto != Reto.NINGUNO) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { (cuenta.toFloat() / meta).coerceAtMost(1f) },
                            modifier = Modifier.size(220.dp), strokeWidth = 10.dp,
                            color = Azul, trackColor = Color(0xFF26272B),
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${minOf(cuenta, meta)}", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                            Text("de $meta ${reto.unidad}", color = Color(0xFF9A9CA3), fontSize = 16.sp)
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(
                        if (reto == Reto.PASOS) "Levántate y camina con el celular en la mano o en el bolsillo."
                        else "Sacude el celular con fuerza, como si lo fueras a lanzar.",
                        color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center,
                    )
                }
            }

            if (reto == Reto.NINGUNO) {
                Button(
                    onClick = onApagar, modifier = Modifier.fillMaxWidth().height(60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Azul),
                ) { Text("Apagar", fontSize = 18.sp) }
            } else {
                Spacer(Modifier.height(60.dp))
            }
        }
    }
}
