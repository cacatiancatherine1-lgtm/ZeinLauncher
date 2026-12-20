package com.zein.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import org.json.JSONObject
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var logView: TextView
    private lateinit var versionSpinner: Spinner
    private lateinit var ramLabel: TextView
    private var selectedRam = 2048

    private fun cardBg(colorHex: String, radius: Float = 28f): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(colorHex))
            cornerRadius = radius
            setStroke(2, Color.parseColor("#1E293B"))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B0E14"))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(42, 64, 42, 48)
        }

        val title = TextView(this).apply {
            text = "ZEIN LAUNCHER"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#38BDF8"))
        }

        val subtitle = TextView(this).apply {
            text = "Original Mobile Companion & Server Launcher"
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 6, 0, 32)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg("#121824")
            setPadding(36, 36, 36, 36)
        }

        val nameInput = EditText(this).apply {
            hint = "Player Name"
            setText("ZeinPlayer")
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            background = cardBg("#0B0E14", 18f)
            setPadding(28, 24, 28, 24)
        }

        val versionTitle = TextView(this).apply {
            text = "Minecraft Release Versions (Mojang API)"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
            setPadding(0, 26, 0, 8)
        }

        versionSpinner = Spinner(this).apply {
            background = cardBg("#0B0E14", 18f)
            setPadding(16, 16, 16, 16)
        }

        ramLabel = TextView(this).apply {
            text = "Allocated RAM Profile: 2048 MB"
            setTextColor(Color.WHITE)
            setPadding(0, 28, 0, 8)
        }

        val ramSeek = SeekBar(this).apply {
            max = 6
            progress = 1
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    selectedRam = (p + 1) * 1024
                    ramLabel.text = "Allocated RAM Profile: $selectedRam MB"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val serverInput = EditText(this).apply {
            hint = "Server IP:Port (e.g. play.yourserver.net:19132)"
            setText("play.zeinmc.net:19132")
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            background = cardBg("#0B0E14", 18f)
            setPadding(28, 24, 28, 24)
        }

        val joinBtn = Button(this).apply {
            text = "LAUNCH / JOIN SERVER"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#38BDF8"), Color.parseColor("#2563EB"))
            ).apply { cornerRadius = 22f }
            setPadding(0, 32, 0, 32)
            setOnClickListener {
                val player = nameInput.text.toString().ifBlank { "ZeinPlayer" }
                val parts = serverInput.text.toString().trim().split(":")
                val host = parts.getOrNull(0) ?: "localhost"
                val port = parts.getOrNull(1) ?: "19132"
                appendLog("[ZEIN] Profile: $player | RAM: ${selectedRam}MB | Version: ${versionSpinner.selectedItem}")
                try {
                    val uri = Uri.parse("minecraft://?addExternalServer=ZeinServer|$host:$port")
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                } catch (e: Exception) {
                    appendLog("[INFO] Walang naka-install na Minecraft Bedrock handler sa device.")
                }
            }
        }

        logView = TextView(this).apply {
            text = "[ZEIN] Ready.\n"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#CBD5E1"))
            background = cardBg("#07090D", 18f)
            setPadding(24, 24, 24, 24)
        }

        card.addView(nameInput)
        card.addView(versionTitle)
        card.addView(versionSpinner)
        card.addView(ramLabel)
        card.addView(ramSeek)
        card.addView(TextView(this).apply { setPadding(0, 12, 0, 12) })
        card.addView(serverInput)
        card.addView(TextView(this).apply { setPadding(0, 12, 0, 12) })
        card.addView(joinBtn)

        root.addView(title)
        root.addView(subtitle)
        root.addView(card)
        root.addView(TextView(this).apply {
            text = "Console"
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 28, 0, 10)
        })
        root.addView(logView)
        scroll.addView(root)
        setContentView(scroll)

        fetchMojangVersions()
    }

    private fun appendLog(msg: String) {
        runOnUiThread { logView.append("$msg\n") }
    }

    private fun fetchMojangVersions() {
        thread {
            try {
                val jsonStr = URL("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").readText()
                val versions = JSONObject(jsonStr).getJSONArray("versions")
                val list = mutableListOf<String>()
                for (i in 0 until versions.length()) {
                    val obj = versions.getJSONObject(i)
                    if (obj.getString("type") == "release") {
                        list.add("Minecraft " + obj.getString("id"))
                        if (list.size >= 15) break
                    }
                }
                runOnUiThread {
                    val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, list)
                    versionSpinner.adapter = adapter
                }
                appendLog("[ZEIN] Loaded ${list.size} Mojang versions.")
            } catch (e: Exception) {
                appendLog("[ERROR] Manifest load failed: ${e.message}")
            }
        }
    }
}
