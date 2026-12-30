package com.carcare

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

class CarWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = ids.forEach { m.updateAppWidget(it, build(c)) }

    companion object {
        fun refresh(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            m.getAppWidgetIds(ComponentName(c, CarWidget::class.java)).forEach { m.updateAppWidget(it, build(c)) }
        }

        private fun build(c: Context): RemoteViews {
            val root = RemoteViews(c.packageName, R.layout.widget)
            root.removeAllViews(R.id.root)
            // most urgent first
            Store.load(c).map { it to Store.status(c, it) }
                .sortedBy { if (it.first.date == 0L) 101 else it.second.percent }
                .take(4).forEach { (item, s) ->
                    val row = RemoteViews(c.packageName, R.layout.row)
                    row.setTextViewText(R.id.title, item.name)
                    row.setTextViewText(R.id.value, s.value)
                    row.setViewVisibility(R.id.date, View.GONE)
                    for (id in intArrayOf(R.id.green, R.id.amber, R.id.red))
                        row.setViewVisibility(id, if (id == s.color) View.VISIBLE else View.GONE)
                    row.setProgressBar(s.color, 100, s.percent, false)
                    root.addView(R.id.root, row)
                }
            val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            root.setOnClickPendingIntent(R.id.root, open)
            return root
        }
    }
}
