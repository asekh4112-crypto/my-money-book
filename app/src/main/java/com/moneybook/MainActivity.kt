
        package com.moneybook

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Spinner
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

    private data class Entry(val time: Long, val credit: Boolean, val amount: Double, val who: String, val manual: Boolean)

    private val green = Color.parseColor("#13794A")
    private val red = Color.parseColor("#B3362F")
    private val ink = Color.parseColor("#14302A")
    private val grey = Color.parseColor("#5B736C")
    private val yellow = Color.parseColor("#F5B329")
    private val cats = arrayOf("Food", "Bills", "Shopping", "Other")
    private val catColors = arrayOf("#13794A", "#2F6FC0", "#D68A0C", "#6B5B95")
    private val tabs = arrayOf("Home", "History", "Reports", "Profile")
    private var tab = 0
    private var month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }

    private val prefs by lazy { getSharedPreferences("extra", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        val need = listOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
            .filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (need.isNotEmpty()) ActivityCompat.requestPermissions(this, need.toTypedArray(), 1)
    }

    override fun onResume() {
        super.onResume()
        draw()
    }

    // ---------- data ----------

    private fun manualSet(): Set<String> = prefs.getStringSet("manual", emptySet()) ?: emptySet()

    private fun entries(): List<Entry> {
        val sms = Store.all(this).map { Entry(it.time, it.credit, it.amount, it.who, false) }
        val mine = manualSet().map {
            val p = it.split("|", limit = 4)
            Entry(p[0].toLong(), p[1].toBoolean(), p[2].toDouble(), p[3], true)
        }
        return (sms + mine).sortedByDescending { it.time }
    }

    private fun line(e: Entry) = "${e.time}|${e.credit}|${e.amount}|${e.who}"
    private fun catKey(e: Entry) = "cat_${e.time}_${e.amount}_${e.credit}"
    private fun catOf(e: Entry) = prefs.getString(catKey(e), "Other") ?: "Other"

    // ---------- view helpers ----------

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    private fun money(v: Double) = "₹" + String.format(Locale("en", "IN"), "%,.2f", v)

    private fun fmt(pattern: String, time: Long) = SimpleDateFormat(pattern, Locale.ENGLISH).format(Date(time))

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(null, Typeface.BOLD)
    }

    private fun round(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(14).toFloat()
    }

    private fun card(color: Int = Color.WHITE) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = round(color)
        setPadding(dp(16), dp(12), dp(16), dp(12))
    }

    private fun gap(top: Int = 12) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }

    // ---------- screens ----------

    private fun draw() {
        val all = entries()
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        if (tab == 0) {
            val logo = android.widget.ImageView(this)
            logo.setImageResource(R.drawable.logo)
            head.addView(logo, LinearLayout.LayoutParams(dp(40), dp(40)).apply { rightMargin = dp(10) })
        }
        head.addView(text(if (tab == 0) "My Money Book" else tabs[tab], 22f, ink, true))
        body.addView(head)
        val shown = all.filter { fmt("yyyy-MM", it.time) == fmt("yyyy-MM", month.timeInMillis) }
        when (tab) {
            0 -> home(body, all)
            1 -> history(body, shown)
            2 -> reports(body, shown)
            else -> profile(body)
        }

        val nav = LinearLayout(this).apply { setBackgroundColor(Color.WHITE) }
        tabs.forEachIndexed { i, name ->
            val item = text(name, 14f, if (i == tab) green else grey, true)
            item.gravity = Gravity.CENTER
            item.setPadding(0, dp(18), 0, dp(18))
            item.setOnClickListener { tab = i; draw() }
            nav.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F3F6F5"))
        }
        val scroll = ScrollView(this)
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(nav)
        setContentView(root)
    }

    private fun home(body: LinearLayout, all: List<Entry>) {
        val now = fmt("yyyy-MM", System.currentTimeMillis())
        val list = all.filter { fmt("yyyy-MM", it.time) == now }
        val inn = list.filter { it.credit }.sumOf { it.amount }
        val out = list.filter { !it.credit }.sumOf { it.amount }

        val top = card(green)
        top.addView(text("This month balance", 14f, Color.WHITE))
        top.addView(text(money(inn - out), 32f, Color.WHITE, true))
        body.addView(top, gap(16))

        val row = LinearLayout(this)
        fun cell(label: String, v: Double, color: Int, left: Int) {
            val c = card()
            c.addView(text(label, 13f, grey))
            c.addView(text(money(v), 18f, color, true))
            row.addView(c, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(left) })
        }
        cell("Money in", inn, green, 0)
        cell("Money out", out, red, 12)
        body.addView(row, gap())

        val add = text("+ Add entry", 16f, ink, true)
        add.gravity = Gravity.CENTER
        add.background = round(yellow)
        add.setPadding(0, dp(16), 0, dp(16))
        add.setOnClickListener { addEntry() }
        body.addView(add, gap())

        body.addView(text("Recent", 17f, ink, true), gap(16))
        if (all.isEmpty()) body.addView(text("No transactions yet.", 14f, grey), gap(8))
        all.take(5).forEach { body.addView(entryView(it), gap(8)) }
    }

    private fun entryView(e: Entry): View {
        val c = card()
        c.addView(text((if (e.credit) "+" else "−") + money(e.amount), 16f, if (e.credit) green else red, true))
        c.addView(text(e.who, 14f, ink))
        val kind = if (e.manual) "Added by you" else "Bank SMS"
        val cat = if (e.credit) "" else " · " + catOf(e)
        c.addView(text(fmt("dd MMM, hh:mm a", e.time) + " · " + kind + cat, 12f, grey))
        c.setOnClickListener { if (!e.credit) pickCategory(e) }
        c.setOnLongClickListener {
            if (e.manual) confirmDelete(e)
            true
        }
        return c
    }

    private fun monthBar(body: LinearLayout) {
        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        fun arrow(s: String, step: Int) = text(s, 30f, ink, true).apply {
            setPadding(dp(16), 0, dp(16), 0)
            setOnClickListener { month.add(Calendar.MONTH, step); draw() }
        }
        bar.addView(arrow("‹", -1))
        bar.addView(text(fmt("MMMM yyyy", month.timeInMillis), 16f, ink, true))
        bar.addView(arrow("›", 1))
        body.addView(bar, gap())
    }

    private fun history(body: LinearLayout, list: List<Entry>) {
        monthBar(body)
        if (list.isEmpty()) body.addView(text("No transactions this month.", 14f, grey), gap())
        list.groupBy { fmt("dd MMM yyyy", it.time) }.forEach { (day, items) ->
            val spent = items.filter { !it.credit }.sumOf { it.amount }
            body.addView(text("$day  ·  spent ${money(spent)}", 14f, ink, true), gap(16))
            items.forEach { body.addView(entryView(it), gap(8)) }
        }
    }

    private fun reports(body: LinearLayout, list: List<Entry>) {
        monthBar(body)
        val spends = list.filter { !it.credit }
        val total = spends.sumOf { it.amount }

        val top = card()
        top.addView(text("Total spent", 13f, grey))
        top.addView(text(money(total), 28f, ink, true))
        body.addView(top, gap())

        val box = card()
        cats.forEachIndexed { i, name ->
            val sum = spends.filter { catOf(it) == name }.sumOf { it.amount }
            val part = if (total > 0) (sum / total).toFloat() else 0f
            box.addView(text("$name   ${money(sum)}", 14f, ink), gap(8))
            val track = LinearLayout(this).apply { background = round(Color.parseColor("#E0EAE7")) }
            val fill = View(this).apply { background = round(Color.parseColor(catColors[i])) }
            track.addView(fill, LinearLayout.LayoutParams(0, dp(10), part))
            track.addView(View(this), LinearLayout.LayoutParams(0, dp(10), 1f - part))
            box.addView(track, gap(4))
        }
        body.addView(box, gap())
    }

    private fun profile(body: LinearLayout) {
        val c = card()
        c.addView(text("Delete all data", 16f, red, true))
        c.setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage("Delete all transactions saved on this phone?")
                .setPositiveButton("Delete") { _, _ ->
                    Store.clear(this)
                    prefs.edit().clear().apply()
                    draw()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        body.addView(c, gap(16))
    }

    // ---------- dialogs ----------

    private fun pickCategory(e: Entry) {
        AlertDialog.Builder(this)
            .setTitle("Category")
            .setItems(cats) { _, i ->
                prefs.edit().putString(catKey(e), cats[i]).apply()
                draw()
            }
            .show()
    }

    private fun confirmDelete(e: Entry) {
        AlertDialog.Builder(this)
            .setMessage("Delete this entry?")
            .setPositiveButton("Delete") { _, _ ->
                prefs.edit().putStringSet("manual", manualSet() - line(e)).remove(catKey(e)).apply()
                draw()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addEntry() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val amount = EditText(this).apply {
            hint = "Amount"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val who = EditText(this).apply { hint = "Name / note" }
        val group = RadioGroup(this).apply { orientation = LinearLayout.HORIZONTAL }
        val outButton = RadioButton(this).apply { text = "Money out"; id = View.generateViewId() }
        val inButton = RadioButton(this).apply { text = "Money in"; id = View.generateViewId() }
        group.addView(outButton)
        group.addView(inButton)
        group.check(outButton.id)
        val category = Spinner(this)
        category.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, cats)
        form.addView(amount)
        form.addView(who)
        form.addView(group)
        form.addView(category)

        AlertDialog.Builder(this)
            .setTitle("Add entry")
            .setView(form)
            .setPositiveButton("Save") { _, _ ->
                val value = amount.text.toString().toDoubleOrNull()
                if (value != null && value > 0) {
                    val name = who.text.toString().trim().ifEmpty { "No name" }
                    val e = Entry(System.currentTimeMillis(), inButton.isChecked, value, name, true)
                    prefs.edit()
                        .putStringSet("manual", manualSet() + line(e))
                        .putString(catKey(e), category.selectedItem.toString())
                        .apply()
                    month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
                    draw()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
