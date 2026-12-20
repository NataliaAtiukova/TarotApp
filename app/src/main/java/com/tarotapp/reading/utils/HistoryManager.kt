package com.tarotapp.reading.utils

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tarotapp.reading.data.DeckCard
import com.tarotapp.reading.data.TarotDeck

data class TarotSpread(
    val cards: List<String>,
    val date: String,
    val deckId: String? = null,
    val cardIds: List<String>? = null
)

object HistoryManager {
    private const val PREFS_NAME = "tarot_history"
    private const val KEY_HISTORY = "tarot_spreads"
    private val gson = Gson()
    private val listType = object : TypeToken<List<TarotSpread>>() {}.type

    @Synchronized
    fun saveTarotSpread(context: Context, cards: List<DeckCard>, date: String, deck: TarotDeck) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val spread = TarotSpread(cards.map { it.meaning.name }, date, deck.id, cards.map { it.id })
        prefs.edit().putString(KEY_HISTORY, gson.toJson(loadHistory(context) + spread)).apply()
    }

    fun loadHistory(context: Context): List<TarotSpread> {
        val json = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_HISTORY, "[]")
        return try {
            gson.fromJson(json, listType) ?: emptyList()
        } catch (_: com.google.gson.JsonParseException) {
            emptyList()
        }
    }
}
