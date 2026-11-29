package com.myra.ai

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class MemoryStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("myra", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveUserName(name: String) {
        prefs.edit().putString("name", name).apply()
    }

    fun getUserName(): String? = prefs.getString("name", null)

    fun saveMessage(user: String, myra: String) {
        val list = loadAllMessages().toMutableList()
        list.add(listOf(user, myra))
        if (list.size > 200) list.subList(0, list.size - 200).clear()
        prefs.edit().putString("messages", gson.toJson(list)).apply()
    }

    fun loadAllMessages(): List<Pair<String, String>> {
        val json = prefs.getString("messages", null) ?: return emptyList()
        val type = object : TypeToken<List<List<String>>>() {}.type
        return try {
            gson.fromJson<List<List<String>>>(json, type)
                .map { Pair(it[0], it[1]) }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
