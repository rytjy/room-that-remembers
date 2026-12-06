package com.rtjy.roomthatremembers.platform

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MemorySetupActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("rtm_memory", MODE_PRIVATE)
        val existing = prefs.getString("user_line", "")
        if (!existing.isNullOrBlank() || prefs.getBoolean("user_line_asked", false)) {
            startSpatial()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 160, 64, 64)
            setBackgroundColor(0xFF0C0F0E.toInt())
        }

        fun label(text: String, sizeSp: Float, color: Int = 0xFFFFD9A0.toInt()): TextView =
            TextView(this).apply {
                this.text = text
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
                setTextColor(color)
                setPadding(0, 0, 0, 24)
            }

        root.addView(label("先留下一句话", 30f))
        root.addView(label("它会出现在窗台。只存在本机，不需要账号。", 18f, 0xFF9C9A93.toInt()))

        val input = EditText(this).apply {
            hint = "20 字以内，例如：那天你在这里笑了一下"
            setSingleLine(true)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTextColor(0xFFF0E8DA.toInt())
            setHintTextColor(0xFF8F8B82.toInt())
            setPadding(24, 24, 24, 24)
        }
        root.addView(input, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val save = Button(this).apply {
            text = "留下"
            setOnClickListener {
                val line = input.text.toString().trim().take(20)
                if (line.isNotEmpty()) prefs.edit().putString("user_line", line).apply()
                prefs.edit().putBoolean("user_line_asked", true).apply()
                startSpatial()
            }
        }
        root.addView(save, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 32 })

        val skip = Button(this).apply {
            text = "用默认"
            setOnClickListener {
                prefs.edit().putBoolean("user_line_asked", true).apply()
                startSpatial()
            }
        }
        root.addView(skip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 12 })

        setContentView(root)
    }

    private fun startSpatial() {
        startActivity(Intent(this, LaunchActivity::class.java))
        finish()
    }
}
