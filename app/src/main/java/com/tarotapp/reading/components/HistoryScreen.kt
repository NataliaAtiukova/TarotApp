package com.tarotapp.reading.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tarotapp.reading.R
import com.tarotapp.reading.data.TarotDeck
import com.tarotapp.reading.data.loadDeckCards
import com.tarotapp.reading.utils.HistoryManager
import com.tarotapp.reading.utils.YandexBannerAd
import com.tarotapp.reading.utils.showYandexInterstitialAd

@Composable
fun HistoryScreen(isSubscribed: Boolean) {
    val context = LocalContext.current
    val history = remember(context) { HistoryManager.loadHistory(context).asReversed() }
    var adRequested by rememberSaveable { mutableStateOf(false) }
    var selectedDeckId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCardId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!adRequested) {
            adRequested = true
            showYandexInterstitialAd(context)
        }
    }

    Scaffold(bottomBar = { if (isSubscribed) YandexBannerAd(Modifier.fillMaxWidth()) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Text(stringResource(R.string.saved_spreads), style = MaterialTheme.typography.headlineLarge) }
                if (!isSubscribed || history.isEmpty()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                stringResource(if (isSubscribed) R.string.history_empty_message else R.string.history_subscription_required),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(history) { spread ->
                        val deck = TarotDeck.fromId(spread.deckId)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    DeckCover(deck, Modifier.size(34.dp, 42.dp))
                                    Column {
                                        Text(stringResource(deck.title), style = MaterialTheme.typography.titleMedium)
                                        Text(spread.date, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                spread.cards.forEachIndexed { index, name ->
                                    val cardId = spread.cardIds?.getOrNull(index)
                                    if (cardId == null) {
                                        Text(name, Modifier.padding(vertical = 3.dp), style = MaterialTheme.typography.bodyMedium)
                                    } else {
                                        TextButton(onClick = {
                                            selectedDeckId = deck.id
                                            selectedCardId = cardId
                                        }, contentPadding = PaddingValues(horizontal = 2.dp)) {
                                            Text(name, color = deck.accent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val id = selectedCardId
    if (id != null) {
        val deck = TarotDeck.fromId(selectedDeckId)
        val card = remember(context, deck, id) { loadDeckCards(context, deck).find { it.id == id } }
        if (card != null) CardMeaningDialog(card, deck) { selectedCardId = null }
    }
}
