package com.byd.launcher

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import android.graphics.Color
import android.view.Gravity

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "BYD PRO LAUNCHER\nالنسخة الأولى تعمل بنجاح!"
            textSize = 32f
            setTextColor(Color.CYAN)
            setBackgroundColor(Color.parseColor("#0D1117"))
            gravity = Gravity.CENTER
        }
        setContentView(tv)
    }
}
