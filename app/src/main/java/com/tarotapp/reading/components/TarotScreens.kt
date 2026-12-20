package com.tarotapp.reading.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tarotapp.reading.R
import com.tarotapp.reading.data.TarotDeck
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarotScreens(
    deck: TarotDeck,
    isSubscribed: Boolean,
    onOpenReading: (Int) -> Unit,
    onOpenDecks: () -> Unit,
    onOpenLanguage: () -> Unit
) {
    var showSpreads by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val locked = stringResource(R.string.subscription_required)

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            val cardHeight = (maxHeight * 0.58f).coerceIn(200.dp, 452.dp)
            Column(
                Modifier.widthIn(max = 540.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.tarot_of_the_day),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenDecks, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Text(stringResource(deck.title), style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(16.dp))
                    }
                    IconButton(onClick = onOpenLanguage, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Language, stringResource(R.string.language_settings),
                            modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                CopperCardBack(
                    Modifier.height(cardHeight).aspectRatio(0.64f, matchHeightConstraintsFirst = true)
                )

                Spacer(Modifier.height(20.dp))
                CopperAction(stringResource(R.string.draw_card), onClick = { onOpenReading(1) })
                Spacer(Modifier.height(8.dp))
                SpreadRow(Icons.Outlined.Style, stringResource(R.string.home_spreads)) {
                    showSpreads = true
                }
            }
        }
    }

    if (showSpreads) {
        ModalBottomSheet(onDismissRequest = { showSpreads = false }) {
            Column(
                Modifier.widthIn(max = 540.dp).fillMaxWidth().align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, bottom = 24.dp)
            ) {
                Text(stringResource(R.string.home_spreads), style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = 10.dp))
                SpreadOptions.forEachIndexed { index, option ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SpreadRow(
                        option.icon,
                        stringResource(option.title),
                        subtitle = stringResource(option.summary),
                        locked = if (isSubscribed) null else locked
                    ) {
                        showSpreads = false
                        if (isSubscribed) onOpenReading(option.count)
                        else scope.launch { snackbar.showSnackbar(locked) }
                    }
                }
            }
        }
    }
}

private data class SpreadOption(val count: Int, @StringRes val title: Int, @StringRes val summary: Int, val icon: ImageVector)

private val SpreadOptions = listOf(
    SpreadOption(3, R.string.spread_three_cards, R.string.spread_three_cards_desc, Icons.Outlined.Style),
    SpreadOption(5, R.string.spread_five_cards, R.string.spread_five_cards_desc, Icons.Outlined.Dashboard),
    SpreadOption(10, R.string.spread_celtic_cross, R.string.spread_celtic_cross_desc, Icons.Outlined.GridView)
)

@Composable
private fun SpreadRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    locked: String? = null,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surface.copy(alpha = 0f)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 6.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(
                if (locked == null) Icons.AutoMirrored.Outlined.KeyboardArrowRight else Icons.Outlined.Lock,
                locked, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun CopperAction(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = CircleShape,
        border = BorderStroke(1.dp, colors.primary),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp), tint = colors.primary)
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun CopperCardBack(modifier: Modifier = Modifier) {
    AsyncImage(
        model = "file:///android_asset/decks/copper_back.webp",
        contentDescription = null,
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentScale = ContentScale.Crop
    )
}

@Composable
internal fun DeckCover(deck: TarotDeck, modifier: Modifier = Modifier) {
    AsyncImage(
        model = "file:///android_asset/${deck.art}",
        contentDescription = null,
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(deck.shade),
        contentScale = ContentScale.Crop
    )
}
