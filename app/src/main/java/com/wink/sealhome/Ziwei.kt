package com.wink.sealhome

import com.wink.sealhome.util.LunarCalendar
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 紫微斗数排盘引擎（离线自研，流派口径照文墨天机默认设置：斗数全书派）。
 * 十四主星 + 六吉（左右昌曲魁钺）+ 六煞（羊陀火铃空劫）+ 禄存 + 天马 + 四化 + 命主身主 + 命身宫。
 */
object Ziwei {

    val GAN = arrayOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    val ZHI = arrayOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")

    // 命宫定位后十二宫名，命宫起逆布
    val GONG_NAMES = arrayOf("命宫", "兄弟", "夫妻", "子女", "财帛", "疾厄", "迁移", "交友", "官禄", "田宅", "福德", "父母")

    // 命主（年支）
    private val MING_ZHU = mapOf(
        "子" to "贪狼", "丑" to "禄存", "亥" to "禄存", "寅" to "禄存", "戌" to "禄存",
        "卯" to "文曲", "酉" to "文曲", "巳" to "武曲", "未" to "武曲",
        "辰" to "廉贞", "申" to "廉贞", "午" to "破军"
    )

    // 身主（年支）
    private val SHEN_ZHU = mapOf(
        "子" to "火星", "午" to "铃星", "丑" to "天相", "未" to "天相",
        "寅" to "天梁", "申" to "天梁", "卯" to "天同", "酉" to "天同",
        "辰" to "文昌", "戌" to "文昌", "巳" to "天机", "亥" to "天机"
    )

    /** 紫微星定位表（《紫微斗数全书》安星速查表，5局×30日） */
    private val ZIWEI_TABLE = mapOf(
        2 to arrayOf("丑","寅","寅","卯","卯","辰","辰","巳","巳","午","午","未","未","申","申","酉","酉","戌","戌","亥","亥","子","子","丑","丑","寅","寅","卯","卯","辰"),
        3 to arrayOf("辰","丑","寅","巳","寅","卯","午","卯","辰","未","辰","巳","申","巳","午","酉","午","未","戌","未","申","亥","申","酉","子","酉","戌","丑","戌","亥"),
        4 to arrayOf("亥","辰","丑","寅","子","巳","寅","卯","丑","午","卯","辰","寅","未","辰","巳","卯","申","巳","午","辰","酉","午","未","巳","戌","未","申","午","亥"),
        5 to arrayOf("午","亥","辰","丑","寅","未","子","巳","寅","卯","申","丑","午","卯","辰","酉","寅","未","辰","巳","戌","卯","申","巳","午","亥","辰","酉","午","未"),
        6 to arrayOf("酉","午","亥","辰","丑","寅","戌","未","子","巳","寅","卯","亥","申","丑","午","卯","辰","子","酉","寅","未","辰","巳","丑","戌","卯","申","巳","午")
    )

    data class Star(val name: String, val kind: String, val hua: String = "") // kind: 主/吉/煞

    data class Palace(
        val zhi: String,
        var gongName: String,
        var isBody: Boolean,
        val ganzhi: String,
        val stars: MutableList<Star> = mutableListOf()
    )

    data class Result(
        val yearGZ: String, val monthGZ: String, val dayGZ: String, val hourGZ: String,
        val lunarMonth: Int, val lunarDay: Int, val leap: Boolean,
        val hourZhi: String,
        val mingGong: Int, val shenGong: Int,
        val juShu: Int, val juName: String,
        val mingZhu: String, val shenZhu: String,
        val palaces: List<Palace>
    )

    /** 阳历输入 */
    fun paipan(date: LocalDate, hour: Int, female: Boolean): Result {
        val lunar = LunarCalendar.fromDateTime(date.atTime(hour, 0))
        return build(lunar.year, lunar.month, lunar.day, lunar.isLeap, hour, female, date)
    }

    /** 阴历输入 */
    fun paipanLunar(lunarYear: Int, lunarMonth: Int, lunarDay: Int, leap: Boolean, hour: Int, female: Boolean): Result {
        val solar = Jinkoujue.lunarToSolar(lunarMonth, lunarDay, leap, lunarYear) ?: LocalDate.now()
        return build(lunarYear, lunarMonth, lunarDay, leap, hour, female, solar)
    }

    private fun build(lunarYear: Int, lm: Int, ld: Int, leap: Boolean, hour: Int, female: Boolean, solar: LocalDate): Result {
        val hIdx = ((hour + 1) / 2) % 12
        val hZhi = ZHI[hIdx]
        val m = lm
        val d = ld

        // ---- 命宫/身宫：寅起正月顺数生月，逆数生时=命宫，顺数生时=身宫 ----
        val yueGong = (2 + (m - 1)) % 12
        val ming = ((yueGong - hIdx) % 12 + 12) % 12
        val shen = (yueGong + hIdx) % 12

        // ---- 年干支 ----
        val yearGzIdx = ((lunarYear - 4) % 60 + 60) % 60
        val yearGan = GAN[yearGzIdx % 10]
        val yearZhi = ZHI[yearGzIdx % 12]

        // ---- 宫干支（五虎遁，寅宫起）----
        val WH = mapOf("甲" to "丙", "己" to "丙", "乙" to "戊", "庚" to "戊", "丙" to "庚", "辛" to "庚", "丁" to "壬", "壬" to "壬", "戊" to "甲", "癸" to "甲")
        val mStart = com.wink.sealhome.engine.Jinkoujue.GAN.indexOf(WH[yearGan] ?: "丙")
        val pal = Array(12) { i ->
            val gan = com.wink.sealhome.engine.Jinkoujue.GAN[(mStart + ((i - 2 + 12) % 12)) % 10]
            Palace(ZHI[i], "", false, gan + ZHI[i])
        }

        // ---- 五行局：命宫干支纳音 ----
        val g = com.wink.sealhome.engine.Jinkoujue.GAN.indexOf(pal[ming].ganzhi[0].toString())
        val z = ZHI.indexOf(pal[ming].ganzhi[1].toString())
        var gz60 = 0
        for (k in 0 until 60) if (k % 10 == g && k % 12 == z) { gz60 = k; break }
        val NAYIN = arrayOf(
            "海中金", "炉中火", "大林木", "路旁土", "剑锋金", "山头火", "涧下水", "城头土", "白蜡金", "杨柳木",
            "泉中水", "屋上土", "霹雳火", "松柏木", "长流水", "砂石金", "山下火", "平地木", "壁上土", "金箔金",
            "覆灯火", "天河水", "大驿土", "钗钏金", "桑柘木", "大溪水", "沙中土", "天上火", "石榴木", "大海水"
        )
        val ny = NAYIN[gz60 / 2]
        val juShu = mapOf("水" to 2, "木" to 3, "金" to 4, "土" to 5, "火" to 6)[ny.takeLast(1)] ?: 2
        val juName = "${ny.takeLast(1)}${listOf("", "", "二", "三", "四", "五", "六")[juShu]}局"

        // ---- 紫微 + 十四主星 ----
        val ziwei = ZHI.indexOf(ziweiPos(juShu, d))
        put(pal, ziwei, Star("紫微", "主"))
        put(pal, ziwei + 1, Star("天机", "主"))
        put(pal, ziwei + 3, Star("太阳", "主"))
        put(pal, ziwei + 4, Star("武曲", "主"))
        put(pal, ziwei + 5, Star("天同", "主"))
        put(pal, ziwei + 8, Star("廉贞", "主"))
        val fuIdx = ((4 - ziwei) % 12 + 12) % 12   // 天府与紫微以寅申轴对称（丑卯/未酉/午戌/子辰/巳亥/寅申同）
        put(pal, fuIdx, Star("天府", "主"))
        put(pal, fuIdx + 1, Star("太阴", "主"))
        put(pal, fuIdx + 2, Star("贪狼", "主"))
        put(pal, fuIdx + 3, Star("巨门", "主"))
        put(pal, fuIdx + 4, Star("天相", "主"))
        put(pal, fuIdx + 5, Star("天梁", "主"))
        put(pal, fuIdx + 6, Star("七杀", "主"))
        put(pal, fuIdx + 10, Star("破军", "主"))

        // ---- 年干系 ----
        val luCun = mapOf("甲" to "寅", "乙" to "卯", "丙" to "巳", "丁" to "午", "戊" to "巳", "己" to "午", "庚" to "申", "辛" to "酉", "壬" to "亥", "癸" to "子")[yearGan]!!
        put(pal, ZHI.indexOf(luCun), Star("禄存", "吉"))
        put(pal, ZHI.indexOf(luCun) + 1, Star("擎羊", "煞"))
        put(pal, ZHI.indexOf(luCun) + 11, Star("陀罗", "煞"))
        // 魁钺（全书歌诀：甲戊庚丑未 乙己子申 辛年午寅 壬癸卯巳 丙丁亥酉）
        val kui = mapOf("甲" to "丑", "乙" to "子", "丙" to "亥", "丁" to "亥", "戊" to "丑", "己" to "子", "庚" to "丑", "辛" to "午", "壬" to "卯", "癸" to "卯")[yearGan]!!
        val yue = mapOf("甲" to "未", "乙" to "申", "丙" to "酉", "丁" to "酉", "戊" to "未", "己" to "申", "庚" to "未", "辛" to "子", "壬" to "巳", "癸" to "巳")[yearGan]!!
        put(pal, ZHI.indexOf(kui), Star("天魁", "吉"))
        put(pal, ZHI.indexOf(yue), Star("天钺", "吉"))

        // ---- 时/月系 ----
        put(pal, 10 - hIdx, Star("文昌", "吉"))            // 戌起逆数生时
        put(pal, 4 + hIdx, Star("文曲", "吉"))             // 辰起顺数生时
        put(pal, 4 + (m - 1), Star("左辅", "吉"))          // 辰起顺数生月
        put(pal, 10 - (m - 1), Star("右弼", "吉"))         // 戌起逆数生月
        put(pal, 11 - hIdx, Star("地空", "煞"))            // 亥起逆数生时
        put(pal, 11 + hIdx, Star("地劫", "煞"))            // 亥起顺数生时
        // 天马：寅午戌申、申子辰寅、巳酉丑亥、亥卯未巳，顺数生月
        val maStart = when {
            yearZhi in listOf("寅", "午", "戌") -> 8
            yearZhi in listOf("申", "子", "辰") -> 2
            yearZhi in listOf("巳", "酉", "丑") -> 11
            else -> 5
        }
        put(pal, maStart + (m - 1), Star("天马", "吉"))
        // 火铃（生年支定子时起点，顺数生时）：申子辰寅戌、寅午戌丑卯、巳酉丑卯戌、亥卯未酉戌
        val huoStart = when {
            yearZhi in listOf("寅", "午", "戌") -> 1
            yearZhi in listOf("申", "子", "辰") -> 2
            yearZhi in listOf("巳", "酉", "丑") -> 3
            else -> 9
        }
        val lingStart = when {
            yearZhi in listOf("寅", "午", "戌") -> 3
            yearZhi in listOf("亥", "卯", "未") -> 9
            else -> 10
        }
        put(pal, huoStart + hIdx, Star("火星", "煞"))
        put(pal, lingStart + hIdx, Star("铃星", "煞"))

        // ---- 四化（年干，南派）----
        val huaMap = mapOf(
            "甲" to mapOf("廉贞" to "禄", "破军" to "权", "武曲" to "科", "太阳" to "忌"),
            "乙" to mapOf("天机" to "禄", "天梁" to "权", "紫微" to "科", "太阴" to "忌"),
            "丙" to mapOf("天同" to "禄", "天机" to "权", "文昌" to "科", "廉贞" to "忌"),
            "丁" to mapOf("太阴" to "禄", "天同" to "权", "天机" to "科", "巨门" to "忌"),
            "戊" to mapOf("贪狼" to "禄", "太阴" to "权", "右弼" to "科", "天机" to "忌"),
            "己" to mapOf("武曲" to "禄", "贪狼" to "权", "天梁" to "科", "文曲" to "忌"),
            "庚" to mapOf("太阳" to "禄", "武曲" to "权", "太阴" to "科", "天同" to "忌"),
            "辛" to mapOf("巨门" to "禄", "太阳" to "权", "文曲" to "科", "文昌" to "忌"),
            "壬" to mapOf("天梁" to "禄", "紫微" to "权", "左辅" to "科", "武曲" to "忌"),
            "癸" to mapOf("破军" to "禄", "巨门" to "权", "太阴" to "科", "贪狼" to "忌")
        )[yearGan] ?: emptyMap()
        if (huaMap.isNotEmpty()) {
            for (p in pal) {
                for (i in p.stars.indices) {
                    val h = huaMap[p.stars[i].name]
                    if (h != null) p.stars[i] = p.stars[i].copy(hua = h)
                }
            }
        }

        // ---- 宫名 + 身宫 ----
        for (i in 0 until 12) {
            pal[i].gongName = GONG_NAMES[((i - ming) % 12 + 12) % 12]
            if (i == shen) pal[i].isBody = true
        }

        // ---- 四柱 ----
        val dayIdx = ChronoUnit.DAYS.between(LocalDate.of(2000, 1, 7), solar).toInt()
        val dayGZ = gz(dayIdx)
        val dayGanIdx = ((dayIdx % 10) + 10) % 10
        val shiStart = (dayGanIdx % 5) * 2
        val hourGZ = com.wink.sealhome.engine.Jinkoujue.GAN[(shiStart + hIdx) % 10] + hZhi
        val yearGZ = gz(yearGzIdx)
        val mb = ZHI[(2 + (m - 1)) % 12]
        val monthGZ = com.wink.sealhome.engine.Jinkoujue.GAN[(mStart + ((ZHI.indexOf(mb) - 2 + 12) % 12)) % 10] + mb

        return Result(yearGZ, monthGZ, dayGZ, hourGZ, lm, ld, leap, hZhi,
            ming, shen, juShu, juName, MING_ZHU[yearZhi] ?: "", SHEN_ZHU[yearZhi] ?: "", pal.toList())
    }

    private fun gz(i: Int): String = GAN[((i % 10) + 10) % 10] + ZHI[((i % 12) + 12) % 12]

    private fun put(pal: Array<Palace>, idx: Int, s: Star) {
        pal[((idx % 12) + 12) % 12].stars.add(s)
    }

    /** 紫微星定位：五行局 ju + 农历生日 d → 地支（查全书安星表） */
    private fun ziweiPos(ju: Int, d: Int): String {
        val row = ZIWEI_TABLE[ju] ?: ZIWEI_TABLE[2]!!
        return row[(d - 1).coerceIn(0, 29)]
    }
}
