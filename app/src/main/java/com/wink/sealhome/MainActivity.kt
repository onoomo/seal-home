package com.wink.sealhome

import android.os.Bundle
import android.widget.LinearLayout
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * 圆形印章首页 —— 问心处首页移植预览（纯 View/XML，与 Compose 版解耦）
 * 五枚圆章：双字核心术语 + 术法名，夜市摊配色。
 */
class MainActivity : AppCompatActivity() {

    private data class Seal(val term: String, val name: String)

    private val seals = listOf(
        Seal("小", "小六壬"),
        Seal("虚", "潜虚"),
        Seal("行", "五行占"),
        Seal("戚", "戚都翁"),
        Seal("金", "金口诀"),
        Seal("紫", "紫微斗数")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val holderIds = intArrayOf(R.id.seal1, R.id.seal2, R.id.seal3, R.id.seal4, R.id.seal5, R.id.seal6)
        for (i in holderIds.indices) {
            val holder = findViewById<LinearLayout>(holderIds[i])
            val s = seals[i]
            holder.findViewById<TextView>(R.id.tvTerm).text = s.term
            holder.findViewById<TextView>(R.id.tvName).text = s.name
            holder.setOnClickListener {
                when (s.name) {
                    "戚都翁" -> startActivity(android.content.Intent(this, QiduwengActivity::class.java))
                    "金口诀" -> startActivity(android.content.Intent(this, JinkoujueActivity::class.java))
                    "紫微斗数" -> startActivity(android.content.Intent(this, ZiweiActivity::class.java))
                    else -> Toast.makeText(this, "进「${s.name}」摊位（预览，未接功能）", Toast.LENGTH_SHORT).show()
                }
            }
        }
        findViewById<View>(R.id.btnSettings).setOnClickListener {
            Toast.makeText(this, "设置（预览，未接功能）", Toast.LENGTH_SHORT).show()
        }
    }
}
