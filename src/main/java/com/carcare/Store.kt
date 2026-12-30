package com.carcare

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Item(var name: String, var km: Int, var days: Int, var startKm: Int, var date: Long)
data class Status(val percent: Int, val value: String, val date: String, val color: Int)

object Store {
    private fun prefs(c: Context) = c.getSharedPreferences("car", Context.MODE_PRIVATE)
    fun odo(c: Context) = prefs(c).getInt("odo", 0)
    fun setOdo(c: Context, v: Int) = prefs(c).edit().putInt("odo", v).apply()

    fun load(c: Context): MutableList<Item> {
        val s = prefs(c).getString("items", null) ?: return defaults()
        val a = JSONArray(s)
        return MutableList(a.length()) {
            val o = a.getJSONObject(it)
            Item(o.getString("n"), o.getInt("k"), o.getInt("d"), o.getInt("s"), o.getLong("t"))
        }
    }

    fun save(c: Context, list: List<Item>) {
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().put("n", it.name).put("k", it.km).put("d", it.days).put("s", it.startKm).put("t", it.date))
        }
        prefs(c).edit().putString("items", a.toString()).apply()
    }

    // date = 0 means not recorded yet
    private fun defaults() = mutableListOf(
        Item("⛽ البنزين", 450, 0, 0, 0),
        Item("🛢️ زيت المحرك", 5000, 180, 0, 0),
        Item("⚙️ سير التايمنك", 60000, 1460, 0, 0),
        Item("🛞 الإطارات", 50000, 1460, 0, 0),
        Item("🔋 البطارية", 0, 730, 0, 0))

    fun status(c: Context, i: Item): Status {
        if (i.date == 0L) return Status(0, "اضغط لتسجيل آخر تبديل", "", R.id.amber)
        val parts = mutableListOf<String>()
        var left = 1f
        if (i.km > 0) {
            val r = i.startKm + i.km - odo(c)
            left = minOf(left, r.toFloat() / i.km)
            parts.add(if (r > 0) "باقي $r كم" else "متأخر ${-r} كم")
        }
        if (i.days > 0) {
            val r = i.days - ((System.currentTimeMillis() - i.date) / 86400000L).toInt()
            left = minOf(left, r.toFloat() / i.days)
            parts.add(if (r > 0) "باقي $r يوم" else "متأخر ${-r} يوم")
        }
        val p = (left * 100).toInt().coerceIn(0, 100)
        val color = if (p > 40) R.id.green else if (p > 15) R.id.amber else R.id.red
        val d = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(i.date))
        return Status(p, parts.joinToString(" • "), "آخر مرة: $d عند ${i.startKm} كم", color)
    }
}
