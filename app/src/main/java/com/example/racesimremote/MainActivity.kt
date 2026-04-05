package com.example.racesimremote

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var rotationSensor: Sensor? = null

    private lateinit var tvPitch: TextView
    private lateinit var tvSteering: TextView

    private val rotationMatrix = FloatArray(9)
    private val orientation   = FloatArray(3)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvPitch    = findViewById(R.id.tvPitch)
        tvSteering = findViewById(R.id.tvSteering)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        // game rotation vector: fused gyro + accelerometer, no magnetometer
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

        if (rotationSensor == null) {
            tvSteering.text = "sensor not available"
        }
    }

    override fun onResume() {
        super.onResume()
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_GAME_ROTATION_VECTOR) return

        // convert quaternion to rotation matrix, then to euler angles in degrees
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        SensorManager.getOrientation(rotationMatrix, orientation)

        // orientation[1] = pitch = forward/back tilt = your steering axis
        // in landscape with volume buttons up, tilting left/right maps to pitch
        val pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()

        // clamp to -45 to +45 degrees, map to -100% to +100%
        val steering = (pitch / 45f * 100f).coerceIn(-100f, 100f)

        tvPitch.text   = "pitch:    %.1f°".format(pitch)
        tvSteering.text = "steering: %.1f%%".format(steering)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
}
