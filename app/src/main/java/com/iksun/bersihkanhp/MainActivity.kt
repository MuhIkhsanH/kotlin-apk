package com.iksun.bersihkanhp

import android.app.Activity
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
import java.io.BufferedReader
import java.io.InputStreamReader

class MainActivity : Activity() {

    private val shizukuRequestCode = 1001
    private lateinit var statusText: TextView
    private lateinit var cleanButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            setBackgroundColor(Color.WHITE)
        }

        statusText = TextView(this).apply {
            text = "Tekan tombol di bawah untuk menutup semua aplikasi"
            textSize = 20f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 48)
        }

        cleanButton = Button(this).apply {
            text = "BERSIHKAN HP"
            textSize = 24f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2E7D32"))
            setPadding(48, 48, 48, 48)
            setOnClickListener { handleCleanClick() }
        }

        layout.addView(statusText)
        layout.addView(cleanButton)
        setContentView(layout)
    }

    private fun handleCleanClick() {
        if (!Shizuku.pingBinder()) {
            statusText.text = "Shizuku belum aktif. Buka Shizuku dulu ya."
            return
        }

        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(shizukuRequestCode)
            statusText.text = "Silakan izinkan Shizuku lalu tekan tombol lagi."
            return
        }

        cleanButton.isEnabled = false
        statusText.text = "Sedang membersihkan..."

        Thread {
            val killedCount = killAllUserApps()
            runOnUiThread {
                cleanButton.isEnabled = true
                statusText.text = "Selesai! $killedCount aplikasi ditutup."
                Toast.makeText(this, "HP sudah dibersihkan!", Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    private fun killAllUserApps(): Int {
        val pm = packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val myPkg = packageName
        var count = 0

        val ignored = setOf(
            myPkg,
            "moe.shizuku.privileged.api",
            "com.android.systemui",
            "com.google.android.inputmethod.latin"
        )

        for (app in packages) {
            val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val pkg = app.packageName
            if (!isSystem && pkg !in ignored) {
                if (forceStopPackage(pkg)) {
                    count++
                }
            }
        }
        return count
    }

    private fun forceStopPackage(pkg: String): Boolean {
        return try {
            val process: ShizukuRemoteProcess = Shizuku.newProcess(
                arrayOf("am", "force-stop", pkg),
                null,
                null
            )
            process.waitFor() == 0
        } catch (e: Exception) {
            false
        }
    }
}