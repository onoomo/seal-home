package com.wink.sealhome

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.wink.sealhome.util.LunarCalendar
import java.time.LocalDateTime

/** 紫微斗数输入页 —— 样式对齐金口诀表单页 */
class ZiweiActivity : AppCompatActivity() {

    private lateinit var segSex: LinearLayout
    private lateinit var segCal: LinearLayout
    private lateinit var tvSolarLine: TextView
    private lateinit var tvLunarShort: TextView
    private lateinit var tvTime: TextView
    private lateinit var hourGrid: GridLayout

    private var sex = 0               // 0男 1女
    private var calType = 0           // 0阳历 1阴历
    private var hour = 12

    private var year = 0; private var month = 0; private var day = 0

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

    private fun tv(text: String, color: Int, size: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = text
        t.setTextColor(color)
        t.textSize = size.toFloat()
        if (bold) t.setTypeface(null, Typeface.BOLD)
        t.typeface = Typeface.SERIF
        return t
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

    private fun hourCell(grid: GridLayout, current: Int, onPick: (Int) -> Unit) {
        grid.removeAllViews()
        LunarCalendar.DIZHI.forEachIndexed { i, z ->
            val sel = i == current
            val c = tv(z, if (sel) Color.WHITE else INK, 18)
            c.setBackgroundResource(if (sel) R.drawable.bg_cell_sel else R.drawable.bg_cell)
            c.gravity = Gravity.CENTER
            c.setOnClickListener { onPick(i) }
            val p = GridLayout.LayoutParams()
            p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            p.width = 0
            p.height = dp(52)
            p.setMargins(dp(3), dp(4), dp(3), dp(4))
            grid.addView(c, p)
        }
    }

    private fun refreshTimeLine() {
        val hZhi = LunarCalendar.DIZHI[((hour + 1) / 2) % 12]
        tvTime.text = String.format("%02d时", hour)
        val lun = LunarCalendar.fromDateTime(LocalDateTime.of(year, month, day, hour, 0))
        val leap = if (lun.isLeap) "闰" else ""
        tvLunarShort.text = "${leap}${MONTH_CN[(lun.month - 1 + 12) % 12]}月${dayCn(lun.day)}"
        tvSolarLine.text = "公历 ${String.format("%04d-%02d-%02d", year, month, day)} · ${hZhi}时"
    }

    private fun resetToNow() {
        val n = LocalDateTime.now()
        year = n.year; month = n.monthValue; day = n.dayOfMonth
        hour = n.hour
        refreshTimeLine()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ziwei)

        segSex = findViewById(R.id.segSex)
        segCal = findViewById(R.id.segCal)
        tvSolarLine = findViewById(R.id.tvSolarLine)
        tvLunarShort = findViewById(R.id.tvLunarShort)
        tvTime = findViewById(R.id.tvTime)
        hourGrid = findViewById(R.id.hourGrid)

        resetToNow()

        fun refreshAll() {
            seg(segSex, listOf("男", "女"), sex) { sex = it; refreshAll() }
            seg(segCal, listOf("阳历", "阴历"), calType) { calType = it; refreshAll() }
            hourCell(hourGrid, ((hour + 1) / 2) % 12) { i ->
                hour = if (i == 0) 23 else i * 2 - 1
                refreshAll()
            }
        }
        refreshAll()

        findViewById<android.view.View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<android.view.View>(R.id.btnNow).setOnClickListener { resetToNow(); refreshAll() }
        findViewById<android.view.View>(R.id.btnPickTime).setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                year = y; month = m + 1; day = d
                refreshTimeLine()
            }, year, month - 1, day).show()
        }
        findViewById<android.view.View>(R.id.btnCast).setOnClickListener { cast() }
    }

    private fun cast() {
        try {
            val intent = Intent(this, ZiweiResultActivity::class.java)
                .putExtra("year", year).putExtra("month", month).putExtra("day", day)
                .putExtra("hour", hour).putExtra("female", sex == 1)
                .putExtra("calType", calType)
            if (calType == 1) {
                val lun = LunarCalendar.fromDateTime(LocalDateTime.of(year, month, day, hour, 0))
                intent.putExtra("lunarYear", lun.year).putExtra("lunarMonth", lun.month)
                    .putExtra("lunarDay", lun.day).putExtra("lunarLeap", lun.isLeap)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "排盘失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
