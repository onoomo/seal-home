package com.wink.sealhome

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.wink.sealhome.engine.Jinkoujue
import com.wink.sealhome.util.LunarCalendar
import java.time.LocalDateTime

class JinkoujueResultActivity : AppCompatActivity() {

    private lateinit var resultContainer: LinearLayout
    private var lastResult: Jinkoujue.Result? = null
    private var selected = 0

    private var year = 0; private var month = 0; private var day = 0
    private var hour = 0; private var minute = 0
    private var question = ""

    // ── 原版配色（易学工具 jk-* 提取） ──
    private val PAGE_BG = Color.parseColor("#F6F5F2")
    private val INK = Color.parseColor("#262932")
    private val INK2 = Color.parseColor("#3E3C37")
    private val LABEL = Color.parseColor("#8C877D")
    private val LABEL2 = Color.parseColor("#6E695F")
    private val GRAYV = Color.parseColor("#9A948A")
    private val LINE = Color.parseColor("#F0EEE8")
    private val LINE2 = Color.parseColor("#F1EFE9")
    private val GRID_BG = Color.parseColor("#E8E4DA")
    private val GRID_LINE = Color.parseColor("#E5E1D8")
    private val CARD_LINE = Color.parseColor("#EAE8E1")
    private val CENTER_BG = Color.parseColor("#FAF8F3")
    private val SEL_BG = Color.parseColor("#FBF6EE")
    private val XK_RED = Color.parseColor("#B84A3E")
    private val WX_RED = Color.parseColor("#C0483B")
    private val TAG_GRAY = Color.parseColor("#A39E93")
    private val COPY_GRAY = Color.parseColor("#B4AEA2")

    private val dpScale by lazy { resources.displayMetrics.density }
    private fun dp(v: Int) = (v * dpScale + 0.5f).toInt()

    private fun tv(text: String, color: Int, size: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = text; t.setTextColor(color); t.textSize = size.toFloat()
        t.typeface = if (bold) Typeface.create(Typeface.SERIF, Typeface.BOLD) else Typeface.SERIF
        return t
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.background = GradientDrawable().apply {
            setColor(Color.WHITE)
            setStroke(dp(1), CARD_LINE)
            cornerRadius = dp(11).toFloat()
        }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(11)
        c.layoutParams = lp
        c.setPadding(0, 0, 0, 0)
        return c
    }

    private fun hLine(color: Int, h: Int = 1, mTop: Int = 0, mBottom: Int = 0): View {
        val v = View(this)
        v.setBackgroundColor(color)
        v.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(h)).apply {
            topMargin = dp(mTop); bottomMargin = dp(mBottom)
        }
        return v
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_jinkoujue_result)
        findViewById<ScrollView>(R.id.rootScroll).setBackgroundColor(PAGE_BG)

        resultContainer = findViewById(R.id.resultContainer)
        year = intent.getIntExtra("year", 0); month = intent.getIntExtra("month", 0)
        day = intent.getIntExtra("day", 0); hour = intent.getIntExtra("hour", 0)
        minute = intent.getIntExtra("minute", 0)
        val yjn = intent.getIntExtra("yueJiangNum", -1)
        val dfn = intent.getIntExtra("diFenNum", -1)
        question = intent.getStringExtra("question") ?: ""

        if (yjn <= 0 || dfn <= 0 || year == 0) {
            Toast.makeText(this, "参数不完整，请回表单页重新推演", Toast.LENGTH_SHORT).show()
            finish(); return
        }
        try {
            lastResult = Jinkoujue.paipan(LocalDateTime.of(year, month, day, hour, minute), yjn, dfn, null)
            selected = lastResult!!.selectedIndex
            showResult()
        } catch (e: Exception) {
            Toast.makeText(this, "排盘失败：${e.message}", Toast.LENGTH_SHORT).show()
            finish(); return
        }
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
    }

    private fun wxColor(wx: String): Int = when (wx) {
        "木" -> Color.parseColor("#3A7A52")
        "火" -> WX_RED
        "土" -> Color.parseColor("#8A5A32")
        "金" -> Color.parseColor("#B38024")
        "水" -> Color.parseColor("#2669A8")
        else -> INK
    }

    private fun polarity(c: Char): String = if ("甲丙戊庚壬".indexOf(c) >= 0) "+" else "-"

    // ───────── 信息卡（原版 jk-info-card） ─────────
    private fun infoRow(label: String, build: LinearLayout.() -> Unit): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, 0, 0, dp(7))
        val lb = tv(label, LABEL, 13)
        lb.layoutParams = LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(lb)
        row.build()
        return row
    }

    private fun buildInfoCard(r: Jinkoujue.Result): LinearLayout {
        val c = card()
        c.setPadding(dp(14), dp(13), dp(14), dp(13))

        // 公历行
        c.addView(infoRow("公历") {
            addView(tv(String.format("%d-%02d-%02d %02d:%02d", year, month, day, hour, minute), INK, 15))
        })
        // 农历行（时辰红）
        c.addView(infoRow("农历") {
            val lun = LunarCalendar.fromDateTime(LocalDateTime.of(year, month, day, hour, minute))
            val leap = if (lun.isLeap) "闰" else ""
            val cnNum = arrayOf("〇","一","二","三","四","五","六","七","八","九")
            val ycn = lun.year.toString().map { ch -> cnNum[ch.toString().toInt()] }.joinToString("")
            val mcn = arrayOf("正","二","三","四","五","六","七","八","九","十","冬","腊")
            val dcn = when (lun.day) { 10->"初十";20->"二十";30->"三十" else ->
                arrayOf("","初","十","廿","三")[(if (lun.day > 20) (if (lun.day == 30) 2 else lun.day / 10) else lun.day / 10)] +
                (if (lun.day % 10 == 0) "" else cnNum[lun.day % 10]) }
            addView(tv("${leap}${ycn}年${mcn[(lun.month - 1 + 12) % 12]}月${dcn}", INK, 14))
            val t = tv(lun.hourZhi + "时", WX_RED, 14)
            t.setPadding(dp(8), 0, 0, 0)
            addView(t)
        })
        c.addView(hLine(LINE, 1, 10, 11))

        // 四值行：4对干支 space-between + 空亡
        val szRow = LinearLayout(this)
        szRow.orientation = LinearLayout.HORIZONTAL
        szRow.gravity = Gravity.CENTER_VERTICAL
        val szLb = tv("四值", LABEL, 13)
        szLb.layoutParams = LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT)
        szRow.addView(szLb)
        val groups = LinearLayout(this)
        groups.orientation = LinearLayout.HORIZONTAL
        groups.gravity = Gravity.CENTER_VERTICAL
        groups.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(9) }
        r.siZhu.forEachIndexed { i, gz ->
            val pair = LinearLayout(this)
            pair.orientation = LinearLayout.HORIZONTAL
            pair.gravity = Gravity.CENTER_VERTICAL
            val g = tv(gz[0].toString(), wxColor(Jinkoujue.WXG[gz[0].toString()] ?: ""), 17)
            g.setPadding(if (i == 0) 0 else dp(6), 0, 0, 0)
            pair.addView(g)
            val z = tv(gz[1].toString(), wxColor(Jinkoujue.WXZ[gz[1].toString()] ?: ""), 17)
            z.setPadding(dp(2), 0, 0, 0)
            pair.addView(z)
            groups.addView(pair, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, if (i == 0) 0.72f else 1f))
        }
        szRow.addView(groups)
        szRow.addView(tv(r.xunkong, XK_RED, 12))
        c.addView(szRow)

        // 月将行
        val yj = LinearLayout(this)
        yj.orientation = LinearLayout.HORIZONTAL
        yj.gravity = Gravity.CENTER_VERTICAL
        yj.setPadding(0, dp(10), 0, 0)
        yj.addView(hLineTop())
        val item = LinearLayout(this)
        item.orientation = LinearLayout.HORIZONTAL
        item.gravity = Gravity.CENTER_VERTICAL
        item.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        item.setPadding(0, dp(10), 0, 0)
        val yjLb = tv("月将", LABEL, 13)
        yjLb.layoutParams = LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT)
        item.addView(yjLb)
        val yjVal = LinearLayout(this); yjVal.orientation = LinearLayout.HORIZONTAL; yjVal.gravity = Gravity.CENTER_VERTICAL
        item.addView(yjVal, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(4) })
        r.yueJiang.forEachIndexed { idx, ch ->
            val t = tv(ch.toString(), wxColor(Jinkoujue.WXZ[ch.toString()] ?: ""), 15)
            if (idx == 0) t.setPadding(0, 0, 0, 0)
            yjVal.addView(t)
        }
        yj.addView(item)
        c.addView(yj)
        return c
    }

    private fun hLineTop(): View {
        val v = View(this)
        v.setBackgroundColor(LINE)
        v.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        return v
    }

    // ───────── 四位大卡（jk-course-card） ─────────
    private fun courseRow(label: String, gan: String?, zhi: String?, name: String, yong: Boolean,
                           wxGan: String, wxZhi: String, ws: String): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(12), 0, dp(12))
        val lb = tv(label, LABEL2, 13)
        lb.layoutParams = LinearLayout.LayoutParams(dp(52), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(lb)

        val ganSlot = LinearLayout(this); ganSlot.gravity = Gravity.CENTER
        if (gan != null) ganSlot.addView(tv(gan, wxColor(wxGan), 19))
        ganSlot.layoutParams = LinearLayout.LayoutParams(dp(29), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(ganSlot)

        val zhiSlot = LinearLayout(this); zhiSlot.gravity = Gravity.CENTER
        if (zhi != null) zhiSlot.addView(tv(zhi, wxColor(wxZhi), 21))
        zhiSlot.layoutParams = LinearLayout.LayoutParams(dp(29), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(zhiSlot)

        if (name.isNotEmpty()) {
            val n = tv(name, INK, 15)
            n.setPadding(dp(6), 0, 0, 0)
            row.addView(n)
        }
        if (yong) {
            val pill = tv("用", Color.WHITE, 10)
            pill.background = GradientDrawable().apply {
                setColor(WX_RED); cornerRadius = dp(4).toFloat()
            }
            pill.setPadding(dp(5), dp(2), dp(5), dp(2))
            pill.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = dp(2)
            }
            row.addView(pill)
        }
        row.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
        val status = LinearLayout(this); status.orientation = LinearLayout.HORIZONTAL
        status.gravity = Gravity.CENTER_VERTICAL
        val yy = tv(polarity(if (gan != null) gan[0] else zhi!![0]), GRAYV, 12)
        yy.layoutParams = LinearLayout.LayoutParams(dp(14), LinearLayout.LayoutParams.WRAP_CONTENT)
        status.addView(yy)
        val wx = tv(if (gan != null) wxGan else wxZhi, wxColor(if (gan != null) wxGan else wxZhi), 13)
        wx.setPadding(dp(4), 0, 0, 0)
        status.addView(wx)
        val wsv = tv(ws, INK2, 14)
        wsv.setPadding(dp(6), 0, 0, 0)
        status.addView(wsv)
        row.addView(status)
        return row
    }

    private fun buildCourseCard(r: Jinkoujue.Result): LinearLayout {
        val sel = r.palaces[selected]
        val c = card()
        c.setPadding(dp(14), dp(4), dp(14), dp(4))
        c.addView(courseRow("人元", sel.renYuan, null, "", false,
            Jinkoujue.WXG[sel.renYuan] ?: "", "", sel.renWs))
        c.addView(hLine(LINE))
        c.addView(courseRow("贵神", sel.guiGan, sel.guiZhi, sel.guiName, sel.isYongGui,
            Jinkoujue.WXG[sel.guiGan] ?: "", Jinkoujue.WXZ[sel.guiZhi] ?: "", sel.guiWs))
        c.addView(hLine(LINE))
        c.addView(courseRow("将神", sel.jiangGan, sel.jiangZhi, sel.jiangName, sel.isYongJiang,
            Jinkoujue.WXG[sel.jiangGan] ?: "", Jinkoujue.WXZ[sel.jiangZhi] ?: "", sel.jiangWs))
        c.addView(hLine(LINE))
        c.addView(courseRow("地分", null, sel.zhi, "", false,
            "", Jinkoujue.WXZ[sel.zhi] ?: "", sel.diFenWs))
        return c
    }

    // ───────── 十二宫方盘（jk-ring-card） ─────────
    private fun pLine(gan: String?, zhi: String?, name: String, ws: String,
                     wxGan: String, wxZhi: String): LinearLayout {
        val line = LinearLayout(this)
        line.orientation = LinearLayout.HORIZONTAL
        line.gravity = Gravity.CENTER_VERTICAL
        line.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(15))
        if (gan != null) {
            val g = tv(gan, wxColor(wxGan), 11)
            g.layoutParams = LinearLayout.LayoutParams(dp(12), LinearLayout.LayoutParams.WRAP_CONTENT)
            line.addView(g)
        }
        if (zhi != null) {
            val z = tv(zhi, wxColor(wxZhi), 12)
            z.layoutParams = LinearLayout.LayoutParams(dp(13), LinearLayout.LayoutParams.WRAP_CONTENT)
            line.addView(z)
        }
        val n = tv(name, INK2, 10)
        n.setPadding(dp(2), 0, 0, 0)
        line.addView(n, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val w = tv(ws, LABEL2, 10)
        w.gravity = Gravity.RIGHT
        line.addView(w, LinearLayout.LayoutParams(dp(15), LinearLayout.LayoutParams.WRAP_CONTENT))
        return line
    }

    private fun buildGongCell(r: Jinkoujue.Result, idx: Int, onPick: (Int) -> Unit): LinearLayout {
        val p = r.palaces[idx]
        val isSel = idx == selected
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        val bg = GradientDrawable()
        bg.setColor(if (isSel) SEL_BG else Color.WHITE)
        if (isSel) bg.setStroke(dp(1), XK_RED)
        cell.background = bg

        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER
        head.setPadding(0, dp(5), 0, dp(4))
        val dz = tv(p.zhi, wxColor(Jinkoujue.WXZ[p.zhi] ?: ""), 14)
        head.addView(dz)
        val hv = View(this)
        hv.setBackgroundColor(if (isSel) Color.parseColor("#EDE5D8") else LINE2)
        hv.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        head.addView(hv)
        cell.addView(head)

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(5), dp(5), dp(5), dp(6))
        body.addView(pLine(p.renYuan, null, "", p.renWs, Jinkoujue.WXG[p.renYuan] ?: "", ""))
        body.addView(pLine(p.guiGan, p.guiZhi, p.guiName, p.guiWs,
            Jinkoujue.WXG[p.guiGan] ?: "", Jinkoujue.WXZ[p.guiZhi] ?: ""))
        body.addView(pLine(p.jiangGan, p.jiangZhi, p.jiangName, p.jiangWs,
            Jinkoujue.WXG[p.jiangGan] ?: "", Jinkoujue.WXZ[p.jiangZhi] ?: ""))
        body.addView(pLine(null, p.zhi, "", p.diFenWs, "", Jinkoujue.WXZ[p.zhi] ?: ""))
        cell.addView(body)
        cell.setOnClickListener { onPick(idx) }
        return cell
    }

    private fun centerPillar(tag: String, gan: String, zhi: String): LinearLayout {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        val t = tv(tag, TAG_GRAY, 10)
        t.gravity = Gravity.CENTER
        t.setPadding(0, 0, 0, dp(4))
        col.addView(t, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        val gz = LinearLayout(this); gz.orientation = LinearLayout.HORIZONTAL; gz.gravity = Gravity.CENTER_VERTICAL
        gz.addView(tv(gan, wxColor(Jinkoujue.WXG[gan] ?: ""), 18))
        val z = tv(zhi, wxColor(Jinkoujue.WXZ[zhi] ?: ""), 18)
        z.setPadding(dp(2), 0, 0, 0)
        gz.addView(z)
        col.addView(gz)
        return col
    }

    private fun buildCenter(r: Jinkoujue.Result): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setBackgroundColor(CENTER_BG)
        c.setPadding(dp(8), dp(10), dp(8), dp(10))
        c.gravity = Gravity.CENTER
        val cols = LinearLayout(this)
        cols.orientation = LinearLayout.HORIZONTAL
        cols.gravity = Gravity.CENTER
        val left = LinearLayout(this); left.orientation = LinearLayout.VERTICAL
        left.addView(centerPillar("年柱", r.siZhu[0][0].toString(), r.siZhu[0][1].toString()))
        val sp1 = View(this)
        left.addView(sp1, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)))
        left.addView(centerPillar("日柱", r.siZhu[2][0].toString(), r.siZhu[2][1].toString()))
        cols.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val right = LinearLayout(this); right.orientation = LinearLayout.VERTICAL
        right.addView(centerPillar("月柱", r.siZhu[1][0].toString(), r.siZhu[1][1].toString()))
        val sp2 = View(this)
        right.addView(sp2, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(14)))
        right.addView(centerPillar("时柱", r.siZhu[3][0].toString(), r.siZhu[3][1].toString()))
        cols.addView(right, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        c.addView(cols, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return c
    }

    private fun buildBoard(r: Jinkoujue.Result): LinearLayout {
        val card = card()
        card.setPadding(dp(8), dp(8), dp(8), dp(8))
        val grid = LinearLayout(this)
        grid.orientation = LinearLayout.VERTICAL
        grid.background = GradientDrawable().apply {
            setColor(GRID_BG); setStroke(dp(1), GRID_LINE)
            cornerRadius = dp(7).toFloat()
        }
        fun pick() = { i: Int ->
            selected = i
            showResult()
        }

        fun cellParams(w: Int, h: Int): LinearLayout.LayoutParams =
            LinearLayout.LayoutParams(0, h, w.toFloat()).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) }

        val row0 = LinearLayout(this)
        for (z in listOf("巳", "午", "未", "申")) {
            row0.addView(buildGongCell(r, Jinkoujue.ZHI.indexOf(z), pick()), cellParams(1, dp(98)))
        }
        grid.addView(row0, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val mid = LinearLayout(this)
        val leftCol = LinearLayout(this); leftCol.orientation = LinearLayout.VERTICAL
        for (z in listOf("辰", "卯")) {
            leftCol.addView(buildGongCell(r, Jinkoujue.ZHI.indexOf(z), pick()),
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
            rightCol.addView(buildGongCell(r, Jinkoujue.ZHI.indexOf(z), pick()),
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(dp(1), dp(1), dp(1), dp(1)) })
        }
        mid.addView(rightCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        grid.addView(mid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(196)))

        val row3 = LinearLayout(this)
        for (z in listOf("寅", "丑", "子", "亥")) {
            row3.addView(buildGongCell(r, Jinkoujue.ZHI.indexOf(z), pick()), cellParams(1, dp(98)))
        }
        grid.addView(row3, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(grid)
        return card
    }

    private fun showResult() {
        val r = lastResult ?: return
        resultContainer.removeAllViews()
        resultContainer.addView(buildInfoCard(r))
        resultContainer.addView(buildCourseCard(r))
        resultContainer.addView(buildBoard(r))
        val cp = tv("Copyright © 圆章首页", COPY_GRAY, 10)
        cp.gravity = Gravity.CENTER
        cp.setPadding(0, dp(5), 0, 0)
        resultContainer.addView(cp)
    }
}
