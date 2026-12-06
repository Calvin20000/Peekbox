package com.example.msginbox

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.RemoteViews

/** ホーム画面ウィジェット：新着件数＋最新3件 */
class PeekWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val views = build(ctx)
        ids.forEach { mgr.updateAppWidget(it, views) }
    }

    companion object {
        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, PeekWidget::class.java))
            if (ids.isEmpty()) return
            val views = build(ctx)
            ids.forEach { mgr.updateAppWidget(it, views) }
        }

        private fun build(ctx: Context): RemoteViews {
            val db = MessageDb.get(ctx)
            val count = db.countNew()
            val items = db.list(MessageDb.NEW, 3)
            val v = RemoteViews(ctx.packageName, R.layout.widget_peek)

            v.setTextViewText(
                R.id.w_title,
                if (count == 0) "Peekbox　新着なし" else "Peekbox　新着 ${count}件"
            )

            val rows = intArrayOf(R.id.w_row1, R.id.w_row2, R.id.w_row3)
            rows.forEachIndexed { i, id ->
                val m = items.getOrNull(i)
                if (m == null) {
                    v.setViewVisibility(id, View.GONE)
                } else {
                    v.setViewVisibility(id, View.VISIBLE)
                    v.setTextViewText(id, rowText(m))
                }
            }

            val pi = PendingIntent.getActivity(
                ctx, 1,
                Intent(ctx, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            v.setOnClickPendingIntent(R.id.w_root, pi)
            return v
        }

        private fun rowText(m: Msg): CharSequence {
            val sb = SpannableStringBuilder()
            val label = FilterEngine.label(m.app)
            sb.append(label)
            sb.setSpan(
                ForegroundColorSpan(Color.parseColor(FilterEngine.color(m.app))),
                0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            sb.setSpan(StyleSpan(Typeface.BOLD), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            val start = sb.length + 1
            sb.append(" ").append(m.sender)
            sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.append("：").append(Updates.firstLine(m.body))
            return sb
        }
    }
}
