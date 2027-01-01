package com.wink.sealhome

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.AdapterView
import android.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.wink.sealhome.util.LunarCalendar
import java.time.LocalDateTime

/** 飞宫小奇门输入页 —— 样式对齐金口诀表单页 */
class XiaoqimenActivity : AppCompatActivity() {

    private lateinit var segCal: LinearLayout
    private lateinit var tvSolarLine: TextView
    private lateinit var tvLunarShort: TextView
    private lateinit var tvTime: TextView
    private lateinit var hourGrid: GridLayout

    private var calType = 0           // 0阳历 1阴历
    private var hour = 12

    private var year = 0; private var month = 0; private var day = 0
    private var lunarYear = 0; private var lunarMonth = 1; private var lunarDay = 1; private var lunarLeap = false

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
            val c = tv(z, if (sel) Color.WHITE else Color.parseColor("#1C1C1E"), 18)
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
        tvSolarLine.text = if (calType == 0) {
            "公历 ${String.format("%04d-%02d-%02d", year, month, day)} · ${hZhi}时"
        } else {
            val lp = if (lunarLeap) "闰" else ""
            "农历 ${lunarYear}年 ${lp}${lunarMonth}月${dayCn(lunarDay)} · ${hZhi}时（点选修改）"
        }
    }

    private fun resetToNow() {
        val n = LocalDateTime.now()
        year = n.year; month = n.monthValue; day = n.dayOfMonth
        hour = n.hour
        val lun = LunarCalendar.fromDateTime(n)
        lunarYear = lun.year; lunarMonth = lun.month; lunarDay = lun.day; lunarLeap = lun.isLeap
        refreshTimeLine()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_xiaoqimen)

        segCal = findViewById(R.id.segCal)
        tvSolarLine = findViewById(R.id.tvSolarLine)
        tvLunarShort = findViewById(R.id.tvLunarShort)
        tvTime = findViewById(R.id.tvTime)
        hourGrid = findViewById(R.id.hourGrid)

        resetToNow()

        fun refreshAll() {
            seg(segCal, listOf("阳历", "阴历"), calType) { calType = it; refreshAll() }
            hourCell(hourGrid, ((hour + 1) / 2) % 12) { i ->
                hour = if (i == 0) 23 else i * 2 - 1
                refreshAll()
            }
        }
        refreshAll()

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnNow).setOnClickListener { resetToNow(); refreshAll() }
        findViewById<View>(R.id.btnPickTime).setOnClickListener {
            if (calType == 0) {
                android.app.DatePickerDialog(this, { _, y, m, d ->
                    year = y; month = m + 1; day = d
                    refreshTimeLine()
                }, year, month - 1, day).show()
            } else {
                showLunarPicker()
            }
        }
        findViewById<View>(R.id.btnCast).setOnClickListener { cast() }
    }

    private fun cast() {
        try {
            val intent = Intent(this, XiaoqimenResultActivity::class.java)
                .putExtra("year", year).putExtra("month", month).putExtra("day", day)
                .putExtra("hour", hour).putExtra("calType", calType)
            if (calType == 1) {
                intent.putExtra("lunarYear", lunarYear).putExtra("lunarMonth", lunarMonth)
                    .putExtra("lunarDay", lunarDay).putExtra("lunarLeap", lunarLeap)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "排盘失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showLunarPicker() {
        val years = (1900..2100).toList()
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.setPadding(dp(24), dp(20), dp(24), dp(8))

        val spYear = Spinner(this)
        val spMonth = Spinner(this)
        val spDay = Spinner(this)
        val cbLeap = CheckBox(this); cbLeap.text = "闰月"

        fun fillDay(m: Int, leap: Boolean) {
            val md = LunarCalendar.monthDays(lunarYear, m) + if (leap && LunarCalendar.leapDays(lunarYear) > 0) 0 else 0
            val maxDay = if (leap) LunarCalendar.leapDays(lunarYear) else LunarCalendar.monthDays(lunarYear, m)
            val days = (1..maxDay.coerceAtLeast(30)).toList()
            val arr = days.map { dayCn(it) }
            spDay.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, arr)
            spDay.post { spDay.setSelection((lunarDay - 1).coerceIn(0, arr.size - 1)) }
        }
        fun syncLeap(m: Int) {
            val lm = LunarCalendar.leapMonth(lunarYear)
            cbLeap.isEnabled = lm == m && lm > 0
            cbLeap.text = if (lm == m && lm > 0) "闰${MONTH_CN[(m - 1 + 12) % 12]}月" else "该年无闰月"
        }

        spYear.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, years.map { "${it}年" })
        spYear.post { spYear.setSelection((lunarYear - 1900).coerceIn(0, years.size - 1)) }
        spMonth.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, MONTH_CN.map { "${it}月" })
        spMonth.post { spMonth.setSelection((lunarMonth - 1).coerceIn(0, 11)) }
        fillDay(lunarMonth, lunarLeap)
        syncLeap(lunarMonth)
        cbLeap.isChecked = lunarLeap

        val onYearMonth = { _: AdapterView<*>, _: View?, pos: Int, _: Long ->
            lunarYear = years[spYear.selectedItemPosition.coerceAtMost(years.size - 1)]
            val m = spMonth.selectedItemPosition + 1
            syncLeap(m)
            if (!cbLeap.isEnabled) cbLeap.isChecked = false
            fillDay(m, cbLeap.isChecked)
        }
        spYear.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>, v: View?, pos: Int, id: Long) { onYearMonth(p, v, pos, id) }
            override fun onNothingSelected(p: AdapterView<*>) {}
        }
        spMonth.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>, v: View?, pos: Int, id: Long) { onYearMonth(p, v, pos, id) }
            override fun onNothingSelected(p: AdapterView<*>) {}
        }
        cbLeap.setOnCheckedChangeListener { _, checked -> fillDay(spMonth.selectedItemPosition + 1, checked) }

        val row1 = LinearLayout(this); row1.orientation = LinearLayout.HORIZONTAL
        val lp1 = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); lp1.rightMargin = dp(8)
        row1.addView(spYear, lp1)
        row1.addView(spMonth, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        wrap.addView(row1)
        val row2 = LinearLayout(this); row2.orientation = LinearLayout.HORIZONTAL
        val lp2 = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); lp2.rightMargin = dp(8)
        row2.addView(spDay, lp2)
        row2.addView(cbLeap, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        wrap.addView(row2, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })

        AlertDialog.Builder(this)
            .setTitle("选农历日期")
            .setView(wrap)
            .setPositiveButton("确定") { _, _ ->
                lunarYear = years[spYear.selectedItemPosition.coerceAtMost(years.size - 1)]
                lunarMonth = spMonth.selectedItemPosition + 1
                lunarDay = spDay.selectedItemPosition + 1
                lunarLeap = cbLeap.isChecked && cbLeap.isEnabled
                refreshTimeLine()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}