package com.example.magic

import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.abs
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var magnetometer: Sensor? = null
    private lateinit var rootView: View

    private var lastMagnitude = -1f
    private var smoothedDelta = 0f

    // Tuning parameters
    private val smoothingFactor = 0.15f  // lower = slower response, less jitter
    private val maxDelta = 40f           // µT — disturbance that maps to full red

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Full screen, keep screen on
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_FULLSCREEN
        )

        rootView = View(this)
        rootView.setBackgroundColor(Color.HSVToColor(floatArrayOf(240f, 1f, 1f))) // start blue
        setContentView(rootView)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (magnetometer == null) {
            rootView.setBackgroundColor(Color.DKGRAY) // gray = no sensor
        }
    }

    override fun onResume() {
        super.onResume()
        magnetometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_FASTEST)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val magnitude = sqrt(x * x + y * y + z * z)

        // Skip first reading — just record baseline
        if (lastMagnitude < 0f) {
            lastMagnitude = magnitude
            return
        }

        val delta = abs(magnitude - lastMagnitude)
        lastMagnitude = magnitude

        // Exponential moving average to smooth noise
        smoothedDelta = smoothedDelta * (1f - smoothingFactor) + delta * smoothingFactor

        // Map smoothedDelta → hue: calm=blue (240°) , disturbed=red (0°)
        val normalized = (smoothedDelta / maxDelta).coerceIn(0f, 1f)
        val hue = 240f * (1f - normalized)

        val color = Color.HSVToColor(floatArrayOf(hue, 1f, 1f))
        rootView.setBackgroundColor(color)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
