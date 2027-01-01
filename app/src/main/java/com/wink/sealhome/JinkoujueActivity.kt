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
import java.time.format.DateTimeFormatter

/** 金口诀起课页 —— 表单 1:1 对齐易学工具图1（浅色卡+男女/阳阴历分段+宫格），结果区沿用圆章风格 */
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
    private var tableCard: LinearLayout? = null

    private var year = 0; private var month = 0; private var day = 0
    private var hour = 0; private var minute = 0

    private val LABEL = Color.parseColor("#4A5A8A")
    private val TEXT = Color.parseColor("#2A2620")
    private val RED = Color.parseColor("#B0392E")
    private val INK = Color.parseColor("#1C1C1E")
    private val GRAY = Color.parseColor("#9C9CA3")

    private val MONTH_CN = arrayOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")
    private val CN_NUM = arrayOf("零", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十")
    private fun dayCn(d: Int) = when {
        d == 10 -> "初十"; d == 20 -> "二十"; d == 30 -> "三十"
        d < 10 -> "初" + CN_NUM[d]
        d < 20 -> "十" + CN_NUM[d - 10]
        else -> "廿" + CN_NUM[d - 20]
    }

    private fun wxColor(wx: String) = when (wx) {
        "金" -> Color.parseColor("#FFA500"); "水" -> Color.parseColor("#0074E4")
        "木" -> Color.parseColor("#00A879"); "火" -> Color.parseColor("#ED4D49")
        "土" -> Color.parseColor("#A64B00"); else -> TEXT
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tv(text: String, color: Int, size: Int, bold: Boolean = false, serif: Boolean = false): TextView {
        val t = TextView(this)
        t.text = text
        t.setTextColor(color)
        t.textSize = size.toFloat()
        if (bold) t.setTypeface(null, Typeface.BOLD)
        if (serif) t.typeface = Typeface.SERIF
        return t
    }

    private fun card(border: Boolean = false): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.VERTICAL
        l.setBackgroundResource(if (border) R.drawable.bg_card_border else R.drawable.bg_card)
        return l
    }

    private fun infoLine(label: String, value: String, gray: Boolean = false): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(dp(14), dp(7), dp(14), dp(7))
        val lb = tv(label, LABEL, 15)
        lb.layoutParams = LinearLayout.LayoutParams(dp(52), LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(lb)
        row.addView(tv(value, if (gray) Color.parseColor("#999999") else TEXT, 15))
        return row
    }

    private fun addGap(h: Int, parent: LinearLayout = resultContainer) {
        val v = View(this)
        parent.addView(v, LinearLayout.LayoutParams(1, dp(h)))
    }

    /** 分段控件：胶囊容器 + 两项，选中黑 */
    private fun seg(container: LinearLayout, labels: List<String>, current: Int, onPick: (Int) -> Unit) {
        container.removeAllViews()
        labels.forEachIndexed { i, s ->
            val sel = i == current
            val c = tv(s, if (sel) Color.WHITE else Color.parseColor("#6B6B72"), 15, bold = sel, serif = true)
            c.setBackgroundResource(if (sel) R.drawable.bg_seg_sel else Color.TRANSPARENT)
            c.gravity = Gravity.CENTER
            c.setPadding(0, dp(8), 0, dp(8))
            c.setOnClickListener { onPick(i) }
            container.addView(c, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    /** 4 列宫格：白底圆角块，选中黑底白字 */
    private fun zhiGrid(grid: GridLayout, current: Int, onPick: (Int) -> Unit) {
        grid.removeAllViews()
        Jinkoujue.ZHI.forEachIndexed { i, z ->
            val sel = i == current
            val c = tv(z, if (sel) Color.WHITE else INK, 18, serif = true)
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

    private fun nowDt(): LocalDateTime = LocalDateTime.now()

    private fun refreshTimeLine() {
        val dt = LocalDateTime.of(year, month, day, hour, minute)
        val lun = LunarCalendar.fromDateTime(dt)
        val leap = if (lun.isLeap) "闰" else ""
        tvLunarShort.text = "${leap}${MONTH_CN[(lun.month - 1 + 12) % 12]}月${dayCn(lun.day)}"
        tvTime.text = String.format("%02d:%02d", hour, minute)
        tvSolarLine.text = "公历 ${String.format("%04d-%02d-%02d", year, month, day)} · ${lun.hourZhi}时"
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

    private fun resetToNow() {
        val n = nowDt()
        year = n.year; month = n.monthValue; day = n.dayOfMonth
        hour = n.hour; minute = n.minute
        refreshTimeLine()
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

    private fun showResult() {
        val r = lastResult ?: return
        resultContainer.removeAllViews()
        resultContainer.visibility = View.VISIBLE
        val question = lastQuestion.ifEmpty { "占测..." }

        val info = card()
        info.addView(infoLine("事项", question, lastQuestion.isEmpty()))
        info.addView(infoLine("日期", "${r.solarDate}　${r.lunarDate}"))
        info.addView(infoLine("四柱", r.siZhu.joinToString(" ")))
        info.addView(infoLine("旬空", "${r.xunkong}　年空 ${r.yearXunKong}"))
        info.addView(infoLine("日旬", "${r.riXun}　四大空亡 ${r.siDaKongWang}"))
        info.addView(infoLine("月将", "${r.yueJiang}　地分 ${r.diFen}　${r.yongMode}"))
        resultContainer.addView(info)
        addGap(14)

        val sel = r.palaces[selected]
        val big = buildBigCard(r, sel)
        resultContainer.addView(big)
        addGap(14)

        val tbl = card(border = true)
        tableCard = tbl
        tbl.setPadding(0, dp(8), 0, dp(8))
        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.setPadding(0, dp(4), 0, dp(4))
        for (h in listOf("地分", "贵神", "将神", "人元")) {
            val t = tv(h, LABEL, 13)
            t.gravity = Gravity.CENTER
            head.addView(t, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        tbl.addView(head)
        resultContainer.addView(tbl)
        rebuildTable(r)
        addGap(6, tbl)
        val hint = tv("点击任意一行查看该地分四位详情", Color.parseColor("#BBBBBB"), 11)
        hint.gravity = Gravity.CENTER
        tbl.addView(hint, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        addGap(16)
        val reset = tv("重新起课", Color.parseColor("#A8843E"), 13, serif = true)
        reset.gravity = Gravity.CENTER
        reset.setBackgroundResource(R.drawable.bg_reset)
        reset.setPadding(0, dp(12), 0, dp(12))
        reset.setOnClickListener { resultContainer.removeAllViews(); resultContainer.visibility = View.GONE; lastResult = null }
        resultContainer.addView(reset)
    }

    private fun buildBigCard(r: Jinkoujue.Result, sel: Jinkoujue.Palace): LinearLayout {
        val big = card(border = true)
        big.setPadding(dp(14), dp(14), dp(14), dp(14))
        fun bigRow(label: String, build: LinearLayout.() -> Unit) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(8), 0, 0)
            val lb = tv(label, LABEL, 13)
            lb.layoutParams = LinearLayout.LayoutParams(dp(44), LinearLayout.LayoutParams.WRAP_CONTENT)
            row.addView(lb)
            row.build()
            big.addView(row)
        }
        bigRow("人元") {
            addView(tv(sel.renYuan, wxColor(Jinkoujue.WXG[sel.renYuan] ?: ""), 26, bold = true, serif = true))
            addView(tv(" ${sel.renWs}", Color.parseColor("#999999"), 13))
        }
        bigRow("贵神") {
            addView(tv(sel.guiZhi, wxColor(Jinkoujue.WXZ[sel.guiZhi] ?: ""), 26, bold = true, serif = true))
            addView(tv(sel.guiGan, wxColor(Jinkoujue.WXG[sel.guiGan] ?: ""), 14).apply { setPadding(dp(4), 0, 0, 0) })
            addView(tv(" ${sel.guiName} ${sel.guiWs}", Color.parseColor("#999999"), 13))
            if (sel.isYongGui) addView(tv(" 用", RED, 13, bold = true))
        }
        bigRow("将神") {
            addView(tv(sel.jiangZhi, wxColor(Jinkoujue.WXZ[sel.jiangZhi] ?: ""), 26, bold = true, serif = true))
            addView(tv(sel.jiangGan, wxColor(Jinkoujue.WXG[sel.jiangGan] ?: ""), 14).apply { setPadding(dp(4), 0, 0, 0) })
            addView(tv(" ${sel.jiangName} ${sel.jiangWs}", Color.parseColor("#999999"), 13))
            if (sel.isYongJiang) addView(tv(" 用", RED, 13, bold = true))
        }
        bigRow("地分") {
            addView(tv(sel.zhi, wxColor(Jinkoujue.WXZ[sel.zhi] ?: ""), 26, bold = true, serif = true))
            addView(tv(" ${sel.diFenWs}　月支${r.monthZhi}　${if (r.isDayGui) "昼贵" else "夜贵"}",
                Color.parseColor("#999999"), 13))
        }
        return big
    }

    private fun rebuildTable(r: Jinkoujue.Result) {
        val tbl = tableCard ?: return
        while (tbl.childCount > 2) tbl.removeViewAt(1)
        r.palaces.forEachIndexed { i, p ->
            val isSel = i == selected
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(6), 0, dp(6))
            row.setBackgroundColor(if (isSel) Color.parseColor("#14B0392E") else Color.TRANSPARENT)
            val cols = listOf(
                p.zhi + (if (p.isYongGui || p.isYongJiang) "·用" else ""),
                "${p.guiName}${p.guiZhi}",
                "${p.jiangName}${p.jiangZhi}",
                p.renYuan
            )
            cols.forEachIndexed { ci, c ->
                val t = tv(c, if (ci == 0 && isSel) RED else TEXT, if (ci == 0) 15 else 14,
                    bold = ci == 0 && isSel, serif = ci == 0)
                t.gravity = Gravity.CENTER
                row.addView(t, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }
            row.setOnClickListener {
                selected = i
                rebuildTable(r)
                resultContainer.removeViewAt(1)
                resultContainer.addView(buildBigCard(r, r.palaces[i]), 1)
            }
            tbl.addView(row, tbl.childCount - 1)
        }
    }
}
