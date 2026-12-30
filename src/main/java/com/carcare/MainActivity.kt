package com.carcare

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var items: MutableList<Item>

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        items = Store.load(this)
    }

    override fun onResume() { super.onResume(); render() }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun column() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(dp(16), dp(12), dp(16), dp(12))
    }

    private fun field(box: LinearLayout, hint: String, v: String, number: Boolean = true) = EditText(this).also {
        it.hint = hint
        it.setText(v)
        if (number) it.inputType = InputType.TYPE_CLASS_NUMBER
        box.addView(TextView(this).apply { text = hint })
        box.addView(it)
    }

    private fun EditText.num() = text.toString().toIntOrNull() ?: 0

    private fun commit() { Store.save(this, items); CarWidget.refresh(this); render() }

    private fun render() {
        val page = column()
        page.addView(Button(this).apply {
            text = "🚗 العداد: ${Store.odo(context)} كم (اضغط للتحديث)"
            textSize = 20f
            setOnClickListener { editOdo() }
        })
        val cols = if (resources.configuration.screenWidthDp >= 600) 2 else 1
        val grid = GridLayout(this).apply { columnCount = cols }
        items.forEach { item ->
            val s = Store.status(this, item)
            val row = layoutInflater.inflate(R.layout.row, grid, false)
            row.findViewById<TextView>(R.id.title).text = item.name
            row.findViewById<TextView>(R.id.value).text = s.value
            row.findViewById<TextView>(R.id.date).text = s.date
            for (id in intArrayOf(R.id.green, R.id.amber, R.id.red))
                row.findViewById<View>(id).visibility = if (id == s.color) View.VISIBLE else View.GONE
            row.findViewById<ProgressBar>(s.color).progress = s.percent
            row.setOnClickListener { edit(item) }
            val lp = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f))
            lp.width = 0
            lp.setMargins(dp(5), dp(5), dp(5), dp(5))
            grid.addView(row, lp)
        }
        page.addView(grid)
        page.addView(Button(this).apply {
            text = "+ إضافة صيانة"
            setOnClickListener { edit(Item("", 10000, 0, 0, 0)) }
        })
        setContentView(ScrollView(this).apply { setBackgroundColor(0xFF0F172A.toInt()); addView(page) })
    }

    private fun editOdo() {
        val box = column()
        val f = field(box, "قراءة العداد الحالية (كم)", Store.odo(this).toString())
        AlertDialog.Builder(this).setView(box)
            .setPositiveButton("حفظ") { _, _ -> Store.setOdo(this, f.num()); CarWidget.refresh(this); render() }
            .setNegativeButton("إلغاء", null).show()
    }

    private fun edit(item: Item) {
        val box = column()
        val name = field(box, "الاسم", item.name, false)
        val km = field(box, "المسافة حتى التبديل القادم (كم) — 0 للإلغاء", item.km.toString())
        val days = field(box, "المدة بالأيام — 0 للإلغاء", item.days.toString())
        val odo = field(box, "العداد عند التعبئة / التبديل", (if (item.date == 0L) Store.odo(this) else item.startKm).toString())
        val cal = Calendar.getInstance()
        if (item.date != 0L) cal.timeInMillis = item.date
        val pick = Button(this)
        fun label() { pick.text = "التاريخ: ${cal[Calendar.YEAR]}/${cal[Calendar.MONTH] + 1}/${cal[Calendar.DAY_OF_MONTH]}" }
        label()
        pick.setOnClickListener {
            DatePickerDialog(this, { _, y, m, d -> cal.set(y, m, d); label() },
                cal[Calendar.YEAR], cal[Calendar.MONTH], cal[Calendar.DAY_OF_MONTH]).show()
        }
        box.addView(pick)
        AlertDialog.Builder(this).setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("حفظ") { _, _ ->
                item.name = name.text.toString().ifBlank { "صيانة" }
                item.km = km.num(); item.days = days.num()
                item.startKm = odo.num(); item.date = cal.timeInMillis
                if (item.startKm > Store.odo(this)) Store.setOdo(this, item.startKm)
                if (item !in items) items.add(item)
                commit()
            }
            .setNeutralButton("حذف") { _, _ -> items.removeAll { it === item }; commit() }
            .setNegativeButton("إلغاء", null).show()
    }
}
