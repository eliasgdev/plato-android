package dev.eliasg.plato.alarma

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import dev.eliasg.plato.R

/**
 * Hace sonar la alarma (sonido + vibración) hasta que se cumpla el reto en AlarmaActivity.
 * Sube el volumen de alarma al máximo mientras suena y lo devuelve al terminar.
 */
class AlarmaServicio : Service() {
    private var reproductor: MediaPlayer? = null
    private var volumenPrevio = -1
    private var bloqueo: PowerManager.WakeLock? = null
    private val manejador = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == DETENER) {
            detener()
            return START_NOT_STICKY
        }
        val id = intent?.getStringExtra("bloque") ?: run { stopSelf(); return START_NOT_STICKY }
        val bloque = Programador.bloque(this, id)
        val titulo = bloque?.nombre ?: "Alarma"

        val pantalla = Intent(this, AlarmaActivity::class.java)
            .putExtra("bloque", id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        val pi = PendingIntent.getActivity(this, 1, pantalla, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(this, Programador.CANAL_ALARMA)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText("Toca para apagarla")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(this, 7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)

        bloqueo = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "plato:alarma").apply { acquire(LIMITE) }
        sonar()
        runCatching { startActivity(pantalla) }
        // Por seguridad, la alarma no suena más de 30 minutos.
        manejador.postDelayed({ detener() }, LIMITE)
        sonando = true
        return START_STICKY
    }

    private fun sonar() {
        if (reproductor != null) return
        val audio = getSystemService(AudioManager::class.java)
        volumenPrevio = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        audio.setStreamVolume(AudioManager.STREAM_ALARM, audio.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        val tono = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        reproductor = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            )
            setDataSource(this@AlarmaServicio, tono)
            isLooping = true
            prepare()
            start()
        }
        val patron = longArrayOf(0, 800, 600)
        getSystemService(VibratorManager::class.java).defaultVibrator
            .vibrate(VibrationEffect.createWaveform(patron, 0), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
    }

    private fun detener() {
        manejador.removeCallbacksAndMessages(null)
        reproductor?.runCatching { stop(); release() }
        reproductor = null
        getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
        if (volumenPrevio >= 0) {
            getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_ALARM, volumenPrevio, 0)
            volumenPrevio = -1
        }
        bloqueo?.takeIf { it.isHeld }?.release()
        sonando = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
        Programador.programarTodo(this)
    }

    override fun onDestroy() {
        if (reproductor != null) detener()
        super.onDestroy()
    }

    companion object {
        const val DETENER = "dev.eliasg.plato.DETENER"
        private const val LIMITE = 30 * 60_000L

        @Volatile var sonando = false
            private set

        fun detener(ctx: Context) {
            ctx.startService(Intent(ctx, AlarmaServicio::class.java).setAction(DETENER))
        }
    }
}
