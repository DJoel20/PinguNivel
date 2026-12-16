package com.example.pinguinivel

import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensores: SensorManager
    private lateinit var vista: NivelView
    private var giroscopio: Sensor? = null
    private var acelerometro: Sensor? = null

    private var roll = 0f          // inclinación izquierda/derecha
    private var pitch = 0f         // inclinación arriba/abajo
    private var accRoll = 0f
    private var accPitch = 0f
    private var ultimoTiempo = 0L
    private var iniciado = false
    private var estabaNivelado = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        supportActionBar?.hide()

        sensores = getSystemService(SENSOR_SERVICE) as SensorManager
        giroscopio = sensores.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        acelerometro = sensores.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        vista = NivelView(this)
        vista.hayGiroscopio = giroscopio != null
        setContentView(vista)
    }

    // Administración de sensores: se activan solo con la app visible
    override fun onResume() {
        super.onResume()
        iniciado = false
        ultimoTiempo = 0L
        giroscopio?.let { sensores.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        acelerometro?.let { sensores.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    override fun onPause() {
        super.onPause()
        sensores.unregisterListener(this)
    }

    override fun onSensorChanged(e: SensorEvent) {
        val x = e.values[0]
        val y = e.values[1]
        val z = e.values[2]

        if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            accRoll = grados(atan2(x, sqrt(y * y + z * z)))
            accPitch = grados(atan2(y, sqrt(x * x + z * z)))
            if (!iniciado) {
                roll = accRoll
                pitch = accPitch
                iniciado = true
            }
            // Sin giroscopio: solo suavizamos el acelerómetro
            if (giroscopio == null) actualizar(0.9f, 0f, 0f)
        } else if (e.sensor.type == Sensor.TYPE_GYROSCOPE && iniciado) {
            if (ultimoTiempo != 0L) {
                val dt = (e.timestamp - ultimoTiempo) / 1_000_000_000f
                // El giroscopio da velocidad (rad/s): velocidad x tiempo = ángulo
                actualizar(0.98f, -grados(y) * dt, grados(x) * dt)
            }
            ultimoTiempo = e.timestamp
        }
    }

    // Filtro complementario: el giroscopio responde rápido,
    // el acelerómetro corrige la deriva
    private fun actualizar(alfa: Float, dRoll: Float, dPitch: Float) {
        roll = alfa * (roll + dRoll) + (1 - alfa) * accRoll
        pitch = alfa * (pitch + dPitch) + (1 - alfa) * accPitch
        // En horizontal los ejes de la pantalla están girados 90°
        vista.mostrar(-pitch, roll)

        val error = maxOf(abs(vista.roll), abs(vista.pitch))
        if (error < 1f && !estabaNivelado) {
            vibrar()
            estabaNivelado = true
        } else if (error > 2f) {
            estabaNivelado = false
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrar() {
        val vibrador = getSystemService(VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrador.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrador.vibrate(300)
        }
    }

    private fun grados(rad: Float) = Math.toDegrees(rad.toDouble()).toFloat()

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}