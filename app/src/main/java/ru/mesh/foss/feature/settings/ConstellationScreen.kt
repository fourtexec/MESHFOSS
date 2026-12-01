package ru.mesh.foss.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.random.Random
import ru.mesh.foss.R
import ru.mesh.foss.core.Constellation
import ru.mesh.foss.core.Constellation.Stage
import ru.mesh.foss.core.Words

private val constellationSaver = listSaver<Constellation, Int>(
    save = { listOf(it.seed, it.round, it.matched, it.stage.ordinal) },
    restore = { Constellation(it[0], it[1], it[2], Stage.entries[it[3]]) }
)

@Composable
internal fun ConstellationScreen(onBack: () -> Unit) {
    var game by rememberSaveable(stateSaver = constellationSaver) { mutableStateOf(Constellation(Random.nextInt())) }
    val colors = MaterialTheme.colorScheme
    val pads = listOf(colors.primaryContainer to colors.onPrimaryContainer,
        colors.tertiaryContainer to colors.onTertiaryContainer, colors.secondaryContainer to colors.onSecondaryContainer,
        colors.inverseSurface to colors.inverseOnSurface)
    val shapes = listOf(CircleShape, CutCornerShape(22.dp), RoundedCornerShape(18.dp), RoundedCornerShape(26.dp, 8.dp, 26.dp, 8.dp))
    val playing = game.stage == Stage.PLAY
    Column(Modifier.fillMaxSize().testTag("constellation").background(colors.surface).safeDrawingPadding()
        .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.End)) { Text(Words.Close.text) }
        Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.constellation_name), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.constellation_round, game.round, Constellation.ROUNDS),
                style = MaterialTheme.typography.titleMedium, color = colors.primary)
            Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.surfaceContainerHigh) {
                Column(Modifier.fillMaxWidth().padding(20.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val instruction = when (game.stage) {
                        Stage.STUDY -> R.string.constellation_study
                        Stage.PLAY -> R.string.constellation_play
                        Stage.MISSED -> R.string.constellation_missed
                        Stage.WON -> R.string.constellation_won
                    }
                    StarTrail(game.stars, if (playing) game.matched else game.stars.size)
                    Text(stringResource(instruction), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    if (playing) {
                        Text(stringResource(R.string.constellation_progress, game.matched, game.stars.size),
                            style = MaterialTheme.typography.titleLarge)
                    } else {
                        Text(game.stars.joinToString("  "), Modifier.testTag("constellation-pattern"),
                            style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    }
                }
            }
            if (playing) {
                for (row in 0..1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (column in 0..1) {
                            val index = row * 2 + column
                            Surface(onClick = { game = game.choose(index + 1) },
                                modifier = Modifier.weight(1f).testTag("constellation-pad-${index + 1}"),
                                shape = shapes[index], color = pads[index].first, contentColor = pads[index].second) {
                                Box(Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(10.dp), contentAlignment = Alignment.Center) {
                                    Text((index + 1).toString(), style = MaterialTheme.typography.headlineLarge)
                                }
                            }
                        }
                    }
                }
            }
            val action = when (game.stage) {
                Stage.STUDY -> R.string.constellation_ready
                Stage.PLAY, Stage.MISSED -> R.string.constellation_review
                Stage.WON -> R.string.constellation_again
            }
            Button(onClick = {
                game = when (game.stage) {
                    Stage.STUDY -> game.startRound()
                    Stage.PLAY, Stage.MISSED -> game.review()
                    Stage.WON -> Constellation(Random.nextInt())
                }
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("constellation-action")) {
                Text(stringResource(action), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun StarTrail(stars: List<Int>, revealed: Int) {
    val accent = MaterialTheme.colorScheme.primary
    val quiet = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(80.dp)) {
        val margin = 12.dp.toPx()
        val points = stars.mapIndexed { index, star ->
            val x = margin + (size.width - 2 * margin) * index / stars.lastIndex
            val y = if (index < revealed) size.height * (0.18f + (star - 1) * 0.21f) else size.height / 2
            Offset(x, y)
        }
        points.forEachIndexed { index, point ->
            val lit = index < revealed
            if (index > 0) drawLine(if (lit) accent else quiet, points[index - 1], point, 2.dp.toPx())
            if (lit) drawCircle(accent.copy(alpha = 0.14f), 10.dp.toPx(), point)
            drawCircle(if (lit) accent else quiet, if (lit) 4.dp.toPx() else 3.dp.toPx(), point)
        }
    }
}
