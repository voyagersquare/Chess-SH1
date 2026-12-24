package com.voyagersquare.chess.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyagersquare.chess.engine.GameMatchType
import com.voyagersquare.chess.engine.MasterGame
import com.voyagersquare.chess.engine.OpeningBook
import com.voyagersquare.chess.engine.OpeningInfo
import com.voyagersquare.chess.i18n.LocalStrings
import com.voyagersquare.chess.ui.theme.GoldAccent
import com.voyagersquare.chess.ui.theme.GoldSoft
import com.voyagersquare.chess.ui.theme.IvoryText
import com.voyagersquare.chess.ui.theme.MutedText
import com.voyagersquare.chess.ui.theme.SuccessBgLight
import com.voyagersquare.chess.ui.theme.SurfaceBorder
import com.voyagersquare.chess.ui.theme.SurfaceCard
import com.voyagersquare.chess.ui.theme.SurfaceCardAlt
import com.voyagersquare.chess.ui.theme.WinGreen

@Composable
fun MasterGamesDialog(
    currentOpening: OpeningInfo?,
    playedMovesUci: List<String>,
    onSelectGame: (MasterGame) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    val rankedAll = remember(playedMovesUci, currentOpening) {
        OpeningBook.rankedMasterGames(playedMovesUci, currentOpening)
    }
    val matchingOnlyCount = remember(rankedAll) {
        rankedAll.count { it.matchType != GameMatchType.OTHER }
    }
    var onlyCurrentOpening by remember(currentOpening, matchingOnlyCount) {
        mutableStateOf(matchingOnlyCount > 0 && playedMovesUci.isNotEmpty())
    }

    val filtered = remember(query, rankedAll, onlyCurrentOpening) {
        val base = if (onlyCurrentOpening) rankedAll.filter { it.matchType != GameMatchType.OTHER } else rankedAll
        val q = query.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter { r ->
            val g = r.game
            g.white.lowercase().contains(q) ||
                g.black.lowercase().contains(q) ||
                g.opening.lowercase().contains(q) ||
                g.eco.lowercase().contains(q) ||
                g.event.lowercase().contains(q) ||
                g.year.toString().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Column {
                Text(s.masterGamesTitle, color = IvoryText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                if (currentOpening != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${currentOpening.eco} • ${currentOpening.name}",
                        color = WinGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Quick sync filter chips when an opening is active
                if (playedMovesUci.isNotEmpty() && matchingOnlyCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            label = "⭐ ${s.bookMoveBadge} ($matchingOnlyCount)",
                            selected = onlyCurrentOpening,
                            onClick = { onlyCurrentOpening = true },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            label = "${s.filterAll} (${rankedAll.size})",
                            selected = !onlyCurrentOpening,
                            onClick = { onlyCurrentOpening = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchMasterGamesHint, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.game.id }) { ranked ->
                        val game = ranked.game
                        val isExact = ranked.matchType == GameMatchType.EXACT_POSITION
                        val isOpening = ranked.matchType == GameMatchType.SAME_OPENING
                        val cardBg = when {
                            isExact || isOpening -> SuccessBgLight
                            else -> SurfaceCardAlt
                        }
                        val cardBorder = when {
                            isExact -> WinGreen
                            isOpening -> WinGreen.copy(alpha = 0.6f)
                            else -> SurfaceBorder
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(cardBg)
                                .border(if (isExact) 1.5.dp else 1.dp, cardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectGame(game)
                                    onDismiss()
                                }
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${game.white} – ${game.black}",
                                    color = IvoryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(GoldSoft)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(game.result, color = GoldAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${game.eco} • ${game.opening}",
                                    color = WinGreen,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (ranked.matchType == GameMatchType.EXACT_POSITION) {
                                    Text("★ ${ranked.matchedPlies}", color = WinGreen, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Text(
                                "${game.event} (${game.year})",
                                color = MutedText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = IvoryText, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) GoldSoft else SurfaceCardAlt)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) GoldAccent else SurfaceBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) GoldAccent else IvoryText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
