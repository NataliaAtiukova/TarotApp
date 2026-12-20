package com.tarotapp.reading.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tarotapp.reading.R
import com.tarotapp.reading.data.DeckCard
import com.tarotapp.reading.data.TarotDeck
import com.tarotapp.reading.data.loadDeckCards
import com.tarotapp.reading.utils.HistoryManager
import com.tarotapp.reading.utils.YandexBannerAd
import com.tarotapp.reading.utils.showYandexInterstitialAd
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun ReadingScreen(deck: TarotDeck, count: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val pool = remember(context, deck) { loadDeckCards(context, deck) }
    var drawnIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    var saved by rememberSaveable { mutableStateOf(false) }
    var requestedAd by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val cards = remember(pool, drawnIds) { drawnIds.mapNotNull { id -> pool.find { it.id == id } } }
    val current = cards.getOrNull(currentIndex)
    val revealed = current != null
    val flip = remember { Animatable(if (revealed) 180f else 0f) }
    val turn = flip.value

    LaunchedEffect(Unit) {
        if (!requestedAd) {
            requestedAd = true
            showYandexInterstitialAd(context)
        }
    }

    val title = when (count) {
        1 -> R.string.tarot_of_the_day
        3 -> R.string.spread_three_cards
        5 -> R.string.spread_five_cards_title
        else -> R.string.spread_celtic_cross_title
    }

    suspend fun revealCards() {
        val shuffled = pool.shuffled()
        val next = if (count == 1) shuffled.first { it.id != current?.id }.let(::listOf)
            else shuffled.take(count)
        flip.snapTo(0f)
        currentIndex = 0
        drawnIds = ArrayList(next.map { it.id })
        saved = false
        listState.scrollToItem(0)
        flip.animateTo(180f, tween(600))
    }

    fun draw() {
        scope.launch { revealCards() }
        if (revealed && count > 1) showYandexInterstitialAd(context)
    }

    LaunchedEffect(count) {
        if (count == 1 && drawnIds.isEmpty()) revealCards()
    }

    Scaffold(
        topBar = { ReadingHeader(stringResource(title), stringResource(deck.title), onBack) },
        bottomBar = {
            Column {
                if (revealed) {
                    Row(
                        Modifier.widthIn(max = 600.dp).fillMaxWidth().align(Alignment.CenterHorizontally)
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedIconButton(onClick = ::draw, enabled = turn == 180f, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Refresh, stringResource(
                                if (count == 1) R.string.another_card else R.string.change_spread
                            ))
                        }
                        Button(
                            enabled = !saved && turn == 180f,
                            onClick = {
                                val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                                HistoryManager.saveTarotSpread(context, cards, date, deck)
                                saved = true
                                Toast.makeText(context, R.string.spread_saved, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(if (saved) Icons.Outlined.BookmarkAdded else Icons.Outlined.BookmarkAdd, null,
                                modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(if (saved) R.string.reading_saved else R.string.save_spread))
                        }
                    }
                }
                YandexBannerAd(modifier = Modifier.fillMaxWidth())
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                item {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val density = LocalDensity.current.density
                        Box(
                            Modifier.width(212.dp).aspectRatio(0.64f).graphicsLayer {
                                rotationY = turn
                                cameraDistance = 12f * density
                            }
                        ) {
                            if (turn >= 90f && current != null) {
                                CardFace(deck, current, Modifier.fillMaxSize().graphicsLayer { rotationY = 180f })
                            } else {
                                CopperCardBack(Modifier.fillMaxSize())
                            }
                        }
                    }
                }
                if (!revealed && count > 1) {
                    item {
                        Text(
                            stringResource(R.string.reading_prompt),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    item {
                        CopperAction(stringResource(R.string.reveal_spread), ::draw)
                    }
                }
                if (cards.size > 1) {
                    item {
                        AnimatedVisibility(visible = turn >= 90f, enter = fadeIn(tween(300)) + slideInVertically { it / 6 }) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                itemsIndexed(cards, key = { _, card -> card.id }) { index, card ->
                                    FilterChip(
                                        selected = index == currentIndex,
                                        onClick = { currentIndex = index },
                                        label = {
                                            Text(
                                                if (count == 3) stringResource(ThreeCardPositions[index])
                                                else stringResource(R.string.reading_position, index + 1)
                                            )
                                        },
                                        leadingIcon = if (index == currentIndex) {
                                            { Text(card.symbol, color = deck.accent) }
                                        } else null
                                    )
                                }
                            }
                        }
                    }
                }
                current?.let { card ->
                    item {
                        AnimatedVisibility(visible = turn >= 90f, enter = fadeIn(tween(350)) + slideInVertically { it / 8 }) {
                            CardInterpretation(card, deck, showReversed = count > 1)
                        }
                    }
                }
            }
        }
    }
}

private val ThreeCardPositions = listOf(R.string.reading_past, R.string.reading_present, R.string.reading_future)

@Composable
internal fun ReadingHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            Modifier.fillMaxWidth().padding(start = 7.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun CardFace(
    deck: TarotDeck,
    card: DeckCard,
    modifier: Modifier = Modifier,
    miniature: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = deck.shade,
        border = BorderStroke(1.dp, deck.accent.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(13.dp)
    ) {
        Box {
            AsyncImage(
                "file:///android_asset/${card.meaning.imagePath}", null,
                Modifier.matchParentSize(), contentScale = if (deck == TarotDeck.CLASSIC) ContentScale.Fit else ContentScale.Crop
            )
            if (deck != TarotDeck.CLASSIC && !miniature) {
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to Color(0xB8000000), 0.24f to Color.Transparent, 0.54f to Color.Transparent, 1f to Color(0xF2000000)
                )))
                Text(card.number, color = deck.accent, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 11.dp))
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 6.dp, vertical = 11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(card.symbol, color = deck.accent, fontSize = 20.sp)
                    Text(card.meaning.name, color = Color.White, style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardInterpretation(card: DeckCard, deck: TarotDeck, showReversed: Boolean = true) {
    val meaning = card.meaning
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text(meaning.name, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.align(Alignment.CenterHorizontally),
            textAlign = TextAlign.Center)
        if (meaning.element.isNotBlank()) {
            val element = stringResource(R.string.element_label, meaning.element)
            val planet = meaning.planet?.let { stringResource(R.string.planet_label, it) }
            Text(listOfNotNull(element, planet).joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally),
                textAlign = TextAlign.Center)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            meaning.keywords.forEach { keyword ->
                Surface(shape = RoundedCornerShape(12.dp), color = deck.shade) {
                    Text(keyword, color = deck.accent, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                MeaningParagraph(stringResource(R.string.card_meaning), meaning.description, deck.accent)
                if (meaning.situation.isNotBlank()) MeaningParagraph(stringResource(R.string.situation), meaning.situation, deck.accent)
                MeaningParagraph(stringResource(R.string.advice), meaning.advice, deck.accent)
                if (showReversed && meaning.reversedMeaning.isNotBlank()) {
                    MeaningParagraph(stringResource(R.string.card_reversed), meaning.reversedMeaning, deck.accent)
                }
            }
        }
    }
}

@Composable
private fun MeaningParagraph(title: String, text: String, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = accent, style = MaterialTheme.typography.titleMedium)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
internal fun CardMeaningDialog(card: DeckCard, deck: TarotDeck, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                CardFace(deck, card, Modifier.width(125.dp).aspectRatio(0.64f))
                CardInterpretation(card, deck)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.btn_close)) } }
    )
}
