package com.wink.sealhome

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.wink.sealhome.engine.Qiduweng
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** 戚都翁表单页 —— 点「排盘」跳独立结果页 */
class QiduwengActivity : AppCompatActivity() {

    private lateinit var etDate: EditText
    private lateinit var etQuestion: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qiduweng)

        etDate = findViewById(R.id.etDate)
        etQuestion = findViewById(R.id.etQuestion)
        etDate.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnCast).setOnClickListener { cast() }
    }

    private fun cast() {
        val dt: LocalDateTime
        try {
            dt = LocalDateTime.parse(etDate.text.toString().trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        } catch (e: Exception) {
            Toast.makeText(this, "排盘失败：${e.message}", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(this, QiduwengResultActivity::class.java)
            .putExtra("dt", dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
            .putExtra("question", etQuestion.text.toString()))
    }
}
