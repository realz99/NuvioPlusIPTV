package com.nuvio.tv.livetv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.rbtv.RbtvLive
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Live games from the RBTV+ feed, on the TV. Every stream is a direct HLS playlist resolved
 * before playback, so nothing opens a web page or an ad pop-up.
 */
@Composable
internal fun LiveGamesScreen(
    onBack: () -> Unit,
    onPlay: (LiveChannel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val firstFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val streamFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    var games by remember { mutableStateOf<List<RbtvLive.RbtvGame>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var sport by remember { mutableStateOf<String?>(null) }
    var openGame by remember { mutableStateOf<RbtvLive.RbtvGame?>(null) }
    var streams by remember { mutableStateOf<List<RbtvLive.RbtvStream>>(emptyList()) }
    var streamsLoading by remember { mutableStateOf(false) }
    var streamsError by remember { mutableStateOf<String?>(null) }

    fun loadGames() {
        scope.launch {
            loading = true
            error = null
            runCatching { RbtvLive.fetchLive() }
                .onSuccess { games = it; loading = false }
                .onFailure { error = it.message ?: "Could not load live games"; loading = false }
        }
    }

    fun openStreams(game: RbtvLive.RbtvGame) {
        openGame = game
        streams = emptyList()
        streamsError = null
        streamsLoading = true
        scope.launch {
            runCatching { RbtvLive.fetchStreams(game) }
                .onSuccess { streams = it; streamsLoading = false }
                .onFailure { streamsError = it.message ?: "Could not load streams"; streamsLoading = false }
        }
    }

    LaunchedEffect(Unit) { loadGames() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }
    LaunchedEffect(streams) { if (streams.isNotEmpty()) runCatching { streamFocus.requestFocus() } }
    BackHandler {
        if (openGame != null) openGame = null else onBack()
    }

    val sports = remember(games) { games.map { it.sportLabel }.distinct() }
    val shown = remember(games, sport) { if (sport == null) games else games.filter { it.sportLabel == sport } }
    val background = NuvioTheme.colors.Background
    val primary = NuvioTheme.colors.TextPrimary
    val secondary = NuvioTheme.colors.TextSecondary
    val accent = NuvioTheme.colors.Secondary

    Column(modifier = modifier.fillMaxSize().background(background).padding(horizontal = 28.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = painterResource(R.drawable.rbtv_logo),
                contentDescription = "RBTV+",
                modifier = Modifier.size(34.dp),
            )
            LiveText("Live Games", size = 26.sp, weight = FontWeight.Bold, modifier = Modifier.weight(1f))
            LiveText("RBTV+", color = accent, size = 14.sp, weight = FontWeight.SemiBold)
            LiveFocusRow(modifier = Modifier.focusRequester(firstFocus), onClick = { loadGames() }) { f ->
                LiveText("Refresh", color = focusedTextColor(f), size = 14.sp, weight = FontWeight.SemiBold)
            }
            LiveFocusRow(onClick = { if (openGame != null) openGame = null else onBack() }) { f ->
                LiveText("Back", color = focusedTextColor(f), size = 14.sp, weight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(10.dp))

        val game = openGame
        if (game == null) {
            if (sports.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    item {
                        LiveFocusRow(selected = sport == null, onClick = { sport = null }) { f ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Image(
                                    painter = painterResource(R.drawable.rbtv_logo),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                LiveText("All", color = focusedTextColor(f), size = 14.sp, weight = FontWeight.SemiBold)
                            }
                        }
                    }
                    items(sports, key = { it }) { s ->
                        LiveFocusRow(selected = sport == s, onClick = { sport = s }) { f ->
                            LiveText(s, color = focusedTextColor(f), size = 14.sp, weight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            when {
                loading && games.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LiveText("Loading live games…", color = secondary, size = 18.sp)
                }
                error != null && games.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiveText(error ?: "Could not load live games", color = secondary, size = 18.sp)
                        LiveFocusRow(onClick = { loadGames() }) { f ->
                            LiveText("Try again", color = focusedTextColor(f), size = 15.sp, weight = FontWeight.SemiBold)
                        }
                    }
                }
                shown.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LiveText("No live games right now", color = secondary, size = 18.sp)
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(shown, key = { it.matchId }) { g ->
                        GameRow(g) { openStreams(g) }
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    painter = painterResource(R.drawable.rbtv_logo),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                )
                LiveText(game.title, size = 22.sp, weight = FontWeight.Bold)
            }
            LiveText(
                listOfNotNull(
                    game.leagueName.takeIf { it.isNotBlank() },
                    game.sportLabel,
                    gameScoreLine(game),
                    timeLabel(game),
                ).joinToString("   •   "),
                color = secondary, size = 14.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
            when {
                streamsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LiveText("Finding streams…", color = secondary, size = 18.sp)
                }
                streamsError != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiveText(streamsError ?: "Could not load streams", color = secondary, size = 18.sp)
                        LiveFocusRow(onClick = { openStreams(game) }) { f ->
                            LiveText("Try again", color = focusedTextColor(f), size = 15.sp, weight = FontWeight.SemiBold)
                        }
                    }
                }
                streams.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LiveText("No stream for this game yet", color = secondary, size = 18.sp)
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(streams.size, key = { i -> "${game.matchId}:${streams[i].streamId}:$i" }) { i ->
                        val s = streams[i]
                        LiveFocusRow(
                            modifier = Modifier.fillMaxWidth().then(if (i == 0) Modifier.focusRequester(streamFocus) else Modifier),
                            onClick = { onPlay(RbtvLive.toLiveChannel(game, s, i)) },
                        ) { f ->
                            Box(Modifier.width(8.dp).height(8.dp).background(if (f) focusedTextColor(f) else accent, RoundedCornerShape(50)))
                            LiveText(
                                "RBTV+ · " + s.name.ifBlank { "Stream ${i + 1}" },
                                color = focusedTextColor(f), size = 16.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
                            )
                            LiveText("Play", color = focusedTextColor(f), size = 14.sp, weight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameRow(game: RbtvLive.RbtvGame, onClick: () -> Unit) {
    LiveFocusRow(modifier = Modifier.fillMaxWidth(), onClick = onClick) { f ->
        val fg = focusedTextColor(f)
        val secondary = NuvioTheme.colors.TextSecondary
        val accent = NuvioTheme.colors.Secondary
        Column(Modifier.width(86.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (game.isLive) {
                LiveText("LIVE", color = if (f) fg else Color(0xffff5a5f), size = 13.sp, weight = FontWeight.Bold)
            } else {
                LiveText(if (game.isFinished) "FT" else timeOnly(game.startMs), color = if (f) fg else secondary, size = 13.sp, weight = FontWeight.SemiBold)
            }
            LiveText(game.sportLabel, color = if (f) fg.copy(alpha = 0.8f) else secondary, size = 12.sp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LiveText(game.title, color = fg, size = 17.sp, weight = FontWeight.SemiBold, maxLines = 1)
            LiveText(game.leagueName.ifBlank { "RBTV+" }, color = if (f) fg.copy(alpha = 0.8f) else secondary, size = 13.sp, maxLines = 1)
        }
        val score = gameScoreLine(game)
        if (score.isNotBlank()) {
            LiveText(score, color = fg, size = 18.sp, weight = FontWeight.Bold)
        }
        if (game.hasStream) {
            LiveText("Stream", color = if (f) fg else accent, size = 13.sp, weight = FontWeight.SemiBold)
        }
    }
}

private fun gameScoreLine(game: RbtvLive.RbtvGame): String {
    val h = game.homeScore ?: return ""
    val a = game.awayScore ?: return ""
    return "$h – $a"
}

private fun timeOnly(ms: Long): String =
    if (ms <= 0L) "" else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))

private fun timeLabel(game: RbtvLive.RbtvGame): String {
    if (game.startMs <= 0L) return ""
    val fmt = SimpleDateFormat("EEE d MMM, HH:mm", Locale.getDefault())
    return fmt.format(Date(game.startMs))
}
