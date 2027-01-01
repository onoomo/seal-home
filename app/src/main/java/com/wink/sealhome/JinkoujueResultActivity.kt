package com.wink.sealhome

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.wink.sealhome.engine.Jinkoujue
import com.wink.sealhome.util.LunarCalendar
import java.time.LocalDateTime

/** 金口诀结果页 —— 1:1 易学工具图2：信息卡 / 四位大卡 / 十二宫方盘 */
class JinkoujueResultActivity : AppCompatActivity() {

    private lateinit var resultContainer: LinearLayout
    private var selected = -1
    private var lastResult: Jinkoujue.Result? = null
    private var question = ""
    private var year = 0; private var month = 0; private var day = 0
    private var hour = 0; private var minute = 0

    private val INK = Color.parseColor("#1C1C1E")
    private val GRAY = Color.parseColor("#9C9CA3")
    private val RED = Color.parseColor("#C2483B")
    private val BLUE = Color.parseColor("#0074E4")

    private val MONTH_CN = arrayOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")
    private val CN_NUM = arrayOf("零", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十")
    private fun dayCn(d: Int) = when {
        d == 10 -> "初十"; d == 20 -> "二十"; d == 30 -> "三十"
        d < 10 -> "初" + CN_NUM[d]
        d < 20 -> "十" + CN_NUM[d - 10]
        else -> "廿" + CN_NUM[d - 20]
    }

    private fun wxColor(wx: String) = when (wx) {
        "金" -> Color.parseColor("#B8860B"); "水" -> Color.parseColor("#0074E4")
        "木" -> Color.parseColor("#2E8B57"); "火" -> Color.parseColor("#C2483B")
        "土" -> Color.parseColor("#A0522D"); else -> INK
    }

    private fun polarity(c: Char): String {
        val yangGan = "甲丙戊庚壬"
        val yangZhi = "子寅辰午申戌"
        return if (c in yangGan || c in yangZhi) "+" else "-"
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tv(text: String, color: Int, size: Int, bold: Boolean = false, serif: Boolean = true): TextView {
        val t = TextView(this)
        t.text = text
        t.setTextColor(color)
        t.textSize = size.toFloat()
        if (bold) t.setTypeface(null, Typeface.BOLD)
        if (serif) t.typeface = Typeface.SERIF
        return t
    }

    private fun card(): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.VERTICAL
        l.setBackgroundResource(R.drawable.bg_cell)
        return l
    }

    private fun hLine(): View {
        val v = View(this)
        v.setBackgroundColor(Color.parseColor("#EFEFEC"))
        return v
    }

    private fun addGap(h: Int) {
        val v = View(this)
        resultContainer.addView(v, LinearLayout.LayoutParams(1, dp(h)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_jinkoujue_result)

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

    // ───────────────── 结果区（易学工具图2 风格） ─────────────────

    private fun infoRow(label: String, build: LinearLayout.() -> Unit): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(18), dp(14), dp(18), dp(14))
        val lb = tv(label, GRAY, 16)
        lb.layoutParams = LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(lb)
        row.build()
        return row
    }

    private fun bigRow(label: String, gan: String?, zhi: String?, name: String?, yong: Boolean,
                       wxZhi: String, ws: String): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(18), dp(14), dp(18), dp(14))
        val lb = tv(label, GRAY, 16)
        lb.layoutParams = LinearLayout.LayoutParams(dp(72), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(lb)
        row.addView(View(this), LinearLayout.LayoutParams(0, 0, 0.55f))
        val ganSlot = LinearLayout(this)
        ganSlot.gravity = Gravity.CENTER
        if (gan != null) ganSlot.addView(tv(gan, wxColor(Jinkoujue.WXG[gan] ?: ""), 30))
        ganSlot.layoutParams = LinearLayout.LayoutParams(dp(52), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(ganSlot)
        val zhiSlot = LinearLayout(this)
        zhiSlot.gravity = Gravity.CENTER
        if (zhi != null) zhiSlot.addView(tv(zhi, wxColor(wxZhi), 30))
        zhiSlot.layoutParams = LinearLayout.LayoutParams(dp(52), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(zhiSlot)
        if (!name.isNullOrBlank()) {
            val n = tv(name, INK, 16)
            n.setPadding(dp(6), 0, 0, 0)
            row.addView(n)
        }
        if (yong) {
            val pill = tv(" 用 ", Color.WHITE, 12, bold = true)
            pill.setBackgroundResource(R.drawable.bg_yong_pill)
            pill.setPadding(dp(6), dp(1), dp(6), dp(1))
            row.addView(pill, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(10), 0, 0, 0) })
        }
        row.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
        val st = if (gan != null) polarity(gan[0]) else polarity(zhi!![0])
        val right = LinearLayout(this)
        right.orientation = LinearLayout.HORIZONTAL
        right.gravity = Gravity.CENTER_VERTICAL
        right.addView(tv(st, GRAY, 15))
        right.addView(tv(" " + wxZhi, wxColor(wxZhi), 16))
        right.addView(tv(" $ws", INK, 16))
        row.addView(right)
        return row
    }

    private fun buildBigCard(r: Jinkoujue.Result): LinearLayout {
        val sel = r.palaces[selected]
        val big = card()
        big.addView(bigRow("人元", sel.renYuan, null, null, false,
            Jinkoujue.WXG[sel.renYuan] ?: "", sel.renWs))
        big.addView(hLine())
        big.addView(bigRow("贵神", sel.guiGan, sel.guiZhi, sel.guiName, sel.isYongGui,
            Jinkoujue.WXZ[sel.guiZhi] ?: "", sel.guiWs))
        big.addView(hLine())
        big.addView(bigRow("将神", sel.jiangGan, sel.jiangZhi, sel.jiangName, sel.isYongJiang,
            Jinkoujue.WXZ[sel.jiangZhi] ?: "", sel.jiangWs))
        big.addView(hLine())
        big.addView(bigRow("地分", null, sel.zhi, null, false,
            Jinkoujue.WXZ[sel.zhi] ?: "", sel.diFenWs))
        return big
    }

    private fun gongLine(h: Int, build: LinearLayout.() -> Unit): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.HORIZONTAL
        l.gravity = Gravity.CENTER_VERTICAL
        l.build()
        l.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(h))
        return l
    }

    private fun buildGongCell(r: Jinkoujue.Result, idx: Int, onPick: (Int) -> Unit): LinearLayout {
        val p = r.palaces[idx]
        val isSel = idx == selected
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        cell.setBackgroundResource(if (isSel) R.drawable.bg_gong_sel else R.drawable.bg_gong)
        cell.setPadding(dp(5), dp(3), dp(5), dp(3))

        val LINE = dp(21)
        fun zhiText(z: String) = tv(z, wxColor(Jinkoujue.WXZ[z] ?: ""), 17)

        val hz = zhiText(p.zhi)
        hz.gravity = Gravity.CENTER
        cell.addView(hz, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LINE))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.HORIZONTAL

        val left = LinearLayout(this)
        left.orientation = LinearLayout.VERTICAL
        left.addView(gongLine(LINE) {
            addView(View(this@JinkoujueResultActivity), LinearLayout.LayoutParams(0, 0, 1f))
            addView(tv(p.renYuan, wxColor(Jinkoujue.WXG[p.renYuan] ?: ""), 13))
            addView(View(this@JinkoujueResultActivity), LinearLayout.LayoutParams(0, 0, 0.35f))
        })
        left.addView(gongLine(LINE) {
            addView(View(this@JinkoujueResultActivity), LinearLayout.LayoutParams(0, 0, 0.18f))
            addView(tv(p.guiGan, wxColor(Jinkoujue.WXG[p.guiGan] ?: ""), 12))
            addView(tv(p.guiZhi, wxColor(Jinkoujue.WXZ[p.guiZhi] ?: ""), 12))
            addView(tv(p.guiName, INK, 12))
            addView(View(this@JinkoujueResultActivity), LinearLayout.LayoutParams(0, 0, 1f))
        })
        left.addView(gongLine(LINE) {
            addView(View(this@JinkoujueResultActivity), LinearLayout.LayoutParams(0, 0, 0.18f))
            addView(tv(p.jiangGan, wxColor(Jinkoujue.WXG[p.jiangGan] ?: ""), 12))
            addView(tv(p.jiangZhi, wxColor(Jinkoujue.WXZ[p.jiangZhi] ?: ""), 12))
            addView(tv(p.jiangName, INK, 12))
            addView(View(this@JinkoujueResultActivity), LinearLayout.LayoutParams(0, 0, 1f))
        })
        val fz = zhiText(p.zhi)
        fz.gravity = Gravity.CENTER
        left.addView(fz, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LINE))
        body.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val right = LinearLayout(this)
        right.orientation = LinearLayout.VERTICAL
        right.gravity = Gravity.CENTER_HORIZONTAL
        for (st in listOf(p.renWs, p.guiWs, p.jiangWs, p.diFenWs)) {
            val t = tv(st, Color.parseColor("#5A5A60"), 12)
            t.gravity = Gravity.CENTER
            right.addView(t, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LINE))
        }
        body.addView(right, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT))

        cell.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        cell.setOnClickListener { onPick(idx) }
        return cell
    }

    private fun buildCenter(r: Jinkoujue.Result): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setBackgroundResource(R.drawable.bg_gong)
        c.setPadding(dp(8), dp(12), dp(8), dp(12))
        c.gravity = Gravity.CENTER

        val labels = listOf("年柱", "月柱", "日柱", "时柱")
        val gzCols = LinearLayout(this)
        gzCols.orientation = LinearLayout.HORIZONTAL
        gzCols.gravity = Gravity.CENTER
        for (half in 0..1) {
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER_HORIZONTAL
            for (k in half * 2 until half * 2 + 2) {
                val gz = r.siZhu[k]
                val lt = tv(labels[k], GRAY, 12)
                lt.gravity = Gravity.CENTER
                col.addView(lt, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                val t = tv(gz[0].toString(), wxColor(Jinkoujue.WXG[gz[0].toString()] ?: ""), 26)
                t.gravity = Gravity.CENTER
                col.addView(t, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                val t2 = tv(gz[1].toString(), wxColor(Jinkoujue.WXZ[gz[1].toString()] ?: ""), 26)
                t2.gravity = Gravity.CENTER
                col.addView(t2, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            }
            gzCols.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        c.addView(gzCols, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return c
    }

    private fun centerWrap(v: View): View {
        val w = LinearLayout(this)
        w.orientation = LinearLayout.VERTICAL
        w.setBackgroundResource(R.drawable.bg_gong)
        w.gravity = Gravity.CENTER
        w.addView(v, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return w
    }

    private fun buildBoard(r: Jinkoujue.Result): LinearLayout {
        val board = card()
        board.setPadding(dp(1), dp(1), dp(1), dp(1))
        board.setBackgroundColor(Color.parseColor("#E2E2E4"))

        fun pick() = { i: Int ->
            selected = i
            showResult()
        }

        val row0 = LinearLayout(this)
        for (z in listOf("巳", "午", "未", "申")) {
            row0.addView(buildGongCell(r, Jinkoujue.ZHI.indexOf(z), pick()),
                LinearLayout.LayoutParams(0, dp(104), 1f).apply { setMargins(1, 1, 1, 1) })
        }
        board.addView(row0, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val mid = LinearLayout(this)
        val leftCol = LinearLayout(this)
        leftCol.orientation = LinearLayout.VERTICAL
        for (z in listOf("辰", "卯")) {
            leftCol.addView(buildGongCell(r, Jinkoujue.ZHI.indexOf(z), pick()),
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(1, 1, 1, 1) })
        }
        mid.addView(leftCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        mid.addView(centerWrap(buildCenter(r)),
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 2f).apply { setMargins(1, 1, 1, 1) })
        val rightCol = LinearLayout(this)
        rightCol.orientation = LinearLayout.VERTICAL
        for (z in listOf("酉", "戌")) {
            rightCol.addView(buildGongCell(r, Jinkoujue.ZHI.indexOf(z), pick()),
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(1, 1, 1, 1) })
        }
        mid.addView(rightCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        board.addView(mid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(208)))

        val row3 = LinearLayout(this)
        for (z in listOf("寅", "丑", "子", "亥")) {
            row3.addView(buildGongCell(r, Jinkoujue.ZHI.indexOf(z), pick()),
                LinearLayout.LayoutParams(0, dp(104), 1f).apply { setMargins(1, 1, 1, 1) })
        }
        board.addView(row3, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return board
    }

    private fun showResult() {
        val r = lastResult ?: return
        resultContainer.removeAllViews()

        // ── 信息卡 ──
        val info = card()
        info.addView(infoRow("公历") {
            addView(tv(String.format("%04d-%02d-%02d %02d:%02d", year, month, day, hour, minute), INK, 19))
        })
        info.addView(hLine())
        info.addView(infoRow("农历") {
            val lun = LunarCalendar.fromDateTime(LocalDateTime.of(year, month, day, hour, minute))
            val leap = if (lun.isLeap) "闰" else ""
            val ycn = lun.year.toString().map { CN_NUM[it.toString().toInt()] }.joinToString("")
            addView(tv("${leap}${ycn}年${MONTH_CN[(lun.month - 1 + 12) % 12]}月${dayCn(lun.day)}", INK, 19))
            addView(tv(" " + lun.hourZhi + "时", RED, 19))
        })
        info.addView(hLine())
        info.addView(infoRow("四值") {
            r.siZhu.forEach { gz ->
                val g = tv(gz[0].toString(), wxColor(Jinkoujue.WXG[gz[0].toString()] ?: ""), 24)
                g.setPadding(dp(10), 0, 0, 0)
                addView(g)
                addView(tv(gz[1].toString(), wxColor(Jinkoujue.WXZ[gz[1].toString()] ?: ""), 24))
            }
            addView(tv("　[${r.xunkong}空]", RED, 13))
        })
        info.addView(hLine())
        info.addView(infoRow("月将") { addView(tv(r.yueJiang, BLUE, 24)) })
        resultContainer.addView(info)
        addGap(14)

        // ── 四位大卡 ──
        resultContainer.addView(buildBigCard(r))
        addGap(14)

        // ── 十二宫方盘 ──
        resultContainer.addView(buildBoard(r))
    }
}
