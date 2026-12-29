package com.moneybook

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val green = Color.parseColor("#13794A")
    private val red = Color.parseColor("#B3362F")
    private val ink = Color.parseColor("#14302A")
    private val grey = Color.parseColor("#5B736C")
    private var month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ask()
    }

    override fun onResume() {
        super.onResume()
        draw()
    }

    private fun ask() {
        val need = listOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
            .filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (need.isNotEmpty()) ActivityCompat.requestPermissions(this, need.toTypedArray(), 1)
    }

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(null, Typeface.BOLD)
    }

    private fun money(v: Double) = "₹" + String.format(Locale("en", "IN"), "%,.2f", v)

    private fun pair(left: String, right: String, a: Double, b: Double): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun cell(label: String, value: Double, color: Int) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            addView(text(label, 13f, grey))
            addView(text(money(value), 22f, color, true))
        }
        row.addView(cell(left, a, green), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(cell(right, b, red), LinearLayout.LayoutParams(0, -2, 1f))
        return row
    }

    private fun draw() {
        val all = Store.all(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }
        root.addView(text("My Money Book", 22f, ink, true))

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        val today = sdf.format(Date())
        val todays = all.filter { sdf.format(Date(it.time)) == today }
        root.addView(text("Today", 16f, ink, true).apply { setPadding(0, dp(16), 0, 0) })
        root.addView(pair("Credit (money in)", "Debit (money out)",
            todays.filter { it.credit }.sumOf { it.amount }, todays.filter { !it.credit }.sumOf { it.amount }))

        val key = SimpleDateFormat("yyyy-MM", Locale.ENGLISH)
        val thisMonth = all.filter { key.format(Date(it.time)) == key.format(month.time) }
        val nav = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(16), 0, 0) }
        nav.addView(text("‹", 28f, ink, true).apply {
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener { month.add(Calendar.MONTH, -1); draw() }
        })
        nav.addView(text(SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(month.time), 16f, ink, true))
        nav.addView(text("›", 28f, ink, true).apply {
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener { month.add(Calendar.MONTH, 1); draw() }
        })
        root.addView(nav)
        root.addView(pair("Month credit", "Month debit",
            thisMonth.filter { it.credit }.sumOf { it.amount }, thisMonth.filter { !it.credit }.sumOf { it.amount }))

        root.addView(text("Day by day", 16f, ink, true).apply { setPadding(0, dp(16), 0, dp(4)) })
        val days = thisMonth.groupBy { sdf.format(Date(it.time)) }.toSortedMap(reverseOrder())
        if (days.isEmpty()) root.addView(text("No transactions this month yet.", 14f, grey))
        for ((day, list) in days) {
            root.addView(text(day, 14f, ink, true).apply { setPadding(0, dp(10), 0, 0) })
            for (t in list.sortedByDescending { it.time }) {
                val c = if (t.credit) green else red
                root.addView(text((if (t.credit) "Credited  " else "Debited  ") + money(t.amount), 15f, c, true))
                root.addView(text(t.who, 12f, grey))
            }
        }

        root.addView(text("Profile settings", 14f, grey).apply {
            setPadding(0, dp(28), 0, dp(8))
            setOnClickListener { settings() }
        })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#EEF4F1"))
            addView(root)
        })
    }

    private fun settings() {
        AlertDialog.Builder(this)
            .setTitle("Profile settings")
            .setMessage("Delete all transactions saved on this phone?")
            .setPositiveButton("Delete all data") { _, _ -> Store.clear(this); draw() }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
