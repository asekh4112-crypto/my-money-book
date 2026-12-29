package com.moneybook

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Txn(val id: String, val credit: Boolean, val amount: Double, val who: String, val time: Long)

object Store {
    private const val FILE = "txns"
    private const val KEY = "list"

    fun all(c: Context): List<Txn> {
        val s = c.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val a = JSONArray(s)
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Txn(o.getString("id"), o.getBoolean("credit"), o.getDouble("amount"), o.getString("who"), o.getLong("time"))
        }
    }

    @Synchronized
    fun add(c: Context, t: Txn) {
        val list = all(c)
        if (list.any { it.id == t.id }) return
        val a = JSONArray()
        (list + t).forEach {
            a.put(JSONObject().put("id", it.id).put("credit", it.credit).put("amount", it.amount).put("who", it.who).put("time", it.time))
        }
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, a.toString()).apply()
    }

    fun clear(c: Context) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
