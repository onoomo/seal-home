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
        setContentView(R.layout.activity_xiaoqimen_result)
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
        lb.layoutParams = LinearLayout.LayoutParams(dp(100), LinearLayout.LayoutParams.WRAP_CONTENT)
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


    private fun cnYear(y: Int): String {
        val digits = arrayOf("〇", "一", "二", "三", "四", "五", "六", "七", "八", "九")
        return "${digits[y / 1000]}${digits[y / 100 % 10]}${digits[y / 10 % 10]}${digits[y % 10]}"
    }

    private fun lunarCnText(lun: LunarCalendar.LunarDate): String {
        val leap = if (lun.isLeap) "闰" else ""
        val m = arrayOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")[(lun.month - 1 + 12) % 12]
        return "${cnYear(lun.year)}年${leap}${m}月${dayCn(lun.day)}"
    }

    private fun dayCn(d: Int): String = when {
        d == 10 -> "初十"; d == 20 -> "二十"; d == 30 -> "三十"
        d < 10 -> "初" + arrayOf("一","二","三","四","五","六","七","八","九")[d]
        d < 20 -> "十" + arrayOf("一","二","三","四","五","六","七","八","九")[d - 10]
        else -> "廿" + arrayOf("一","二","三","四","五","六","七","八","九")[d - 20]
    }

    private fun wuxingPair(gz: String): String =
        (ZIWUX[Jinkoujue.GAN.indexOf(gz[0].toString())]) + (ZIWUZ[LunarCalendar.DIZHI.indexOf(gz[1].toString())])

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

        // ───── 信息卡（1:1 原版：公历（阳历）/农历（阴历）/五行属性）─────
        val c = card()
        val lunarInput = if (calType == 1 && intent.hasExtra("lunarYear")) {
            "${cnYear(intent.getIntExtra("lunarYear", 0))}年${if (intent.getBooleanExtra("lunarLeap", false)) "闰" else ""}${arrayOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")[(intent.getIntExtra("lunarMonth", 1) - 1 + 12) % 12]}月${dayCn(intent.getIntExtra("lunarDay", 1))}"
        } else lunarCnText(lun)
        val infoRows = listOf(
            Pair("公历（阳历）", String.format("%d-%02d-%02d", dt.year, dt.monthValue, dt.dayOfMonth)),
            Pair("农历（阴历）", lunarInput),
            Pair("五行属性", listOf(yearGZ, monthGZ, dayGZ, hourGZ).joinToString("  ") { wuxingPair(it) })
        )
        infoRows.forEachIndexed { i, (label, value) ->
            if (i > 0) c.addView(hLine(LINE, 1, 10, 10))
            c.addView(infoRow(label) { addView(tv(value, INK, 14)) })
        }
        container.addView(c)

        // ───── 盘卡：头部四值+旬空行（1:1 原版样式）─────
        val picCard = card()
        picCard.setPadding(dp(10), dp(10), dp(10), dp(10))
        val head = TextView(this)
        head.typeface = Typeface.SERIF
        head.gravity = Gravity.CENTER
        head.textSize = 14f
        head.setPadding(0, dp(4), 0, dp(8))
        val yxk = xunKong(yearGzIdx); val dxk = xunKong(dayGzIdx)
        val full = "${yearGZ}年(${yxk}) ${monthGZ}月 ${dayGZ}日(${dxk}) ${hourGZ}时"
        val ss = android.text.SpannableString(full)
        val RED = Color.parseColor("#C0483B")
        var si = full.indexOf("(${yxk})")
        if (si >= 0) ss.setSpan(android.text.style.ForegroundColorSpan(RED), si, si + yxk.length + 2, android.text.SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE)
        si = full.indexOf("(${dxk})")
        if (si >= 0) ss.setSpan(android.text.style.ForegroundColorSpan(RED), si, si + dxk.length + 2, android.text.SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE)
        head.setText(ss)
        head.maxLines = 2
        picCard.addView(head, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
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
