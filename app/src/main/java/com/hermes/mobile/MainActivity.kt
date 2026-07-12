package com.hermes.mobile

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
        }

        val title = TextView(this).apply { text = "Hermes Mobile" }
        root.addView(title)

        val chatLog = ScrollView(this)
        val logContent = TextView(this).apply { id = android.R.id.content }
        chatLog.addView(logContent)
        root.addView(chatLog, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val input = EditText(this).apply { hint = "输入消息..." }
        root.addView(input)

        val sendBtn = Button(this).apply {
            text = "发送"
            setOnClickListener {
                logContent.append("
你: " + input.text)
                input.setText("")
            }
        }
        root.addView(sendBtn)

        setContentView(root)
    }
}
