package com.tarotapp.reading.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.tarotapp.reading.R
import com.tarotapp.reading.TarotCard
import com.tarotapp.reading.getTarotCardsForLanguage
import com.tarotapp.reading.tarotCards

enum class TarotDeck(
    val id: String,
    @StringRes val title: Int,
    @StringRes val summary: Int,
    val art: String,
    val accent: Color,
    val shade: Color,
    val symbol: String
) {
    CLASSIC("classic", R.string.deck_classic, R.string.deck_classic_summary, "cards/17.jpg",
        Color(0xFFE1C38B), Color(0xFF272033), "✧"),
    SHADOW("shadow", R.string.deck_shadow, R.string.deck_shadow_summary, "decks/shadow_0.webp",
        Color(0xFFEDB487), Color(0xFF301D26), "☾"),
    BOND("bond", R.string.deck_bond, R.string.deck_bond_summary, "decks/bond_0.webp",
        Color(0xFFF2A7B9), Color(0xFF3B203A), "❦"),
    ORACLE("oracle", R.string.deck_oracle, R.string.deck_oracle_summary, "decks/oracle_0.webp",
        Color(0xFFB5C9FF), Color(0xFF1E2948), "◈");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id } ?: CLASSIC

        private const val PREFS = "tarot_decks"
        private const val SELECTED = "selected"

        fun selected(context: Context): TarotDeck =
            fromId(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(SELECTED, null))
    }

    fun select(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(SELECTED, id).apply()
    }
}

data class DeckCard(val id: String, val meaning: TarotCard, val number: String, val symbol: String)

private const val MAJOR_COUNT = 22
private const val SUIT_COUNT = 14
private val tarotSymbols = listOf("☉", "✧", "☽", "❀", "♜", "✥", "❦", "➶", "♎", "✶", "☸",
    "♌", "◇", "†", "≈", "♄", "ϟ", "✦", "☾", "☀", "♧", "◎")
private val suitSymbols = listOf("✦", "≈", "◇", "⊙")
private val ranks = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "P", "N", "Q", "K")
private val oracleSymbols = listOf("●", "☽", "◐", "○", "◑", "☾", "◉", "✧", "♧", "≈", "◈", "ϟ",
    "◇", "✦", "∞", "⌂", "♜", "❀", "⌁", "◎", "❦", "➶", "⊙", "✶")

private fun Context.deckTextRows(deck: TarotDeck, language: String): List<List<String>> =
    assets.open("decks/${deck.id}_$language.txt").bufferedReader().useLines { lines ->
        lines.filter(String::isNotBlank).map { it.split('|') }.toList()
    }

fun loadDeckCards(context: Context, deck: TarotDeck): List<DeckCard> {
    val locale = context.resources.configuration.locales[0].language
    val language = if (locale == "ru") "ru" else "en"
    val rows = if (deck == TarotDeck.CLASSIC) emptyList() else context.deckTextRows(deck, language)

    if (deck == TarotDeck.ORACLE) {
        return rows.mapIndexed { index, (name, keywords, description, situation, advice) ->
            DeckCard(
                id = "oracle-${index + 1}",
                meaning = TarotCard(
                    name, description, situation, advice, keywords.split(", "),
                    element = "", imagePath = "decks/oracle_$index.webp", reversedMeaning = ""
                ),
                number = (index + 1).toString().padStart(2, '0'),
                symbol = oracleSymbols[index]
            )
        }
    }

    val localized = getTarotCardsForLanguage(context)
    val localizedById = localized.associateBy { it.imagePath }
    val source = if (deck == TarotDeck.CLASSIC) localized else tarotCards
    return source.map { base ->
        val index = base.imagePath.substringAfterLast('/').substringBefore('.').toInt()
        val suit = (index - MAJOR_COUNT) / SUIT_COUNT
        val number = if (index < MAJOR_COUNT) index.toString().padStart(2, '0') else ranks[(index - MAJOR_COUNT) % SUIT_COUNT]
        val symbol = if (index < MAJOR_COUNT) tarotSymbols[index] else suitSymbols[suit]
        val meaning = if (deck == TarotDeck.CLASSIC) base else {
            val (keywords, description, advice) = rows[index]
            val translated = localizedById[base.imagePath]
            val art = if (index < MAJOR_COUNT) "${deck.id}_major_$index" else "${deck.id}_${suit + 2}"
            base.copy(
                name = translated?.name ?: minorName(locale, suit, (index - MAJOR_COUNT) % SUIT_COUNT),
                element = translated?.element.orEmpty(),
                planet = translated?.planet,
                description = description,
                situation = "",
                advice = advice,
                keywords = keywords.split(", "),
                imagePath = "decks/$art.webp",
                reversedMeaning = ""
            )
        }
        DeckCard(base.imagePath, meaning, number, symbol)
    }
}

private fun minorName(language: String, suit: Int, rank: Int): String = when (language) {
    "es" -> "${spanishRanks[rank]} de ${spanishSuits[suit]}"
    "hi" -> "${hindiSuits[suit]} ${hindiRanks[rank]}"
    "zh" -> "${chineseSuits[suit]}${chineseRanks[rank]}"
    else -> "${englishRanks[rank]} of ${englishSuits[suit]}"
}

private val englishRanks = listOf("Ace", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Page", "Knight", "Queen", "King")
private val englishSuits = listOf("Wands", "Cups", "Swords", "Pentacles")
private val spanishRanks = listOf("As", "Dos", "Tres", "Cuatro", "Cinco", "Seis", "Siete", "Ocho", "Nueve", "Diez", "Sota", "Caballero", "Reina", "Rey")
private val spanishSuits = listOf("Bastos", "Copas", "Espadas", "Oros")
private val hindiRanks = listOf("इक्का", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ", "दस", "पेज", "नाइट", "रानी", "राजा")
private val hindiSuits = listOf("छड़ी", "प्याला", "तलवार", "पंचकोण")
private val chineseRanks = listOf("王牌", "二", "三", "四", "五", "六", "七", "八", "九", "十", "侍从", "骑士", "王后", "国王")
private val chineseSuits = listOf("权杖", "圣杯", "宝剑", "星币")
