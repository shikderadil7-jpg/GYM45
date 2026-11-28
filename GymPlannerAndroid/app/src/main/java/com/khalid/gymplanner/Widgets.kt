package com.khalid.gymplanner

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import java.util.Calendar

object Col {
    val CREAM = Color.parseColor("#F1EFE8")
    val MUTE = Color.parseColor("#8D8A82")
    val RED = Color.parseColor("#E5484D")
    val GREEN = Color.parseColor("#30A46C")
}

object Widgets {
    /** Re-draws every widget that is on the home screen. */
    fun refreshAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val classes = listOf<Class<*>>(
            TodayWidget::class.java, WeekWidget::class.java, CareWidget::class.java, PlankWidget::class.java
        )
        for (cls in classes) {
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, cls))
            if (ids.isNotEmpty()) {
                val i = Intent(ctx, cls)
                i.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                ctx.sendBroadcast(i)
            }
        }
    }
}

abstract class BaseWidget : AppWidgetProvider() {

    abstract fun build(ctx: Context, snap: WData.Snap?): RemoteViews

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val snap = WData.load(ctx)
        for (id in ids) mgr.updateAppWidget(id, build(ctx, snap))
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        super.onReceive(ctx, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                val mgr = AppWidgetManager.getInstance(ctx)
                val ids = mgr.getAppWidgetIds(ComponentName(ctx, javaClass))
                if (ids.isNotEmpty()) onUpdate(ctx, mgr, ids)
            }
        }
    }

    /** Tapping a widget opens the app (optionally straight to a section such as the plank timer). */
    protected fun open(ctx: Context, code: Int, hash: String? = null): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java)
        i.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (hash != null) i.putExtra("hash", hash)
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}

/** Today's workout: focus and exercise list. */
class TodayWidget : BaseWidget() {
    override fun build(ctx: Context, snap: WData.Snap?): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_today)
        rv.setOnClickPendingIntent(R.id.root, open(ctx, 10))
        if (snap == null) {
            rv.setTextViewText(R.id.w_title, "TODAY")
            rv.setTextViewText(R.id.w_focus, "Open Gym Planner once")
            rv.setTextViewText(R.id.w_list, "Your plan will appear here.")
            return rv
        }
        val now = Calendar.getInstance()
        val day = WData.dayFor(snap, now)
        val done = snap.log[WData.key(now)] == 1
        val name = (day?.n ?: "").uppercase()
        rv.setTextViewText(R.id.w_title, "TODAY \u00b7 " + name + if (done) "  \u2713" else "")
        if (day != null && day.wk) {
            rv.setTextViewText(R.id.w_focus, day.f.ifBlank { day.n })
            val shown = day.items.take(6).joinToString("\n") { "\u2022 $it" }
            val more = day.items.size - 6
            rv.setTextViewText(R.id.w_list, if (more > 0) "$shown\n+$more more" else shown)
        } else {
            rv.setTextViewText(R.id.w_focus, "Rest day")
            rv.setTextViewText(R.id.w_list, "No exercises planned today.")
        }
        return rv
    }
}

/** Week plan: seven days with done / missed / planned dots, plus progress and streak. */
class WeekWidget : BaseWidget() {
    private val abbr = intArrayOf(R.id.wd0, R.id.wd1, R.id.wd2, R.id.wd3, R.id.wd4, R.id.wd5, R.id.wd6)
    private val dot = intArrayOf(R.id.wp0, R.id.wp1, R.id.wp2, R.id.wp3, R.id.wp4, R.id.wp5, R.id.wp6)
    private val lab = intArrayOf(R.id.wl0, R.id.wl1, R.id.wl2, R.id.wl3, R.id.wl4, R.id.wl5, R.id.wl6)
    private val shortNames = arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    override fun build(ctx: Context, snap: WData.Snap?): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_week)
        rv.setOnClickPendingIntent(R.id.root, open(ctx, 20))
        val today = Calendar.getInstance()
        val monday = Calendar.getInstance()
        monday.add(Calendar.DAY_OF_YEAR, -((monday.get(Calendar.DAY_OF_WEEK) + 5) % 7))
        var planned = 0
        var done = 0
        for (i in 0..6) {
            val d = monday.clone() as Calendar
            d.add(Calendar.DAY_OF_YEAR, i)
            val day = if (snap == null) null else WData.dayFor(snap, d)
            val wk = day != null && day.wk
            val v = snap?.log?.get(WData.key(d))
            if (wk) planned++
            if (v == 1) done++
            val isToday = WData.key(d) == WData.key(today)
            rv.setTextViewText(abbr[i], day?.n?.trim()?.take(3) ?: shortNames[i])
            rv.setTextColor(abbr[i], if (isToday) Col.RED else Col.CREAM)
            val symbol: String
            val color: Int
            if (v == 1) {
                symbol = "\u25cf"; color = Col.GREEN
            } else if (v == 0) {
                symbol = "\u25cf"; color = Col.RED
            } else if (wk) {
                symbol = "\u25cb"; color = Col.CREAM
            } else {
                symbol = "\u00b7"; color = Col.MUTE
            }
            rv.setTextViewText(dot[i], symbol)
            rv.setTextColor(dot[i], color)
            val label = when {
                day == null -> "\u2014"
                wk -> day.f.trim().split(Regex("[\\s,:(\\-\u2013\u2014]+")).firstOrNull().orEmpty().take(6)
                else -> "Rest"
            }
            rv.setTextViewText(lab[i], label)
        }
        val st = if (snap == null) Pair(0, 0) else WData.streak(snap)
        rv.setTextViewText(R.id.w_prog, "$done / $planned workouts  \u00b7  Streak ${st.first}  \u00b7  Best ${st.second}")
        return rv
    }
}

/** Today's skin and hair care routine. */
class CareWidget : BaseWidget() {
    override fun build(ctx: Context, snap: WData.Snap?): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_care)
        rv.setOnClickPendingIntent(R.id.root, open(ctx, 30, "care"))
        val day = if (snap == null) null else WData.dayFor(snap, Calendar.getInstance())
        fun line(s: String?): String = if (s.isNullOrBlank()) "\u2014" else s
        rv.setTextViewText(R.id.c_am, line(day?.am))
        rv.setTextViewText(R.id.c_pm, line(day?.pm))
        rv.setTextViewText(R.id.c_hair, line(day?.hair))
        return rv
    }
}

/** One tap opens the plank timer. */
class PlankWidget : BaseWidget() {
    override fun build(ctx: Context, snap: WData.Snap?): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_plank)
        rv.setOnClickPendingIntent(R.id.root, open(ctx, 40, "plank"))
        return rv
    }
}
