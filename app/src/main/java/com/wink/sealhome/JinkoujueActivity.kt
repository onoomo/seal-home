package com.wink.sealhome

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.wink.sealhome.engine.Jinkoujue
import com.wink.sealhome.util.LunarCalendar
import java.time.LocalDateTime

/** 金口诀页 —— 表单 1:1 易学工具图1，结果区 1:1 易学工具图2（信息卡/四位大卡/十二宫方盘） */
class JinkoujueActivity : AppCompatActivity() {

    private lateinit var resultContainer: LinearLayout
    private lateinit var segSex: LinearLayout
    private lateinit var segCal: LinearLayout
    private lateinit var tvSolarLine: TextView
    private lateinit var tvLunarShort: TextView
    private lateinit var tvTime: TextView
    private lateinit var etQuestion: EditText
    private lateinit var yueJiangGrid: GridLayout
    private lateinit var diFenGrid: GridLayout

    private var sex = 0               // 0男 1女（易学工具同款，不进算法）
    private var calType = 0           // 0阳历 1阴历（同上，UI 对齐）
    private var yueJiang = -1
    private var diFen = -1
    private var selected = -1
    private var lastResult: Jinkoujue.Result? = null
    private var lastQuestion = ""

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

    private fun addGap(h: Int, parent: LinearLayout = resultContainer) {
        val v = View(this)
        parent.addView(v, LinearLayout.LayoutParams(1, dp(h)))
    }

    private fun seg(container: LinearLayout, labels: List<String>, current: Int, onPick: (Int) -> Unit) {
        container.removeAllViews()
        labels.forEachIndexed { i, s ->
            val sel = i == current
            val c = tv(s, if (sel) Color.WHITE else Color.parseColor("#6B6B72"), 15, bold = sel)
            c.setBackgroundResource(if (sel) R.drawable.bg_seg_sel else Color.TRANSPARENT)
            c.gravity = Gravity.CENTER
            c.setPadding(0, dp(8), 0, dp(8))
            c.setOnClickListener { onPick(i) }
            container.addView(c, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun zhiGrid(grid: GridLayout, current: Int, onPick: (Int) -> Unit) {
        grid.removeAllViews()
        Jinkoujue.ZHI.forEachIndexed { i, z ->
            val sel = i == current
            val c = tv(z, if (sel) Color.WHITE else INK, 18)
            c.setBackgroundResource(if (sel) R.drawable.bg_cell_sel else R.drawable.bg_cell)
            c.gravity = Gravity.CENTER
            c.setOnClickListener { onPick(i) }
            val p = GridLayout.LayoutParams()
            p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            p.width = 0
            p.height = dp(56)
            p.setMargins(dp(3), dp(4), dp(3), dp(4))
            grid.addView(c, p)
        }
    }

    private fun refreshTimeLine() {
        val dt = LocalDateTime.of(year, month, day, hour, minute)
        val lun = LunarCalendar.fromDateTime(dt)
        val leap = if (lun.isLeap) "闰" else ""
        tvLunarShort.text = "${leap}${MONTH_CN[(lun.month - 1 + 12) % 12]}月${dayCn(lun.day)}"
        tvTime.text = String.format("%02d:%02d", hour, minute)
        tvSolarLine.text = "公历 ${String.format("%04d-%02d-%02d", year, month, day)} · ${lun.hourZhi}时"
    }

    private fun resetToNow() {
        val n = LocalDateTime.now()
        year = n.year; month = n.monthValue; day = n.dayOfMonth
        hour = n.hour; minute = n.minute
        refreshTimeLine()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_jinkoujue)

        resultContainer = findViewById(R.id.resultContainer)
        segSex = findViewById(R.id.segSex)
        segCal = findViewById(R.id.segCal)
        tvSolarLine = findViewById(R.id.tvSolarLine)
        tvLunarShort = findViewById(R.id.tvLunarShort)
        tvTime = findViewById(R.id.tvTime)
        etQuestion = findViewById(R.id.etQuestion)
        yueJiangGrid = findViewById(R.id.yueJiangGrid)
        diFenGrid = findViewById(R.id.diFenGrid)

        resetToNow()

        fun refreshAll() {
            seg(segSex, listOf("男", "女"), sex) { sex = it; refreshAll() }
            seg(segCal, listOf("阳历", "阴历"), calType) { calType = it; refreshAll() }
            zhiGrid(yueJiangGrid, yueJiang) { yueJiang = it; refreshAll() }
            zhiGrid(diFenGrid, diFen) { diFen = it; refreshAll() }
        }
        refreshAll()

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnNow).setOnClickListener { resetToNow(); refreshAll() }
        findViewById<View>(R.id.btnPickTime).setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                year = y; month = m + 1; day = d
                TimePickerDialog(this, { _, h, mi ->
                    hour = h; minute = mi; refreshTimeLine()
                }, hour, minute, true).show()
            }, year, month - 1, day).show()
        }
        findViewById<View>(R.id.btnCast).setOnClickListener { cast() }
    }

    private fun cast() {
        if (yueJiang < 0) { Toast.makeText(this, "还没点月将哦", Toast.LENGTH_SHORT).show(); return }
        if (diFen < 0) { Toast.makeText(this, "还没点地分哦", Toast.LENGTH_SHORT).show(); return }
        try {
            val dt = LocalDateTime.of(year, month, day, hour, minute)
            lastQuestion = etQuestion.text.toString()
            lastResult = Jinkoujue.paipan(dt, yueJiang + 1, diFen + 1, null)
            selected = lastResult!!.selectedIndex
            showResult()
        } catch (e: Exception) {
            Toast.makeText(this, "排盘失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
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
        row.setPadding(dp(18), dp(13), dp(18), dp(13))
        val lb = tv(label, GRAY, 15)
        lb.layoutParams = LinearLayout.LayoutParams(dp(52), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(lb)
        if (gan != null) {
            val g = tv(gan, wxColor(Jinkoujue.WXG[gan] ?: ""), 26)
            g.setPadding(dp(10), 0, 0, 0)
            row.addView(g)
        }
        if (zhi != null) row.addView(tv(zhi, wxColor(wxZhi), 26))
        if (!name.isNullOrBlank()) {
            val n = tv(" $name", INK, 15)
            n.setPadding(dp(6), 0, 0, 0)
            row.addView(n)
        }
        if (yong) {
            val pill = tv(" 用 ", Color.WHITE, 12, bold = true)
            pill.setBackgroundResource(R.drawable.bg_yong_pill)
            pill.setPadding(dp(6), dp(1), dp(6), dp(1))
            row.addView(pill, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(8), 0, 0, 0) })
        }
        row.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
        val st = if (gan != null) polarity(gan[0]) else polarity(zhi!![0])
        row.addView(tv(st, GRAY, 14))
        row.addView(tv(" " + wxZhi, wxColor(wxZhi), 14))
        row.addView(tv(" $ws", INK, 15))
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

    private fun buildGongCell(r: Jinkoujue.Result, idx: Int, onPick: (Int) -> Unit): LinearLayout {
        val p = r.palaces[idx]
        val isSel = idx == selected
        val cell = LinearLayout(this)
        cell.orientation = LinearLayout.VERTICAL
        cell.setBackgroundResource(if (isSel) R.drawable.bg_gong_sel else R.drawable.bg_gong)
        cell.setPadding(dp(4), dp(6), dp(4), dp(6))
        cell.tag = idx

        val hz = tv(p.zhi, wxColor(Jinkoujue.WXZ[p.zhi] ?: ""), 18)
        hz.gravity = Gravity.CENTER
        cell.addView(hz, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.HORIZONTAL
        body.gravity = Gravity.CENTER_VERTICAL

        val left = LinearLayout(this)
        left.orientation = LinearLayout.VERTICAL
        left.gravity = Gravity.CENTER_HORIZONTAL
        left.addView(tv(p.renYuan, wxColor(Jinkoujue.WXG[p.renYuan] ?: ""), 13))
        val l2 = LinearLayout(this)
        l2.gravity = Gravity.CENTER
        l2.addView(tv(p.guiGan, wxColor(Jinkoujue.WXG[p.guiGan] ?: ""), 12))
        l2.addView(tv(p.guiZhi, wxColor(Jinkoujue.WXZ[p.guiZhi] ?: ""), 12))
        l2.addView(tv(p.guiName, INK, 11))
        left.addView(l2)
        val l3 = LinearLayout(this)
        l3.gravity = Gravity.CENTER
        l3.addView(tv(p.jiangGan, wxColor(Jinkoujue.WXG[p.jiangGan] ?: ""), 12))
        l3.addView(tv(p.jiangZhi, wxColor(Jinkoujue.WXZ[p.jiangZhi] ?: ""), 12))
        l3.addView(tv(p.jiangName, INK, 11))
        left.addView(l3)
        body.addView(left, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val right = LinearLayout(this)
        right.orientation = LinearLayout.VERTICAL
        right.gravity = Gravity.CENTER_HORIZONTAL
        for (st in listOf(p.renWs, p.guiWs, p.jiangWs, p.diFenWs))
            right.addView(tv(st, Color.parseColor("#5A5A60"), 11))
        body.addView(right, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT))

        cell.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        cell.setOnClickListener { onPick(idx) }
        return cell
    }

    private fun buildCenter(r: Jinkoujue.Result): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setBackgroundResource(R.drawable.bg_gong)
        c.setPadding(dp(6), dp(10), dp(6), dp(10))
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
                col.addView(tv(labels[k], GRAY, 11))
                val t = tv(gz[0].toString(), wxColor(Jinkoujue.WXG[gz[0].toString()] ?: ""), 24)
                t.gravity = Gravity.CENTER
                col.addView(t)
                val t2 = tv(gz[1].toString(), wxColor(Jinkoujue.WXZ[gz[1].toString()] ?: ""), 24)
                t2.gravity = Gravity.CENTER
                col.addView(t2)
            }
            gzCols.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        c.addView(gzCols)
        return c
    }

    private fun buildBoard(r: Jinkoujue.Result): LinearLayout {
        val board = card()
        board.setPadding(dp(6), dp(6), dp(6), dp(6))
        board.setBackgroundColor(Color.parseColor("#E2E2E4"))
        val grid = GridLayout(this)
        grid.columnCount = 4
        val POS = linkedMapOf("巳" to intArrayOf(0, 0), "午" to intArrayOf(0, 1), "未" to intArrayOf(0, 2), "申" to intArrayOf(0, 3),
            "辰" to intArrayOf(1, 0), "酉" to intArrayOf(1, 3), "卯" to intArrayOf(2, 0), "戌" to intArrayOf(2, 3),
            "寅" to intArrayOf(3, 0), "丑" to intArrayOf(3, 1), "子" to intArrayOf(3, 2), "亥" to intArrayOf(3, 3))

        fun addCell(idx: Int, row: Int, col: Int) {
            val cell = buildGongCell(r, idx) { i ->
                selected = i
                showResult()
            }
            val p = GridLayout.LayoutParams()
            p.rowSpec = GridLayout.spec(row, 1, 1f)
            p.columnSpec = GridLayout.spec(col, 1, 1f)
            p.width = 0
            p.height = dp(96)
            p.setMargins(1, 1, 1, 1)
            grid.addView(cell, p)
        }

        fun addCenter() {
            val p = GridLayout.LayoutParams()
            p.rowSpec = GridLayout.spec(1, 2, 1f)
            p.columnSpec = GridLayout.spec(1, 2, 1f)
            p.width = 0
            p.height = GridLayout.LayoutParams.MATCH_PARENT
            p.setMargins(1, 1, 1, 1)
            grid.addView(buildCenter(r), p)
        }

        for ((zhi, pos) in POS) addCell(Jinkoujue.ZHI.indexOf(zhi), pos[0], pos[1])
        // 先加四角，再加中心（GridLayout 按行列 spec 定位，顺序无关）
        addCenter()
        board.addView(grid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, GridLayout.LayoutParams.WRAP_CONTENT))
        return board
    }

    private fun showResult() {
        val r = lastResult ?: return
        resultContainer.removeAllViews()
        resultContainer.visibility = View.VISIBLE
        if (selected < 0) selected = r.selectedIndex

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
            addView(tv("二〇二六年".let { "" } + "$leap$ycn年${MONTH_CN[(lun.month - 1 + 12) % 12]}月${dayCn(lun.day)}", INK, 19))
            addView(tv(" " + lun.hourZhi + "时", RED, 19))
        })
        info.addView(hLine())
        info.addView(infoRow("四值") {
            r.siZhu.forEach { gz ->
                val g = tv(gz[0].toString(), wxColor(Jinkoujue.WXG[gz[0].toString()] ?: ""), 22)
                g.setPadding(dp(8), 0, 0, 0)
                addView(g)
                addView(tv(gz[1].toString(), wxColor(Jinkoujue.WXZ[gz[1].toString()] ?: ""), 22))
            }
            addView(tv("　[${r.xunkong}空]", RED, 13))
        })
        info.addView(hLine())
        info.addView(infoRow("月将") { addView(tv(r.yueJiang, BLUE, 22)) })
        resultContainer.addView(info)
        addGap(14)

        // ── 四位大卡 ──
        resultContainer.addView(buildBigCard(r))
        addGap(14)

        // ── 十二宫方盘 ──
        resultContainer.addView(buildBoard(r))
    }
}
