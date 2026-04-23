package com.haowei.test

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initButtons()
    }

    private fun initButtons() {
        // 效果1按钮 - 跳转到GangedTabActivity
        findViewById<Button>(R.id.btn_effect1).setOnClickListener {
            val intent = Intent(this, GangedTabActivity::class.java)
            startActivity(intent)
        }

        // 效果2按钮 - 空实现
        findViewById<Button>(R.id.btn_effect2).setOnClickListener {
            showToast("效果2功能开发中")
        }

        // 效果3按钮 - 空实现
        findViewById<Button>(R.id.btn_effect3).setOnClickListener {
            showToast("效果3功能开发中")
        }

        // 效果4按钮 - 空实现
        findViewById<Button>(R.id.btn_effect4).setOnClickListener {
            showToast("效果4功能开发中")
        }

        // 效果5按钮 - 空实现
        findViewById<Button>(R.id.btn_effect5).setOnClickListener {
            showToast("效果5功能开发中")
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}