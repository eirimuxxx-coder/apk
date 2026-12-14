package com.example.premiumcarradio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var currentFreq = 98.5f
    private var activeSlot = 1
    private val minFreq = 87.5f
    private val maxFreq = 108.0f

    private lateinit var tvFrequency: TextView
    private lateinit var tvStationName: TextView
    private lateinit var tvActiveSlot: TextView

    private val defaultStations = mapOf(
        1 to Pair(98.5f, "M-1"),
        2 to Pair(100.1f, "Radiocentras"),
        3 to Pair(103.5f, "ZIP FM"),
        4 to Pair(105.9f, "LRT Radijas"),
        5 to Pair(94.9f, "Power Hit Radio"),
        6 to Pair(91.3f, "Russkoje Radio")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvFrequency = findViewById(R.id.tvFrequency)
        tvStationName = findViewById(R.id.tvStationName)
        tvActiveSlot = findViewById(R.id.tvActiveSlot)

        val prefs = getSharedPreferences("radio_prefs", Context.MODE_PRIVATE)
        currentFreq = prefs.getFloat("last_freq", 98.5f)
        activeSlot = prefs.getInt("active_slot", 1)

        findViewById<MaterialButton>(R.id.btnScanDown).setOnClickListener {
            stepFrequency(-0.5f)
        }
        findViewById<MaterialButton>(R.id.btnStepDown).setOnClickListener {
            stepFrequency(-0.1f)
        }
        findViewById<MaterialButton>(R.id.btnStepUp).setOnClickListener {
            stepFrequency(0.1f)
        }
        findViewById<MaterialButton>(R.id.btnScanUp).setOnClickListener {
            stepFrequency(0.5f)
        }

        findViewById<MaterialButton>(R.id.btnOpenSystemRadio).setOnClickListener {
            launchSystemRadioHardware()
        }

        val presetIds = listOf(
            R.id.btnPreset1, R.id.btnPreset2, R.id.btnPreset3,
            R.id.btnPreset4, R.id.btnPreset5, R.id.btnPreset6
        )

        presetIds.forEachIndexed { index, btnId ->
            val slot = index + 1
            val btn = findViewById<MaterialButton>(btnId)
            val savedFreq = prefs.getFloat("slot_${slot}_freq", defaultStations[slot]?.first ?: 98.5f)
            val savedName = prefs.getString("slot_${slot}_name", defaultStations[slot]?.second ?: "FM $slot") ?: "FM $slot"
            btn.text = String.format(Locale.US, "P%d\n%.1f", slot, savedFreq)

            btn.setOnClickListener {
                activeSlot = slot
                currentFreq = prefs.getFloat("slot_${slot}_freq", savedFreq)
                tvStationName.text = prefs.getString("slot_${slot}_name", savedName)
                updateDisplay()
                saveState()
                sendFytFrequencyBroadcast(currentFreq)
            }

            btn.setOnLongClickListener {
                prefs.edit()
                    .putFloat("slot_${slot}_freq", currentFreq)
                    .putString("slot_${slot}_name", String.format(Locale.US, "FM %.1f MHz", currentFreq))
                    .apply()
                btn.text = String.format(Locale.US, "P%d\n%.1f", slot, currentFreq)
                activeSlot = slot
                updateDisplay()
                Toast.makeText(this, getString(R.string.preset_saved, slot), Toast.LENGTH_SHORT).show()
                true
            }
        }

        updateDisplay()
    }

    private fun stepFrequency(delta: Float) {
        currentFreq += delta
        if (currentFreq > maxFreq) currentFreq = minFreq
        if (currentFreq < minFreq) currentFreq = maxFreq
        currentFreq = Math.round(currentFreq * 10f) / 10f
        tvStationName.text = getString(R.string.rds_searching)
        updateDisplay()
        saveState()
        sendFytFrequencyBroadcast(currentFreq)
    }

    private fun updateDisplay() {
        tvFrequency.text = String.format(Locale.US, "%.1f", currentFreq)
        tvActiveSlot.text = getString(R.string.active_slot_fmt, activeSlot)
    }

    private fun saveState() {
        getSharedPreferences("radio_prefs", Context.MODE_PRIVATE)
            .edit()
            .putFloat("last_freq", currentFreq)
            .putInt("active_slot", activeSlot)
            .apply()
    }

    private fun sendFytFrequencyBroadcast(freqMhz: Float) {
        val freqKhz = (freqMhz * 100).toInt()
        val intent = Intent("com.syu.radio.action.SET_FREQ").apply {
            putExtra("freq", freqKhz)
        }
        sendBroadcast(intent)
    }

    private fun launchSystemRadioHardware() {
        val knownPackages = listOf(
            "com.syu.radio",
            "com.android.fmradio",
            "com.ts.main.radio",
            "com.microntek.radio"
        )
        for (pkg in knownPackages) {
            val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                startActivity(launchIntent)
                return
            }
        }
        Toast.makeText(this, getString(R.string.hardware_radio_not_found), Toast.LENGTH_LONG).show()
    }
}
