package com.example.networklatencytest.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.networklatencytest.R
import java.util.Random

class MainActivity : AppCompatActivity() {

    private var titleClickCount = 0
    private var isTesting = false
    private val handler = Handler(Looper.getMainLooper())
    private val random = Random()

    private lateinit var tvTitle: TextView
    private lateinit var btnStartTest: Button
    private lateinit var tvLatency1: TextView
    private lateinit var tvLatency2: TextView
    private lateinit var tvLatency3: TextView
    private lateinit var tvLatency4: TextView

    private val updateRunnable = object : Runnable {
        override fun run() {
            if (isTesting) {
                updateLatencyValues()
                handler.postDelayed(this, 2000)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvTitle = findViewById(R.id.tvTitle)
        btnStartTest = findViewById(R.id.btnStartTest)
        tvLatency1 = findViewById(R.id.tvLatency1)
        tvLatency2 = findViewById(R.id.tvLatency2)
        tvLatency3 = findViewById(R.id.tvLatency3)
        tvLatency4 = findViewById(R.id.tvLatency4)

        // Title click handler - 3 clicks to enter accounting
        tvTitle.setOnClickListener {
            titleClickCount++
            if (titleClickCount >= 3) {
                enterAccountingMode()
            }
        }

        // Start test button
        btnStartTest.setOnClickListener {
            if (!isTesting) {
                startMockTest()
            } else {
                stopMockTest()
            }
        }
    }

    private fun enterAccountingMode() {
        val intent = Intent(this, AccountingActivity::class.java)
        startActivity(intent)
        // Reset click count but don't finish - allow returning to this screen
        titleClickCount = 0
    }

    private fun startMockTest() {
        isTesting = true
        btnStartTest.text = "停止测试"
        updateLatencyValues()
        handler.postDelayed(updateRunnable, 2000)
    }

    private fun stopMockTest() {
        isTesting = false
        btnStartTest.text = "开始测试"
        handler.removeCallbacks(updateRunnable)
    }

    private fun updateLatencyValues() {
        val latency1 = random.nextInt(30) + 15  // 15-45ms
        val latency2 = random.nextInt(40) + 20  // 20-60ms
        val latency3 = random.nextInt(60) + 40  // 40-100ms
        val latency4 = random.nextInt(35) + 18  // 18-53ms

        setLatencyValue(tvLatency1, latency1)
        setLatencyValue(tvLatency2, latency2)
        setLatencyValue(tvLatency3, latency3)
        setLatencyValue(tvLatency4, latency4)
    }

    private fun setLatencyValue(textView: TextView, latency: Int) {
        textView.text = "$latency ms"
        val color = when {
            latency < 50 -> R.color.latency_good
            latency < 80 -> R.color.latency_medium
            else -> R.color.latency_bad
        }
        textView.setTextColor(ContextCompat.getColor(this, color))
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateRunnable)
    }
}
