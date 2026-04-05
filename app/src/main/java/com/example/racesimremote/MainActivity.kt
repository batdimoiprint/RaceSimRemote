package com.example.racesimremote

import android.content.Context
import android.content.pm.ActivityInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.MotionEvent
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var rotationSensor: Sensor? = null

    private lateinit var tvPitch: TextView
    private lateinit var tvSteering: TextView
    private lateinit var sbThrottle: SeekBar
    private lateinit var sbBrake: SeekBar
    private lateinit var btnGearUp: Button
    private lateinit var btnGearDown: Button

    private val rotationMatrix = FloatArray(9)
    private val orientation    = FloatArray(3)

    // Using the IP from your current file
    private val udp = UdpSender("192.168.1.6", 3000)

    private var currentSteering = 0f
    private var currentThrottle = 0
    private var currentBrake = 0
    private var currentButtons = 0 // 1: Gear Up, 2: Gear Down, 0: None

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Force Landscape mode
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContentView(R.layout.activity_main)

        tvPitch     = findViewById(R.id.tvPitch)
        tvSteering  = findViewById(R.id.tvSteering)
        sbThrottle  = findViewById(R.id.sbThrottle)
        sbBrake     = findViewById(R.id.sbBrake)
        btnGearUp   = findViewById(R.id.btnGearUp)
        btnGearDown = findViewById(R.id.btnGearDown)

        // Setup Sliders with auto-reset to 0 on release
        setupAutoResetSeekBar(sbThrottle) { value -> currentThrottle = value }
        setupAutoResetSeekBar(sbBrake) { value -> currentBrake = value }

        // Gear Up Button
        btnGearUp.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    currentButtons = 1
                    v.isPressed = true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    currentButtons = 0
                    v.isPressed = false
                    v.performClick()
                }
            }
            true
        }

        // Gear Down Button
        btnGearDown.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    currentButtons = 2
                    v.isPressed = true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    currentButtons = 0
                    v.isPressed = false
                    v.performClick()
                }
            }
            true
        }

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

        if (rotationSensor == null) {
            tvSteering.text = "sensor not available"
        }
    }

    private fun setupAutoResetSeekBar(seekBar: SeekBar, onValueChanged: (Int) -> Unit) {
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                onValueChanged(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.progress = 0
                onValueChanged(0)
            }
        })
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

    override fun onDestroy() {
        super.onDestroy()
        udp.close()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_GAME_ROTATION_VECTOR) return

        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        SensorManager.getOrientation(rotationMatrix, orientation)

        val pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
        currentSteering = (pitch / 45f * 100f).coerceIn(-100f, 100f)

        tvPitch.text    = "pitch:    %.1f°".format(pitch)
        tvSteering.text = "steering: %.1f%%".format(-currentSteering)

        udp.send(currentSteering, currentThrottle, currentBrake, currentButtons)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
}
