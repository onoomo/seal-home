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
import com.wink.sealhome.engine.AlmanacData
import com.wink.sealhome.engine.Qiduweng
import com.wink.sealhome.engine.QiduwengData
import com.wink.sealhome.util.LunarCalendar
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** 戚都翁结果页 —— 1:1 易学工具图1：信息卡(公历/农历/四柱带纳音旬空) + 体用箭头大卡 + ①体②用类象卡 */
class QiduwengResultActivity : AppCompatActivity() {

    private lateinit var resultContainer: LinearLayout
    private var lastResult: Qiduweng.Result? = null
    private var question = ""
    private var year = 0; private var month = 0; private var day = 0
    private var hour = 0; private var minute = 0

    private val INK = Color.parseColor("#1C1C1E")
    private val GRAY = Color.parseColor("#9C9CA3")
    private val RED = Color.parseColor("#C2483B")
    private val GREEN = Color.parseColor("#2E8B57")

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
        setContentView(R.layout.activity_qiduweng_result)

        resultContainer = findViewById(R.id.resultContainer)
        question = intent.getStringExtra("question") ?: ""
        val dtText = intent.getStringExtra("dt")

        try {
            val dt = LocalDateTime.parse(dtText, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            year = dt.year; month = dt.monthValue; day = dt.dayOfMonth
            hour = dt.hour; minute = dt.minute
            val manualTi = intent.getStringExtra("manualTi")
            val manualYong = intent.getStringExtra("manualYong")
            lastResult = if (manualTi != null && manualYong != null)
                Qiduweng.paipanManual(dt, manualTi, manualYong) else Qiduweng.paipan(dt)
        } catch (e: Exception) {
            Toast.makeText(this, "排盘失败：${e.message}", Toast.LENGTH_SHORT).show()
            finish(); return
        }
        showResult(lastResult!!)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
    }

    private fun circled(n: Int): String = when (n) { 1 -> "①"; 2 -> "②"; else -> "$n" }

    private fun showResult(r: Qiduweng.Result) {
        // ── 信息卡：公历/农历/四柱 ──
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

        // 四柱 4 列：标签 / 干支着色 / 纳音 / 旬空，日柱高亮
        val gzRow = LinearLayout(this)
        gzRow.orientation = LinearLayout.HORIZONTAL
        gzRow.setPadding(dp(6), dp(14), dp(6), dp(14))
        val colLabels = listOf("年柱", "月柱", "日柱", "时柱")
        r.siZhu.forEachIndexed { i, gz ->
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER_HORIZONTAL
            if (i == 2) col.setBackgroundResource(R.drawable.bg_card_light)
            else col.background = null
            col.setPadding(dp(6), dp(10), dp(6), dp(10))
            val lt = tv(colLabels[i], GRAY, 14)
            lt.gravity = Gravity.CENTER
            col.addView(lt, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            val line = LinearLayout(this)
            line.gravity = Gravity.CENTER
            line.addView(tv(gz[0].toString(), wxColor(gz[0].toString()), 26))
            line.addView(tv(gz[1].toString(), wxColor(gz[1].toString()), 26))
            col.addView(line, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            val ny = tv(AlmanacData.NAYIN[gz] ?: "", GRAY, 12)
            ny.gravity = Gravity.CENTER
            col.addView(ny, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            val kk = tv(r.xunKong.getOrNull(i) ?: "", GRAY, 12)
            kk.text = (r.xunKong.getOrNull(i) ?: "") + "空"
            kk.gravity = Gravity.CENTER
            col.addView(kk, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            gzRow.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        info.addView(gzRow)
        resultContainer.addView(info)
        addGap(14)

        // ── 体用大卡：用(上) → 用生体↓ → 体(下) ──
        val big = card()
        big.setPadding(dp(20), dp(24), dp(20), dp(24))
        big.gravity = Gravity.CENTER_HORIZONTAL

        fun stateRow(state: String, wxBig: String, mainColor: Int, circ: Int): View {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER
            val st = tv(state, GRAY, 18)
            st.layoutParams = LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT)
            st.gravity = Gravity.CENTER
            row.addView(st)
            row.addView(tv(wxBig, mainColor, 72, serif = true))
            val ci = tv(circled(circ), GRAY, 18)
            ci.layoutParams = LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT)
            ci.gravity = Gravity.CENTER
            row.addView(ci)
            return row
        }

        big.addView(stateRow(r.yongState, r.yongXing, wxColor(r.yongXing), 2))
        val rel = tv(r.relationDesc.replace("，", "\n").split("\n")[0], INK, 18)
        rel.gravity = Gravity.CENTER
        big.addView(rel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        val arrow = tv("↓", GREEN, 22, bold = true)
        arrow.gravity = Gravity.CENTER
        big.addView(arrow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2); bottomMargin = dp(2) })
        big.addView(stateRow(r.tiState, r.tiZhi, wxColor(r.tiWx), 1))

        // 结论行：大吉/吉/凶（左右细线夹红字）
        val verdict = when (r.relation) {
            "用生体" -> "大吉"
            "比和" -> "吉"
            "体克用" -> "吉"
            "体生用" -> "凶"
            else -> "凶"
        }
        val vRow = LinearLayout(this)
        vRow.orientation = LinearLayout.HORIZONTAL
        vRow.gravity = Gravity.CENTER
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(20)
        val l1 = View(this)
        l1.setBackgroundColor(Color.parseColor("#E8E8EA"))
        vRow.addView(l1, LinearLayout.LayoutParams(0, dp(1), 1f))
        vRow.addView(tv("  $verdict  ", RED, 24, bold = true))
        val l2 = View(this)
        l2.setBackgroundColor(Color.parseColor("#E8E8EA"))
        vRow.addView(l2, LinearLayout.LayoutParams(0, dp(1), 1f))
        big.addView(vRow, lp)
        resultContainer.addView(big)
        addGap(14)

        // ── ①体 / ②用 两张类象卡 ──
        val labels = listOf("形体", "性情", "部位", "职业")
        val tiDy = QiduwengData.TI_DUANYU[r.tiZhi]
        val yongDy = QiduwengData.YONG_DUANYU[r.yongXing]

        fun dyCard(no: Int, headMain: View, tagText: String, arr: List<String>?) {
            if (arr == null) return
            val c = card()
            val head = LinearLayout(this)
            head.orientation = LinearLayout.HORIZONTAL
            head.gravity = Gravity.CENTER_VERTICAL
            head.setPadding(dp(18), dp(14), dp(18), dp(14))
            head.addView(tv(circled(no) + "  ", GRAY, 17))
            head.addView(headMain)
            head.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
            val pill = tv(tagText, GRAY, 13)
            pill.setBackgroundResource(R.drawable.bg_card_light)
            pill.setPadding(dp(14), dp(3), dp(14), dp(3))
            head.addView(pill)
            c.addView(head)
            c.addView(hLine())
            labels.forEachIndexed { i, lb ->
                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                row.setPadding(dp(18), dp(13), dp(18), dp(13))
                val t = tv(lb, GRAY, 15)
                t.layoutParams = LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT)
                row.addView(t)
                row.addView(tv(arr[i], INK, 15), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                c.addView(row)
                if (i < labels.size - 1) c.addView(hLine())
            }
            resultContainer.addView(c)
            addGap(14)
        }

        val tiHead = LinearLayout(this)
        tiHead.gravity = Gravity.CENTER_VERTICAL
        tiHead.addView(tv("体 ", INK, 18))
        tiHead.addView(tv(r.tiZhi, wxColor(r.tiWx), 24))
        tiHead.addView(tv("（${r.tiWx}）", wxColor(r.tiWx), 18))
        dyCard(1, wrapped(tiHead), r.tiState, tiDy)

        val yongHead = LinearLayout(this)
        yongHead.gravity = Gravity.CENTER_VERTICAL
        yongHead.addView(tv("用 ", INK, 18))
        yongHead.addView(tv(r.yongXing, wxColor(r.yongXing), 24))
        dyCard(2, wrapped(yongHead), r.yongState, yongDy)
    }

    private fun wrapped(v: View): View {
        val w = LinearLayout(this)
        w.orientation = LinearLayout.HORIZONTAL
        w.gravity = Gravity.CENTER_VERTICAL
        w.addView(v, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return w
    }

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
}
