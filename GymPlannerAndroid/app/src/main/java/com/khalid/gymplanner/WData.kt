package com.khalid.gymplanner

import android.content.Context
import org.json.JSONObject
import java.util.Calendar

data class Day(
    val n: String,
    val f: String,
    val wk: Boolean,
    val items: List<String>,
    val am: String,
    val pm: String,
    val hair: String
)

/** Reads and interprets the data the web page sends for the widgets. */
object WData {
    private const val PREF = "widget"
    private const val KEY = "data"
    private val NAMES = listOf("sun", "mon", "tue", "wed", "thu", "fri", "sat")

    class Snap(val days: List<Day>, val log: Map<String, Int>)

    fun save(ctx: Context, json: String) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, json).apply()
    }

    fun load(ctx: Context): Snap? {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null) ?: return null
        return try {
            val o = JSONObject(raw)
            val arr = o.getJSONArray("days")
            val days = (0 until arr.length()).map { i ->
                val d = arr.getJSONObject(i)
                fun joined(k: String): String {
                    val a = d.optJSONArray(k) ?: return ""
                    return (0 until a.length()).joinToString(" \u2192 ") { a.getString(it) }
                }
                val itemsArr = d.optJSONArray("items")
                val items = if (itemsArr == null) emptyList() else (0 until itemsArr.length()).map { j -> itemsArr.getString(j) }
                Day(d.optString("n"), d.optString("f"), d.optBoolean("wk"), items, joined("am"), joined("pm"), joined("hair"))
            }
            val map = HashMap<String, Int>()
            val lg = o.optJSONObject("log")
            if (lg != null) {
                val keys = lg.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = lg.optInt(k, -1)
                }
            }
            Snap(days, map)
        } catch (e: Exception) {
            null
        }
    }

    /** The plan entry whose name matches the weekday of [c] (Mon, Tue, ...). */
    fun dayFor(s: Snap, c: Calendar): Day? {
        val k = NAMES[c.get(Calendar.DAY_OF_WEEK) - 1]
        return s.days.firstOrNull { it.n.trim().lowercase().take(3) == k }
    }

    fun key(c: Calendar): String =
        "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))

    /** Current streak and best streak: done days add up, a missed or unmarked workout day resets, rest days are neutral. */
    fun streak(s: Snap): Pair<Int, Int> {
        var run = 0
        var best = 0
        for (n in 400 downTo 0) {
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, -n)
            val v = s.log[key(c)]
            if (v == 1) {
                run++
                if (run > best) best = run
            } else if (n > 0 && dayFor(s, c)?.wk == true) {
                run = 0
            }
        }
        return Pair(run, best)
    }
}
