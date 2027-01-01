package com.wink.sealhome

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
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
import com.wink.sealhome.util.LunarCalendar
import android.app.AlertDialog
import java.time.LocalDateTime
import java.util.Random

/** 戚都翁表单页 —— 1:1 易学工具图2（基本盘/随机盘+起卦时间卡+占测+推演），点「推演」跳结果页 */
class QiduwengActivity : AppCompatActivity() {

    private lateinit var segMode: LinearLayout
    private lateinit var tvSolarLine: TextView
    private lateinit var tvTime: TextView
    private lateinit var etQuestion: EditText

    private var mode = 0              // 0基本盘 1随机盘
    private var selYong = "土"        // 随机盘手选用（五行）
    private var selTi = "卯"          // 随机盘手选体（地支）
    private var year = 0; private var month = 0; private var day = 0
    private var hour = 0; private var minute = 0

    private val INK = Color.parseColor("#1C1C1E")

    private val MONTH_CN = arrayOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")
    private val CN_NUM = arrayOf("零", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十")
    private fun dayCn(d: Int) = when {
        d == 10 -> "初十"; d == 20 -> "二十"; d == 30 -> "三十"
        d < 10 -> "初" + CN_NUM[d]
        d < 20 -> "十" + CN_NUM[d - 10]
        else -> "廿" + CN_NUM[d - 20]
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

    private fun seg(container: LinearLayout, labels: List<String>, current: Int, onPick: (Int) -> Unit) {
        container.removeAllViews()
        labels.forEachIndexed { i, s ->
            val sel = i == current
            val c = tv(s, if (sel) Color.WHITE else Color.parseColor("#6B6B72"), 15, bold = sel)
            c.setBackgroundResource(if (sel) R.drawable.bg_seg_sel else Color.TRANSPARENT)
            c.gravity = Gravity.CENTER
            c.setPadding(0, dp(10), 0, dp(10))
            c.setOnClickListener { onPick(i) }
            container.addView(c, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun refreshTimeLine() {
        val dt = LocalDateTime.of(year, month, day, hour, minute)
        val lun = LunarCalendar.fromDateTime(dt)
        tvSolarLine.text = lun.hourZhi + "时 · " + MONTH_CN[(lun.month - 1 + 12) % 12] + "月" + dayCn(lun.day)
        tvTime.text = String.format("%04d-%02d-%02d %02d:%02d", year, month, day, hour, minute)
    }

    private fun resetToNow() {
        val n = LocalDateTime.now()
        year = n.year; month = n.monthValue; day = n.dayOfMonth
        hour = n.hour; minute = n.minute
        refreshTimeLine()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qiduweng)

        segMode = findViewById(R.id.segMode)
        tvSolarLine = findViewById(R.id.tvSolarLine)
        tvTime = findViewById(R.id.tvTime)
        etQuestion = findViewById(R.id.etQuestion)

        resetToNow()

        fun refreshAll() {
            seg(segMode, listOf("基本盘", "随机盘"), mode) { m ->
                mode = m
                if (m == 1) {
                    val rnd = Random()
                    hour = rnd.nextInt(24); minute = rnd.nextInt(60)
                }
                buildYongTiCard()
            }
        }
        refreshAll()

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnNow).setOnClickListener { resetToNow() }
        findViewById<View>(R.id.btnPickTime).setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                year = y; month = m + 1; day = d
                TimePickerDialog(this, { _, h, mi ->
                    hour = h; minute = mi; refreshTimeLine()
                }, hour, minute, true).show()
            }, year, month - 1, day).show()
        }
        findViewById<View>(R.id.btnCast).setOnClickListener { cast() }

        buildYongTiCard()
    }

    private val GRAYV = Color.parseColor("#9C9CA3")

    /** 随机盘模式下显示「用/体」手选卡（易学工具图1同款） */
    private fun buildYongTiCard() {
        val holder = findViewById<LinearLayout>(R.id.yongTiHolder)
        holder.removeAllViews()
        if (mode != 1) return
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setBackgroundResource(R.drawable.bg_card_light)
        card.setPadding(dp(18), dp(4), dp(18), dp(4))

        fun row(label: String, value: String, onPick: () -> Unit): View {
            val r = LinearLayout(this)
            r.orientation = LinearLayout.HORIZONTAL
            r.gravity = Gravity.CENTER_VERTICAL
            r.setPadding(0, dp(14), 0, dp(14))
            val lb = tv(label, INK, 17, bold = true)
            lb.layoutParams = LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT)
            r.addView(lb)
            r.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
            r.addView(tv(value, INK, 17))
            r.addView(tv(" ▾", GRAYV, 13))
            r.setOnClickListener { onPick() }
            return r
        }
        val wxList = arrayOf("水", "火", "木", "金", "土")
        val zhiList = arrayOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
        card.addView(row("用", selYong) {
            AlertDialog.Builder(this).setTitle("选择用（五行）")
                .setItems(wxList) { _, w -> selYong = wxList[w]; buildYongTiCard() }.show()
        })
        card.addView(hLine())
        card.addView(row("体", selTi) {
            AlertDialog.Builder(this).setTitle("选择体（地支）")
                .setItems(zhiList) { _, w -> selTi = zhiList[w]; buildYongTiCard() }.show()
        })
        holder.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
    }

    private fun hLine(): View {
        val v = View(this)
        v.setBackgroundColor(Color.parseColor("#E8E8EA"))
        return v
    }

    private fun cast() {
        if (mode == 1) {
            val rnd = Random()
            hour = rnd.nextInt(24); minute = rnd.nextInt(60)
        }
        val dt = LocalDateTime.of(year, month, day, hour, minute)
        val intent = Intent(this, QiduwengResultActivity::class.java)
            .putExtra("dt", dt.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
            .putExtra("question", etQuestion.text.toString())
        if (mode == 1) intent.putExtra("manualTi", selTi).putExtra("manualYong", selYong)
        startActivity(intent)
    }
}
