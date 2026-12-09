package com.example.rio_player.player

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

enum class ShakeAction(
    val titleEs: String,
    val descriptionEs: String
) {
    NEXT_SONG("Siguiente canción ⏭️", "Salta a la pista siguiente de tu cola"),
    PREVIOUS_SONG("Canción anterior ⏮️", "Vuelve a la canción anterior"),
    PLAY_PAUSE("Reproducir / Pausar ⏯️", "Alterna entre reproducción y pausa"),
    SHUFFLE_RANDOM("Canción aleatoria 🔀", "Salta a una pista al azar de tu biblioteca"),
    TOGGLE_FAVORITE("Marcar / quitar favorita ❤️", "Agrega o quita la canción actual de Favoritas"),
    OPEN_CAR_MODE("Abrir Modo Auto 🚗", "Abre la vista de conducción con controles gigantes")
}

enum class ShakeSensitivity(
    val labelEs: String,
    val gForceThreshold: Float
) {
    LOW("Suave", 2.05f),
    MEDIUM("Media", 2.55f),
    HIGH("Fuerte", 3.25f)
}

@Immutable
data class ShakeGestureSettings(
    val enabled: Boolean = false,
    val action: ShakeAction = ShakeAction.NEXT_SONG,
    val sensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM
)

/**
 * Persistent & reactive configuration + accelerometer shake detector for Rio Player.
 */
object ShakeGestureManager {

    private const val PREFS_NAME = "rio_shake_gesture_prefs"
    private const val KEY_ENABLED = "shake_enabled"
    private const val KEY_ACTION = "shake_action"
    private const val KEY_SENSITIVITY = "shake_sensitivity"
    private const val EARTH_GRAVITY = SensorManager.GRAVITY_EARTH
    const val DEFAULT_COOLDOWN_MS = 1150L

    private val _settings = MutableStateFlow(ShakeGestureSettings())
    val settings: StateFlow<ShakeGestureSettings> = _settings.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context): ShakeGestureSettings {
        if (!loaded) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val enabled = prefs.getBoolean(KEY_ENABLED, false)
            val actionName = prefs.getString(KEY_ACTION, ShakeAction.NEXT_SONG.name)
            val sensName = prefs.getString(KEY_SENSITIVITY, ShakeSensitivity.MEDIUM.name)
            _settings.value = ShakeGestureSettings(
                enabled = enabled,
                action = ShakeAction.entries.firstOrNull { it.name == actionName } ?: ShakeAction.NEXT_SONG,
                sensitivity = ShakeSensitivity.entries.firstOrNull { it.name == sensName } ?: ShakeSensitivity.MEDIUM
            )
            loaded = true
        }
        return _settings.value
    }

    fun updateSettings(context: Context, transform: (ShakeGestureSettings) -> ShakeGestureSettings) {
        val updated = transform(ensureLoaded(context))
        _settings.value = updated
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, updated.enabled)
            .putString(KEY_ACTION, updated.action.name)
            .putString(KEY_SENSITIVITY, updated.sensitivity.name)
            .apply()
    }

    /** Pure G-force calculation from raw accelerometer axis values (m/s^2). */
    fun computeGForce(x: Float, y: Float, z: Float): Float {
        val gx = x / EARTH_GRAVITY
        val gy = y / EARTH_GRAVITY
        val gz = z / EARTH_GRAVITY
        return sqrt((gx * gx + gy * gy + gz * gz).toDouble()).toFloat()
    }

    /** Pure threshold + cooldown check for unit testing and sensor callbacks. */
    fun shouldTriggerShake(
        gForce: Float,
        sensitivity: ShakeSensitivity,
        nowMs: Long,
        lastTriggerMs: Long,
        cooldownMs: Long = DEFAULT_COOLDOWN_MS
    ): Boolean {
        if (gForce < sensitivity.gForceThreshold) return false
        return (nowMs - lastTriggerMs) >= cooldownMs
    }

    /**
     * Registers a lifecycle-scoped accelerometer listener and returns a clean unregister callback.
     */
    fun registerListener(
        context: Context,
        sensitivityProvider: () -> ShakeSensitivity,
        onShakeDetected: () -> Unit
    ): () -> Unit {
        val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return {}
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return {}

        var lastTriggerMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val values = event?.values ?: return
                if (values.size < 3) return
                val gForce = computeGForce(values[0], values[1], values[2])
                val now = System.currentTimeMillis()
                if (shouldTriggerShake(gForce, sensitivityProvider(), now, lastTriggerMs)) {
                    lastTriggerMs = now
                    onShakeDetected()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = runCatching {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }.getOrDefault(false)

        return {
            if (registered) {
                runCatching { sensorManager.unregisterListener(listener) }
            }
        }
    }
}
