package com.tarotapp.reading.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tarotapp.reading.R
import com.tarotapp.reading.data.TarotDeck
import com.tarotapp.reading.data.loadDeckCards

@Composable
fun DeckLibraryScreen(selected: TarotDeck, onSelect: (TarotDeck) -> Unit, onGuide: (TarotDeck) -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = 600.dp).fillMaxWidth(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(stringResource(R.string.nav_decks), style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.padding(bottom = 5.dp))
            }
            items(TarotDeck.entries, key = { it.id }) { deck ->
                val active = deck == selected
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (active) deck.shade else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp, if (active) deck.accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(11.dp),
                        horizontalArrangement = Arrangement.spacedBy(13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DeckCover(deck, Modifier.width(72.dp).height(110.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(deck.title), style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(deck.summary), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (active) {
                                    Icon(Icons.Outlined.CheckCircle, null, tint = deck.accent, modifier = Modifier.size(16.dp))
                                    Text(stringResource(R.string.deck_selected), color = deck.accent,
                                        style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(6.dp))
                                } else {
                                    TextButton(onClick = { onSelect(deck) }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                                        Text(stringResource(R.string.deck_select))
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onGuide(deck) }) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.MenuBook,
                                        stringResource(R.string.deck_open_guide, stringResource(deck.title)),
                                        tint = deck.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeckGuideScreen(deck: TarotDeck, onBack: () -> Unit) {
    val context = LocalContext.current
    val pool = remember(context, deck) { loadDeckCards(context, deck) }
    val language = context.resources.configuration.locales[0].language
    val hasEnglishMeanings = deck != TarotDeck.CLASSIC && language !in setOf("ru", "en")
    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val visible = remember(pool, query) {
        val filter = query.trim()
        pool.filter { it.meaning.name.contains(filter, ignoreCase = true) }
    }

    Scaffold(
        topBar = { ReadingHeader(stringResource(R.string.deck_guide), stringResource(deck.title), onBack) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
                if (hasEnglishMeanings) {
                    Text(
                        stringResource(R.string.deck_meanings_english),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.deck_search)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (visible.isEmpty()) item {
                        Text(stringResource(R.string.deck_no_cards), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(visible, key = { it.id }) { card ->
                        Surface(
                            onClick = { selectedId = card.id },
                            shape = RoundedCornerShape(13.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                CardFace(deck, card, Modifier.size(32.dp, 47.dp), miniature = true)
                                Text(card.meaning.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                Text(card.number, color = deck.accent, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
    pool.firstOrNull { it.id == selectedId }?.let { CardMeaningDialog(it, deck) { selectedId = null } }
}
