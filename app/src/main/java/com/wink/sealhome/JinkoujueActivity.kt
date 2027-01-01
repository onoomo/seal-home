package com.wink.sealhome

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
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** 金口诀起课页 —— View/XML 版，UI 1:1 对齐问心处 Compose 版（去存档/AI） */
class JinkoujueActivity : AppCompatActivity() {

    private lateinit var resultContainer: LinearLayout
    private lateinit var lunarRow: LinearLayout
    private lateinit var etDate: EditText
    private lateinit var etQuestion: EditText
    private lateinit var etLunarMonth: EditText
    private lateinit var etLunarDay: EditText

    private var calType = 0          // 0阳历 1阴历
    private var lunarLeap = 0        // 0平月 1闰月
    private var yueJiang = -1
    private var diFen = -1
    private var selected = -1        // 十二宫选中行
    private var lastResult: Jinkoujue.Result? = null
    private var lastQuestion = ""
    private var tableCard: LinearLayout? = null

    private val LABEL = Color.parseColor("#4A5A8A")
    private val TEXT = Color.parseColor("#2A2620")
    private val RED = Color.parseColor("#B0392E")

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

    /** 双选 chip 行（阳历/阴历、平月/闰月） */
    private fun chipLine(labels: List<String>, current: Int, onPick: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        labels.forEachIndexed { i, s ->
            val c = tv(s, if (i == current) Color.WHITE else Color.parseColor("#555555"), 14)
            c.setBackgroundResource(if (i == current) R.drawable.bg_chip_sel else R.drawable.bg_chip_nor)
            c.setPadding(dp(14), dp(6), dp(14), dp(6))
            c.setOnClickListener { onPick(i) }
            val p = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            p.setMargins(0, 0, dp(8), 0)
            row.addView(c, p)
        }
        return row
    }

    /** 十二支 chip 网格（6 列 × 2 行），选中的存 index */
    private fun zhiGrid(grid: GridLayout, current: Int, onPick: (Int) -> Unit) {
        grid.removeAllViews()
        Jinkoujue.ZHI.forEachIndexed { i, z ->
            val sel = i == current
            val c = tv(z, if (sel) Color.WHITE else Color.parseColor("#555555"), 14)
            c.setBackgroundResource(if (sel) R.drawable.bg_chip_sel else R.drawable.bg_chip_nor)
            c.gravity = Gravity.CENTER
            c.setPadding(0, dp(6), 0, dp(6))
            c.setOnClickListener { onPick(i) }
            val p = GridLayout.LayoutParams()
            p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            p.setMargins(dp(2), dp(2), dp(2), dp(2))
            grid.addView(c, p)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_jinkoujue)

        etDate = findViewById(R.id.etDate)
        etQuestion = findViewById(R.id.etQuestion)
        resultContainer = findViewById(R.id.resultContainer)
        lunarRow = findViewById(R.id.lunarRow)
        etDate.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))

        val calChips = findViewById<LinearLayout>(R.id.calChips)
        val yueJiangGrid = findViewById<GridLayout>(R.id.yueJiangGrid)
        val diFenGrid = findViewById<GridLayout>(R.id.diFenGrid)

        fun refreshChips() {
            calChips.removeAllViews()
            calChips.addView(chipLine(listOf("阳历", "阴历"), calType) { calType = it; refreshForm() })
            zhiGrid(yueJiangGrid, yueJiang) { yueJiang = it; refreshChips() }
            zhiGrid(diFenGrid, diFen) { diFen = it; refreshChips() }
        }

        fun refreshLunar() {
            lunarRow.removeAllViews()
            lunarRow.addView(chipLine(listOf("平月", "闰月"), lunarLeap) { lunarLeap = it; refreshLunar() })
            val m = EditText(this)
            m.id = View.generateViewId()
            m.hint = "月(1-12)"
            m.inputType = android.text.InputType.TYPE_CLASS_NUMBER
            m.gravity = Gravity.CENTER
            m.setBackgroundResource(R.drawable.bg_edit)
            m.setTextColor(TEXT); m.setHintTextColor(Color.parseColor("#999999")); m.textSize = 14f
            m.layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f)
            m.setText(etLunarMonth?.text?.toString() ?: "")
            etLunarMonth = m
            lunarRow.addView(m)
            val sp = View(this)
            lunarRow.addView(sp, LinearLayout.LayoutParams(dp(8), 0))
            val d = EditText(this)
            d.id = View.generateViewId()
            d.hint = "日"
            d.inputType = android.text.InputType.TYPE_CLASS_NUMBER
            d.gravity = Gravity.CENTER
            d.setBackgroundResource(R.drawable.bg_edit)
            d.setTextColor(TEXT); d.setHintTextColor(Color.parseColor("#999999")); d.textSize = 14f
            d.layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f)
            d.setText(etLunarDay?.text?.toString() ?: "")
            etLunarDay = d
            lunarRow.addView(d)
        }
        // 初始化
        val m0 = EditText(this); val d0 = EditText(this)
        etLunarMonth = m0; etLunarDay = d0
        refreshChips()
        refreshLunar()

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnCast).setOnClickListener { cast() }
    }

    private fun refreshForm() {
        lunarRow.visibility = if (calType == 1) View.VISIBLE else View.GONE
    }

    private fun cast() {
        if (yueJiang < 0) { Toast.makeText(this, "还没点月将哦", Toast.LENGTH_SHORT).show(); return }
        if (diFen < 0) { Toast.makeText(this, "还没点地分哦", Toast.LENGTH_SHORT).show(); return }
        try {
            val dt = LocalDateTime.parse(etDate.text.toString().trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            val lunarInput = if (calType == 1) {
                val m = etLunarMonth.text.toString().toIntOrNull() ?: throw IllegalArgumentException("农历月不正确")
                val d = etLunarDay.text.toString().toIntOrNull() ?: throw IllegalArgumentException("农历日不正确")
                Triple(m, d, lunarLeap == 1)
            } else null
            lastQuestion = etQuestion.text.toString()
            lastResult = Jinkoujue.paipan(dt, yueJiang + 1, diFen + 1, lunarInput)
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
        val question = lastQuestion.ifEmpty { "输入预测事项" }

        // ── 信息表 ──
        val info = card()
        info.addView(infoLine("事项", question, lastQuestion.isEmpty()))
        info.addView(infoLine("日期", "${r.solarDate}　${r.lunarDate}"))
        info.addView(infoLine("四柱", r.siZhu.joinToString(" ")))
        info.addView(infoLine("旬空", "${r.xunkong}　年空 ${r.yearXunKong}"))
        info.addView(infoLine("日旬", "${r.riXun}　四大空亡 ${r.siDaKongWang}"))
        info.addView(infoLine("月将", "${r.yueJiang}　地分 ${r.diFen}　${r.yongMode}"))
        resultContainer.addView(info)
        addGap(14)

        // ── 选中宫三位大卡 ──
        val sel = r.palaces[selected]
        val big = card(border = true)
        big.setPadding(dp(14), dp(14), dp(14), dp(14))
        big.id = View.generateViewId()

        fun bigRow(label: String, build: LinearLayout.() -> Unit): View {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(8), 0, 0)
            val lb = tv(label, LABEL, 13)
            lb.layoutParams = LinearLayout.LayoutParams(dp(44), LinearLayout.LayoutParams.WRAP_CONTENT)
            row.addView(lb)
            row.build()
            big.addView(row)
            return row
        }

        bigRow("人元") {
            addView(tv(sel.renYuan, wxColor(Jinkoujue.WXG[sel.renYuan] ?: ""), 26, bold = true, serif = true))
            addView(tv(" ${sel.renWs}", Color.parseColor("#999999"), 13))
        }
        bigRow("贵神") {
            addView(tv(sel.guiZhi, wxColor(Jinkoujue.WXZ[sel.guiZhi] ?: ""), 26, bold = true, serif = true))
            addView(tv(sel.guiGan, wxColor(Jinkoujue.WXG[sel.guiGan] ?: ""), 14).apply {
                setPadding(dp(4), 0, 0, 0) })
            addView(tv(" ${sel.guiName} ${sel.guiWs}", Color.parseColor("#999999"), 13))
            if (sel.isYongGui) addView(tv(" 用", RED, 13, bold = true))
        }
        bigRow("将神") {
            addView(tv(sel.jiangZhi, wxColor(Jinkoujue.WXZ[sel.jiangZhi] ?: ""), 26, bold = true, serif = true))
            addView(tv(sel.jiangGan, wxColor(Jinkoujue.WXG[sel.jiangGan] ?: ""), 14).apply {
                setPadding(dp(4), 0, 0, 0) })
            addView(tv(" ${sel.jiangName} ${sel.jiangWs}", Color.parseColor("#999999"), 13))
            if (sel.isYongJiang) addView(tv(" 用", RED, 13, bold = true))
        }
        bigRow("地分") {
            addView(tv(sel.zhi, wxColor(Jinkoujue.WXZ[sel.zhi] ?: ""), 26, bold = true, serif = true))
            addView(tv(" ${sel.diFenWs}　月支${r.monthZhi}　${if (r.isDayGui) "昼贵" else "夜贵"}",
                Color.parseColor("#999999"), 13))
        }
        resultContainer.addView(big)
        addGap(14)

        // ── 十二宫表 ──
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

        // ── 重新起课 ──
        addGap(16)
        val reset = tv("重新起课", Color.parseColor("#A8843E"), 13, serif = true)
        reset.gravity = Gravity.CENTER
        reset.setBackgroundResource(R.drawable.bg_reset)
        reset.setPadding(0, dp(12), 0, dp(12))
        reset.setOnClickListener { resultContainer.removeAllViews(); resultContainer.visibility = View.GONE; lastResult = null }
        resultContainer.addView(reset)
    }

    private fun rebuildTable(r: Jinkoujue.Result) {
        val tbl = tableCard ?: return
        // 保留表头(0)，移除旧行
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
            row.setOnClickListener { selected = i; rebuildTable(r); refreshBigCard(r) }
            tbl.addView(row, tbl.childCount - 1)
        }
    }

    /** 行切换时只重刷三位大卡 */
    private fun refreshBigCard(r: Jinkoujue.Result) {
        val old = resultContainer.indexOfChild(resultContainer.getChildAt(1))
        resultContainer.removeViewAt(1)
        // 重新生成三位大卡并插回位置 1
        val sel = r.palaces[selected]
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
            addView(tv(sel.jiangGan, wxColor(Jinkoujue.WXG[sel.guiGan] ?: ""), 14).apply { setPadding(dp(4), 0, 0, 0) })
            addView(tv(" ${sel.jiangName} ${sel.jiangWs}", Color.parseColor("#999999"), 13))
            if (sel.isYongJiang) addView(tv(" 用", RED, 13, bold = true))
        }
        bigRow("地分") {
            addView(tv(sel.zhi, wxColor(Jinkoujue.WXZ[sel.zhi] ?: ""), 26, bold = true, serif = true))
            addView(tv(" ${sel.diFenWs}　月支${r.monthZhi}　${if (r.isDayGui) "昼贵" else "夜贵"}",
                Color.parseColor("#999999"), 13))
        }
        resultContainer.addView(big, old)
    }
}
