package com.wink.sealhome

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.time.LocalDate

/** 紫微斗数结果页 —— 4x4 方盘（外圈12宫+中央信息），样式对齐金口诀结果页 */
class ZiweiResultActivity : AppCompatActivity() {

    private var r: Ziwei.Result? = null

    private val INK = Color.parseColor("#262932")
    private val GRAY = Color.parseColor("#6E695F")
    private val LABEL = Color.parseColor("#A39E93")
    private val GRID_BG = Color.parseColor("#E8E4DA")
    private val GRID_LINE = Color.parseColor("#E5E1D8")
    private val CENTER_BG = Color.parseColor("#FBF9F4")
    private val SEL_BG = Color.parseColor("#FDF3E7")
    private val SEL_LINE = Color.parseColor("#B84A3E")
    private val LINE = Color.parseColor("#F0EEE8")
    private val HUA_RED = Color.parseColor("#B84A3E")

    private val WX_COLOR = mapOf(
        "木" to Color.parseColor("#3A7A52"), "火" to Color.parseColor("#C0483B"),
        "土" to Color.parseColor("#8A5A32"), "金" to Color.parseColor("#B38024"),
        "水" to Color.parseColor("#2669A8")
    )
    private val ZIWUX = arrayOf("木", "木", "火", "火", "土", "土", "金", "金", "水", "水")
    private val ZIWUZ = arrayOf("水", "土", "木", "木", "土", "火", "火", "土", "金", "金", "土", "水")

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ziwei_result)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val female = intent.getBooleanExtra("female", false)
        val calType = intent.getIntExtra("calType", 0)
        r = if (calType == 1 && intent.hasExtra("lunarYear")) {
            Ziwei.paipanLunar(
                intent.getIntExtra("lunarYear", 0), intent.getIntExtra("lunarMonth", 1),
                intent.getIntExtra("lunarDay", 1), intent.getBooleanExtra("lunarLeap", false),
                intent.getIntExtra("hour", 12), female
            )
        } else {
            Ziwei.paipan(
                LocalDate.of(intent.getIntExtra("year", 2000), intent.getIntExtra("month", 1), intent.getIntExtra("day", 1)),
                intent.getIntExtra("hour", 12), female
            )
        }
        show()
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

    private fun hLine(color: Int, h: Int, l: Int, t: Int, b: Int = 0): View {
        val v = View(this)
        v.setBackgroundColor(color)
        v.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(h)).apply {
            setMargins(dp(l), dp(t), dp(l), dp(b))
        }
        return v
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

    private fun show() {
        val r = this.r ?: return
        val container = findViewById<LinearLayout>(R.id.resultContainer)
        container.removeAllViews()

        // ───── 信息卡 ─────
        val c = card()
        c.addView(infoRow("公历") {
            addView(tv(String.format("%d-%02d-%02d %02d时", intent.getIntExtra("year", 0),
                intent.getIntExtra("month", 0), intent.getIntExtra("day", 0), intent.getIntExtra("hour", 0)), INK, 14))
        })
        c.addView(infoRow("农历") {
            val leap = if (r.leap) "闰" else ""
            addView(tv("${leap}${r.lunarMonth}月${r.lunarDay}日 ${r.hourZhi}时", INK, 14))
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
        listOf(r.yearGZ, r.monthGZ, r.dayGZ, r.hourGZ).forEachIndexed { i, gz ->
            if (i > 0) groups.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            val pair = LinearLayout(this)
            pair.orientation = LinearLayout.HORIZONTAL
            pair.gravity = Gravity.CENTER_VERTICAL
            val wxg = ZIWUX[Ziwei.GAN.indexOf(gz[0].toString())]
            val wxz = ZIWUZ[Ziwei.ZHI.indexOf(gz[1].toString())]
            pair.addView(tv(gz[0].toString(), WX_COLOR[wxg] ?: INK, 15))
            pair.addView(tv(gz[1].toString(), WX_COLOR[wxz] ?: INK, 15))
            groups.addView(pair)
        }
        szRow.addView(groups)
        c.addView(szRow)
        c.addView(hLine(LINE, 1, 10, 10, 0))
        c.addView(infoRow("命主") { addView(tv(r.mingZhu, INK, 14)) })
        c.addView(hLine(LINE, 1, 10, 10, 0))
        c.addView(infoRow("身主") { addView(tv(r.shenZhu, INK, 14)) })
        container.addView(c)

        // ───── 12宫方盘 ─────
        container.addView(buildBoard(r))

        // ───── 生年四化 ─────
        val huaCard = card()
        huaCard.setPadding(dp(14), dp(10), dp(14), dp(10))
        val huaText = r.palaces.flatMap { it.stars }.filter { it.hua.isNotEmpty() }
            .joinToString("　") { "${it.name}化${it.hua}" }
        huaCard.addView(tv("生年四化", LABEL, 13))
        huaCard.addView(tv(huaText, HUA_RED, 14).apply { setPadding(0, dp(6), 0, 0) })
        container.addView(huaCard)
    }

    private fun buildBoard(r: Ziwei.Result): LinearLayout {
        val card = card()
        card.setPadding(dp(8), dp(8), dp(8), dp(8))
        val grid = LinearLayout(this)
        grid.orientation = LinearLayout.VERTICAL
        grid.background = GradientDrawable().apply {
            setColor(GRID_BG); setStroke(dp(1), GRID_LINE)
            cornerRadius = dp(7).toFloat()
        }

        fun cellParams(h: Int): LinearLayout.LayoutParams =
            LinearLayout.LayoutParams(0, h, 1f).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) }

        val row0 = LinearLayout(this)
        for (z in listOf("巳", "午", "未", "申")) {
            row0.addView(buildCell(r, Ziwei.ZHI.indexOf(z)), cellParams(dp(150)))
        }
        grid.addView(row0, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val mid = LinearLayout(this)
        val leftCol = LinearLayout(this); leftCol.orientation = LinearLayout.VERTICAL
        for (z in listOf("辰", "卯")) {
            leftCol.addView(buildCell(r, Ziwei.ZHI.indexOf(z)),
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) })
        }
        mid.addView(leftCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        val centerWrap = LinearLayout(this)
        centerWrap.orientation = LinearLayout.VERTICAL
        centerWrap.setBackgroundColor(CENTER_BG)
        centerWrap.addView(buildCenter(r), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT))
        centerWrap.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 2f).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) }
        mid.addView(centerWrap)
        val rightCol = LinearLayout(this); rightCol.orientation = LinearLayout.VERTICAL
        for (z in listOf("酉", "戌")) {
            rightCol.addView(buildCell(r, Ziwei.ZHI.indexOf(z)),
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) })
        }
        mid.addView(rightCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        grid.addView(mid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(300)))

        val row3 = LinearLayout(this)
        for (z in listOf("寅", "丑", "子", "亥")) {
            row3.addView(buildCell(r, Ziwei.ZHI.indexOf(z)), cellParams(dp(150)))
        }
        grid.addView(row3, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(grid)
        return card
    }

    private fun buildCell(r: Ziwei.Result, idx: Int): LinearLayout {
        val p = r.palaces[idx]
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        val bg = GradientDrawable()
        bg.setColor(if (idx == r.mingGong) SEL_BG else Color.WHITE)
        if (idx == r.mingGong) bg.setStroke(dp(1), SEL_LINE)
        cell.background = bg

        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER
        head.setPadding(0, dp(5), 0, dp(3))
        val isMing = idx == r.mingGong
        head.addView(tv(p.gongName, if (isMing) SEL_LINE else GRAY, 12, bold = isMing))
        head.addView(tv(p.zhi, INK, 13, bold = true).apply { setPadding(dp(5), 0, 0, 0) })
        if (p.isBody) head.addView(tv("身", SEL_LINE, 11, bold = true).apply { setPadding(dp(4), 0, 0, 0) })
        cell.addView(head)
        val hv = View(this)
        hv.setBackgroundColor(if (isMing) Color.parseColor("#EDE5D8") else LINE)
        hv.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        cell.addView(hv)

        val gzLine = LinearLayout(this)
        gzLine.gravity = Gravity.CENTER
        gzLine.setPadding(0, dp(2), 0, dp(2))
        gzLine.addView(tv(p.ganzhi, LABEL, 10))
        cell.addView(gzLine)

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(4), dp(2), dp(4), dp(5))
        for (s in p.stars) {
            val line = LinearLayout(this)
            line.gravity = Gravity.CENTER
            val color = when (s.kind) {
                "主" -> INK
                "吉" -> Color.parseColor("#3A7A52")
                else -> Color.parseColor("#C0483B")
            }
            line.addView(tv(s.name, color, 13, bold = s.kind == "主"))
            if (s.hua.isNotEmpty()) line.addView(tv(s.hua, HUA_RED, 11, bold = true).apply { setPadding(dp(3), 0, 0, 0) })
            body.addView(line, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        cell.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return cell
    }

    private fun buildCenter(r: Ziwei.Result): View {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.gravity = Gravity.CENTER
        c.setPadding(dp(8), dp(10), dp(8), dp(10))
        c.addView(tv(r.juName, INK, 17, bold = true))
        c.addView(tv("命宫 ${Ziwei.ZHI[r.mingGong]}宫 · 身宫 ${Ziwei.ZHI[r.shenGong]}宫", GRAY, 12).apply { setPadding(0, dp(6), 0, 0) })
        c.addView(tv("农历 ${if (r.leap) "闰" else ""}${r.lunarMonth}月${r.lunarDay}日 ${r.hourZhi}时", LABEL, 11).apply { setPadding(0, dp(6), 0, 0) })
        return c
    }
}
