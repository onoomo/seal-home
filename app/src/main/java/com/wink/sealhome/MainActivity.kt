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
        Seal("奇", "小奇门")
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val grid = findViewById<android.widget.GridLayout>(R.id.sealGrid)
        for (s in seals) {
            val item = layoutInflater.inflate(R.layout.item_seal, grid, false)
            item.findViewById<TextView>(R.id.tvTerm).text = s.term
            item.findViewById<TextView>(R.id.tvName).text = s.name
            item.setOnClickListener {
                when (s.name) {
                    "戚都翁" -> startActivity(android.content.Intent(this, QiduwengActivity::class.java))
                    "金口诀" -> startActivity(android.content.Intent(this, JinkoujueActivity::class.java))
                    "小奇门" -> startActivity(android.content.Intent(this, XiaoqimenActivity::class.java))
                    else -> Toast.makeText(this, "进「${s.name}」摊位（预览，未接功能）", Toast.LENGTH_SHORT).show()
                }
            }
            val p = android.widget.GridLayout.LayoutParams()
            p.columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f)
            p.width = 0
            p.setMargins(dp(4), dp(10), dp(4), dp(2))
            grid.addView(item, p)
        }
        findViewById<View>(R.id.btnSettings).setOnClickListener {
            Toast.makeText(this, "设置（预览，未接功能）", Toast.LENGTH_SHORT).show()
        }
    }
}
