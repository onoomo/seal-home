package com.wink.sealhome

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.wink.sealhome.engine.Qiduweng
import com.wink.sealhome.engine.QiduwengData
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** 戚都翁起课页 —— View/XML 版，UI 1:1 对齐问心处 Compose 版（去存档/AI） */
class QiduwengActivity : AppCompatActivity() {

    private lateinit var resultContainer: LinearLayout
    private lateinit var etDate: EditText
    private lateinit var etQuestion: EditText
    private var caseIdx = 0

    private val LABEL = Color.parseColor("#4A5A8A")
    private val TEXT = Color.parseColor("#2A2620")
    private val RED = Color.parseColor("#B0392E")

    private fun wxColor(wx: String) = when (wx) {
        "金" -> Color.parseColor("#FFA500"); "水" -> Color.parseColor("#0074E4")
        "木" -> Color.parseColor("#00A879"); "火" -> Color.parseColor("#ED4D49")
        "土" -> Color.parseColor("#A64B00"); else -> TEXT
    }

    private fun ganColor(g: String) = when (g) {
        "甲", "乙", "寅", "卯" -> Color.parseColor("#00A879")
        "丙", "丁", "巳", "午" -> Color.parseColor("#ED4D49")
        "戊", "己", "辰", "戌", "丑", "未" -> Color.parseColor("#A64B00")
        "庚", "辛", "申", "酉" -> Color.parseColor("#FFA500")
        "壬", "癸", "亥", "子" -> Color.parseColor("#0074E4")
        else -> TEXT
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qiduweng)

        etDate = findViewById(R.id.etDate)
        etQuestion = findViewById(R.id.etQuestion)
        resultContainer = findViewById(R.id.resultContainer)
        etDate.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnCast).setOnClickListener { cast() }
    }

    private fun cast() {
        try {
            val dt = LocalDateTime.parse(etDate.text.toString().trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            showResult(Qiduweng.paipan(dt), etQuestion.text.toString())
        } catch (e: Exception) {
            Toast.makeText(this, "排盘失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showResult(r: Qiduweng.Result, question: String) {
        resultContainer.removeAllViews()
        resultContainer.visibility = View.VISIBLE
        val questionText = question.ifEmpty { "输入预测事项" }

        // ── 信息表 ──
        val info = card()
        info.addView(infoLine("事项", questionText, question.isEmpty()))
        info.addView(infoLine("起局", r.ju))
        info.addView(infoLine("日期", r.date))
        info.addView(infoLine("节气", r.jieqi))

        // 四柱表头
        val headRow = LinearLayout(this)
        headRow.orientation = LinearLayout.HORIZONTAL
        headRow.setPadding(0, dp(6), 0, dp(6))
        headRow.addView(View(this), LinearLayout.LayoutParams(dp(52), 0))
        for (h in listOf("年柱", "月柱", "日柱", "时柱")) {
            val t = tv(h, LABEL, 14)
            t.gravity = Gravity.CENTER
            headRow.addView(t, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        info.addView(headRow)

        // 四柱竖排干支
        val gzRow = LinearLayout(this)
        gzRow.orientation = LinearLayout.HORIZONTAL
        gzRow.gravity = Gravity.CENTER_VERTICAL
        gzRow.setPadding(0, 0, 0, dp(4))
        val lb4 = tv("四柱", LABEL, 15)
        lb4.layoutParams = LinearLayout.LayoutParams(dp(52), LinearLayout.LayoutParams.WRAP_CONTENT)
        gzRow.addView(lb4)
        for (gz in r.siZhu) {
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER_HORIZONTAL
            val g = gz.getOrNull(0)?.toString() ?: ""
            val z = gz.getOrNull(1)?.toString() ?: ""
            val t1 = tv(g, ganColor(g), 24, bold = true, serif = true)
            val t2 = tv(z, ganColor(z), 24, bold = true, serif = true)
            col.addView(t1); col.addView(t2)
            gzRow.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        info.addView(gzRow)

        // 旬空
        val kongRow = LinearLayout(this)
        kongRow.orientation = LinearLayout.HORIZONTAL
        kongRow.setPadding(0, 0, 0, dp(8))
        kongRow.addView(View(this), LinearLayout.LayoutParams(dp(52), 0))
        for (k in r.xunKong) {
            val t = tv(k, TEXT, 15)
            t.gravity = Gravity.CENTER
            kongRow.addView(t, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        info.addView(kongRow)
        resultContainer.addView(info)

        // ── 体用大卡 ──
        val big = card(border = true)
        big.setPadding(dp(40), dp(18), dp(40), dp(18))
        big.gravity = Gravity.CENTER_HORIZONTAL

        fun bigRow(prefix: String, main: TextView, state: String): View {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            val lb = tv(prefix, Color.parseColor("#888888"), 15)
            lb.gravity = Gravity.END
            lb.layoutParams = LinearLayout.LayoutParams(dp(38), LinearLayout.LayoutParams.WRAP_CONTENT)
            row.addView(lb)
            row.addView(View(this), LinearLayout.LayoutParams(dp(6), 0))
            main.gravity = Gravity.CENTER
            row.addView(main)
            row.addView(View(this), LinearLayout.LayoutParams(dp(6), 0))
            val st = tv(state, Color.parseColor("#999999"), 15)
            st.layoutParams = LinearLayout.LayoutParams(dp(38), LinearLayout.LayoutParams.WRAP_CONTENT)
            row.addView(st)
            return row
        }

        val yongMain = LinearLayout(this)
        yongMain.orientation = LinearLayout.VERTICAL
        yongMain.gravity = Gravity.CENTER_HORIZONTAL
        yongMain.addView(tv(r.hourStarAlias, wxColor(r.yongXing), 13, bold = true))
        yongMain.addView(tv(r.yongXing, wxColor(r.yongXing), 44, bold = true, serif = true))
        big.addView(bigRow("用", yongMain, r.yongState), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER_HORIZONTAL })

        val divider = View(this)
        divider.setBackgroundColor(Color.parseColor("#EEEEEE"))
        big.addView(divider, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
            setMargins(dp(0), dp(14), dp(0), dp(14)) })

        big.addView(bigRow("体", tv(r.tiZhi, wxColor(r.tiWx), 44, bold = true, serif = true), r.tiState),
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER_HORIZONTAL })

        big.setPadding(dp(40), dp(18), dp(40), dp(18))
        val footer = tv("月令${r.yueLingZhi}${r.yueLingWx}月　${r.relation}", Color.parseColor("#999999"), 14)
        footer.gravity = Gravity.CENTER
        big.addView(footer, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(18) })
        resultContainer.addView(big)
        addGap(16)

        // ── 体用类象卡 ──
        val dy = card(border = true)
        dy.setPadding(dp(14), dp(12), dp(14), dp(12))
        dy.addView(tv("体用类象", RED, 15, bold = true))
        addGap(10, dy)
        val labels = listOf("形体", "性情", "部位", "职业")
        val tiDy = QiduwengData.TI_DUANYU[r.tiZhi]
        val yongDy = QiduwengData.YONG_DUANYU[r.yongXing]

        fun dyRows(head: String, arr: List<String>?) {
            if (arr == null) return
            dy.addView(tv(head, LABEL, 13, bold = true))
            labels.forEachIndexed { i, lb ->
                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                row.setPadding(0, dp(3), 0, dp(3))
                val t = tv(lb, LABEL, 12)
                t.layoutParams = LinearLayout.LayoutParams(dp(38), LinearLayout.LayoutParams.WRAP_CONTENT)
                row.addView(t)
                row.addView(tv(arr[i], Color.parseColor("#555555"), 12),
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                dy.addView(row)
            }
        }
        dyRows("体 · ${r.tiZhi}（${r.tiWx}）", tiDy)
        dyRows("用 · ${r.yongXing}", yongDy)
        resultContainer.addView(dy)
        addGap(16)

        // ── 占断口诀卡（左右翻页）──
        val caseKeys = QiduwengData.CASES.keys.toList()
        val caseCard = card(border = true)
        caseCard.setPadding(dp(12), dp(14), dp(12), dp(14))
        val caseHead = LinearLayout(this)
        caseHead.orientation = LinearLayout.HORIZONTAL
        caseHead.gravity = Gravity.CENTER_VERTICAL
        val prev = tv("‹", RED, 20)
        prev.gravity = Gravity.CENTER
        prev.setBackgroundResource(R.drawable.bg_edit)
        prev.setOnClickListener { caseIdx = (caseIdx - 1 + caseKeys.size) % caseKeys.size; refreshCase(caseCard, caseKeys) }
        caseHead.addView(prev, LinearLayout.LayoutParams(dp(30), dp(30)))
        val caseTitle = tv(caseKeys[caseIdx], RED, 17, bold = true)
        caseTitle.gravity = Gravity.CENTER
        caseHead.addView(caseTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val next = tv("›", RED, 20)
        next.gravity = Gravity.CENTER
        next.setBackgroundResource(R.drawable.bg_edit)
        next.setOnClickListener { caseIdx = (caseIdx + 1) % caseKeys.size; refreshCase(caseCard, caseKeys) }
        caseHead.addView(next, LinearLayout.LayoutParams(dp(30), dp(30)))
        caseCard.addView(caseHead)
        addGap(12, caseCard)
        resultContainer.addView(caseCard)
        refreshCase(caseCard, caseKeys)

        // ── 重新排盘 ──
        addGap(16)
        val reset = tv("重新排盘", Color.parseColor("#A8843E"), 13, serif = true)
        reset.gravity = Gravity.CENTER
        reset.setBackgroundResource(R.drawable.bg_reset)
        reset.setPadding(0, dp(12), 0, dp(12))
        reset.setOnClickListener { resultContainer.removeAllViews(); resultContainer.visibility = View.GONE }
        resultContainer.addView(reset)
    }

    private fun refreshCase(caseCard: LinearLayout, caseKeys: List<String>) {
        // 移除旧口诀正文与页码，保留表头
        while (caseCard.childCount > 2) caseCard.removeViewAt(2)
        val key = caseKeys.getOrNull(caseIdx) ?: return
        val lines = QiduwengData.CASES[key] ?: return
        for (line in lines) {
            val t = tv(line, Color.parseColor("#666666"), 14)
            t.gravity = Gravity.CENTER
            val p = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            p.setMargins(0, dp(4), 0, dp(4))
            caseCard.addView(t, p)
        }
        val page = tv("${caseIdx + 1} / ${caseKeys.size}", Color.parseColor("#BBBBBB"), 13)
        page.gravity = Gravity.CENTER
        caseCard.addView(page, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        // 更新标题
        (caseCard.getChildAt(0) as LinearLayout).getChildAt(1).let { (it as TextView).text = key }
    }

    private fun addGap(h: Int, parent: LinearLayout = resultContainer) {
        val v = View(this)
        parent.addView(v, LinearLayout.LayoutParams(1, dp(h)))
    }
}
