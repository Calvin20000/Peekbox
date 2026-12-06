package com.example.msginbox

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MsgAdapter(
    private val showReason: Boolean,
    private val onClick: (Msg) -> Unit,
    private val onLongClick: (Msg) -> Unit,
) : RecyclerView.Adapter<MsgAdapter.VH>() {

    private var items: List<Msg> = emptyList()

    fun submit(list: List<Msg>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val app: TextView = v.findViewById(R.id.app)
        val sender: TextView = v.findViewById(R.id.sender)
        val conv: TextView = v.findViewById(R.id.conv)
        val time: TextView = v.findViewById(R.id.time)
        val body: TextView = v.findViewById(R.id.body)
        val reason: TextView = v.findViewById(R.id.reason)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val m = items[position]
        val isLine = m.app == FilterEngine.LINE
        h.app.text = if (isLine) "LINE" else "Instagram"
        h.app.backgroundTintList = ColorStateList.valueOf(
            Color.parseColor(if (isLine) "#06C755" else "#E1306C")
        )
        h.sender.text = m.sender
        if (!m.conv.isNullOrBlank() && m.conv != m.sender) {
            h.conv.text = m.conv
            h.conv.visibility = View.VISIBLE
        } else {
            h.conv.visibility = View.GONE
        }
        h.time.text = formatTime(m.time)
        h.body.text = m.body
        if (showReason) {
            h.reason.text = "除外理由: ${m.reason ?: "-"}"
            h.reason.visibility = View.VISIBLE
        } else {
            h.reason.visibility = View.GONE
        }
        h.itemView.setOnClickListener { onClick(m) }
        h.itemView.setOnLongClickListener { onLongClick(m); true }
    }

    private fun formatTime(t: Long): String {
        val now = Calendar.getInstance()
        val c = Calendar.getInstance().apply { timeInMillis = t }
        val sameDay = now.get(Calendar.YEAR) == c.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR)
        return SimpleDateFormat(if (sameDay) "HH:mm" else "M/d HH:mm", Locale.JAPAN).format(Date(t))
    }
}
