package com.wink.sealhome

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.wink.sealhome.engine.Jinkoujue
import com.wink.sealhome.util.LunarCalendar
import java.time.LocalDateTime

/** 飞宫小奇门结果页 —— 1:1 还原问心处：四值旬空信息卡 + 按时支的 12 张飞宫盘图 */
class XiaoqimenResultActivity : AppCompatActivity() {

    private val INK = Color.parseColor("#262932")
    private val LABEL = Color.parseColor("#A39E93")
    private val LINE = Color.parseColor("#F0EEE8")

    private val ZIWUX = arrayOf("木", "木", "火", "火", "土", "土", "金", "金", "水", "水")
    private val ZIWUZ = arrayOf("水", "土", "木", "木", "土", "火", "火", "土", "金", "金", "土", "水")
    private val WX_COLOR = mapOf(
        "木" to Color.parseColor("#3A7A52"), "火" to Color.parseColor("#C0483B"),
        "土" to Color.parseColor("#8A5A32"), "金" to Color.parseColor("#B38024"),
        "水" to Color.parseColor("#2669A8")
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tv(text: String, color: Int, size: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = text
        t.setTextColor(color)
        t.textSize = size.toFloat()
        if (bold) t.setTypeface(null, Typeface.BOLD)
        t.typeface = Typeface.SERIF
        return t
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        val bg = GradientDrawable()
        bg.setColor(Color.WHITE)
        bg.cornerRadius = dp(10).toFloat()
        c.background = bg
        c.setPadding(dp(14), dp(14), dp(14), dp(14))
        c.elevation = dp(1).toFloat()
        return c
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_jinkoujue_result)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        show()
    }

    private fun xunKong(gzIdx: Int): String {
        val xunStart = gzIdx - (gzIdx % 10)
        val a = (xunStart + 10) % 12
        val b = (xunStart + 11) % 12
        return LunarCalendar.DIZHI[a].toString() + LunarCalendar.DIZHI[b] + "空"
    }

    private fun infoRow(label: String, build: LinearLayout.() -> Unit): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val lb = tv(label, LABEL, 13)
        lb.layoutParams = LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(lb)
        build(row)
        return row
    }

    private fun hLine(color: Int, h: Int, l: Int, t: Int): View {
        val v = View(this)
        v.setBackgroundColor(color)
        v.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(h)).apply {
            setMargins(dp(l), dp(t), dp(l), 0)
        }
        return v
    }

    private fun show() {
        val calType = intent.getIntExtra("calType", 0)
        val hour = intent.getIntExtra("hour", 12)

        val dt: LocalDateTime
        val lun: LunarCalendar.LunarDate
        if (calType == 1 && intent.hasExtra("lunarYear")) {
            val ly = intent.getIntExtra("lunarYear", 0)
            val lm = intent.getIntExtra("lunarMonth", 1)
            val ld = intent.getIntExtra("lunarDay", 1)
            val leap = intent.getBooleanExtra("lunarLeap", false)
            dt = (Jinkoujue.lunarToSolar(lm, ld, leap, ly) ?: java.time.LocalDate.now()).atTime(hour, 0)
            lun = LunarCalendar.fromDateTime(dt)
        } else {
            dt = LocalDateTime.of(intent.getIntExtra("year", 2000), intent.getIntExtra("month", 1),
                intent.getIntExtra("day", 1), hour, 0)
            lun = LunarCalendar.fromDateTime(dt)
        }

        val hIdx = ((hour + 1) / 2) % 12
        val hZhi = LunarCalendar.DIZHI[hIdx]
        val yearGZ = lun.yearGanZhi
        val monthGZ = lun.monthGanZhi
        val dayGZ = lun.dayGanZhi
        val hourGZ = Jinkoujue.GAN[((Jinkoujue.GAN.indexOf(dayGZ[0].toString()) % 5) * 2 + hIdx) % 10].toString() + hZhi
        val yearGzIdx = Jinkoujue.GAN.indexOf(yearGZ[0].toString()) * 6 + LunarCalendar.DIZHI.indexOf(yearGZ[1].toString())
        var dayGzIdx = 0
        for (k in 0 until 60) {
            if (k % 10 == Jinkoujue.GAN.indexOf(dayGZ[0].toString()) && k % 12 == LunarCalendar.DIZHI.indexOf(dayGZ[1].toString())) { dayGzIdx = k; break }
        }

        val container = findViewById<LinearLayout>(R.id.resultContainer)
        container.removeAllViews()

        // ───── 信息卡 ─────
        val c = card()
        c.addView(infoRow("公历") {
            addView(tv(String.format("%d-%02d-%02d %02d时", dt.year, dt.monthValue, dt.dayOfMonth, hour), INK, 14))
        })
        c.addView(infoRow("农历") {
            val leap = if (lun.isLeap) "闰" else ""
            addView(tv("${leap}${lun.month}月${lun.day}日 ${hZhi}时", INK, 14))
        })
        c.addView(hLine(LINE, 1, 10, 11))
        val szRow = LinearLayout(this)
        szRow.orientation = LinearLayout.HORIZONTAL
        szRow.gravity = Gravity.CENTER_VERTICAL
        val szLb = tv("四值", LABEL, 13)
        szLb.layoutParams = LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT)
        szRow.addView(szLb)
        val groups = LinearLayout(this)
        groups.orientation = LinearLayout.HORIZONTAL
        groups.gravity = Gravity.CENTER_VERTICAL
        groups.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) }
        listOf(yearGZ, monthGZ, dayGZ, hourGZ).forEachIndexed { i, gz ->
            if (i > 0) groups.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            val pair = LinearLayout(this)
            pair.orientation = LinearLayout.HORIZONTAL
            pair.gravity = Gravity.CENTER_VERTICAL
            val wxg = ZIWUX[Jinkoujue.GAN.indexOf(gz[0].toString())]
            val wxz = ZIWUZ[LunarCalendar.DIZHI.indexOf(gz[1].toString())]
            pair.addView(tv(gz[0].toString(), WX_COLOR[wxg] ?: INK, 15))
            pair.addView(tv(gz[1].toString(), WX_COLOR[wxz] ?: INK, 15))
            groups.addView(pair)
        }
        szRow.addView(groups)
        c.addView(szRow)
        c.addView(hLine(LINE, 1, 10, 10))
        c.addView(infoRow("年空") { addView(tv(xunKong(yearGzIdx), INK, 14)) })
        c.addView(hLine(LINE, 1, 10, 10))
        c.addView(infoRow("日空") { addView(tv(xunKong(dayGzIdx), INK, 14)) })
        container.addView(c)

        // ───── 飞宫盘图（按时支 1..12，与问心处 /static/pages/xq/ 同源）─────
        val picCard = card()
        picCard.setPadding(dp(8), dp(8), dp(8), dp(8))
        val img = ImageView(this)
        img.adjustViewBounds = true
        val ins = assets.open("xq/${hIdx + 1}.png")
        img.setImageBitmap(BitmapFactory.decodeStream(ins))
        ins.close()
        img.setOnClickListener {
            Toast.makeText(this, "${hZhi}时 · 飞宫小奇门盘", Toast.LENGTH_SHORT).show()
        }
        picCard.addView(img)
        container.addView(picCard)
    }
}
