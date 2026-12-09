package com.example.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CustomLevelEntity
import com.example.data.TrioBoxRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameHubScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val customLevels by viewModel.customLevels.collectAsStateWithLifecycle()
    val activeMatch by viewModel.activeMatch.collectAsStateWithLifecycle()
    val editorLevel by viewModel.editorState.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()

    var showCatalogSheet by remember { mutableStateOf(false) }

    val currentMatch = activeMatch
    if (currentMatch != null) {
        FootballMatchScreen(
            config = currentMatch,
            progress = progress,
            onMatchFinished = { breakdown -> viewModel.onMatchFinished(currentMatch, breakdown) },
            onPlayNextRandom = { viewModel.startRandomMatch() },
            onReplay = {
                if (currentMatch.isRandomMode) viewModel.startRandomMatch()
            },
            onExit = { viewModel.closeMatch() }
        )
        return
    }

    val currentEditor = editorLevel
    if (currentEditor != null) {
        LevelEditorScreen(
            initialLevel = currentEditor,
            onSave = { id, name, desc, elements, gx, gw ->
                viewModel.saveCustomLevel(id, name, desc, elements, gx, gw)
            },
            onSaveAndPlay = { id, name, desc, elements, gx, gw ->
                viewModel.saveCustomLevel(id, name, desc, elements, gx, gw) { saved ->
                    viewModel.startCustomMatch(saved)
                }
            },
            onCancel = { viewModel.closeEditor() }
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_stadium_banner_1796673100493),
                    contentDescription = "Fußballstadion Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xE6071E14), Color(0x55071E14))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0xFFF59E0B),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Level ${progress.playerLevel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${progress.totalCoins} Coins", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    Column {
                        Text(
                            text = "Torjäger 2D",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Tore: ${progress.totalGoalsScored} · Punkte: ${progress.totalScore} · 108 Elemente",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD1FAE5)
                        )
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (progress.xp % 120) / 120f },
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFF34D399),
                            trackColor = Color.White.copy(alpha = 0.25f)
                        )
                    }
                }
            }
        }

        if (statusMsg != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.clickable { viewModel.clearStatus() }
                ) {
                    Text(
                        text = statusMsg ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }

        // Mode 1: Random Mode
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Random-Modus", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Runde ${progress.randomGamesPlayed + 1} · Jeder Durchgang mischt aus über 108 Hindernissen & Boni",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.startRandomMatch() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("play_random_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (progress.randomGamesPlayed == 0) "Erstes Spiel starten" else "Jetzt spielen")
                        }
                        OutlinedButton(
                            onClick = { showCatalogSheet = true },
                            modifier = Modifier.testTag("open_catalog_button")
                        ) {
                            Text("108 Elemente")
                        }
                    }
                }
            }
        }

        // Mode 2: Custom Levels (max 20)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Eigene Levels (${customLevels.size}/${TrioBoxRepository.MAX_CUSTOM_LEVELS})", style = MaterialTheme.typography.titleLarge)
                    Text("Unendlich oft spielbar für neue Bestzeiten", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(
                    onClick = { viewModel.openNewLevelEditor() },
                    enabled = customLevels.size < TrioBoxRepository.MAX_CUSTOM_LEVELS,
                    modifier = Modifier.testTag("create_custom_level_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Bauen")
                }
            }
        }

        if (customLevels.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Baue bis zu 20 eigene 2D-Levels aus 108 Hindernissen, Portalen & Power-Ups und verbessere deinen Rekord!",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            items(customLevels, key = { it.id }) { lvl ->
                CustomLevelRow(
                    level = lvl,
                    onPlay = { viewModel.startCustomMatch(lvl) },
                    onEdit = { viewModel.openEditLevel(lvl) },
                    onDelete = { viewModel.deleteCustomLevel(lvl.id) }
                )
            }
        }

        // Player Upgrades Shop
        item {
            Text("Spieler hochleveln", style = MaterialTheme.typography.titleLarge)
            Text("Nutze deine verdienten Coins für schwerere Levels", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UpgradeStatRow("Schusskraft", "Bricht Kisten leichter & schießt härter", Icons.Default.Bolt, progress.powerLevel, progress.totalCoins, viewModel.upgradeCost(progress.powerLevel)) {
                    viewModel.upgradeStat("power")
                }
                UpgradeStatRow("Tempo", "Schneller durch Verteidiger & Wind", Icons.Default.Speed, progress.speedLevel, progress.totalCoins, viewModel.upgradeCost(progress.speedLevel)) {
                    viewModel.upgradeStat("speed")
                }
                UpgradeStatRow("Ballkontrolle", "Engeres Dribbling am Fuß", Icons.Default.Tune, progress.controlLevel, progress.totalCoins, viewModel.upgradeCost(progress.controlLevel)) {
                    viewModel.upgradeStat("control")
                }
                UpgradeStatRow("Effet & Präzision", "Stärkere Kurvenschüsse um Mauern", Icons.Default.Explore, progress.curveLevel, progress.totalCoins, viewModel.upgradeCost(progress.curveLevel)) {
                    viewModel.upgradeStat("curve")
                }
                UpgradeStatRow("Spezial-Glück", "Ab Lv. 4 Start-Schild + mehr Coins", Icons.Default.Star, progress.luckLevel, progress.totalCoins, viewModel.upgradeCost(progress.luckLevel)) {
                    viewModel.upgradeStat("luck")
                }
            }
        }
    }

    if (showCatalogSheet) {
        var filterCat by remember { mutableStateOf<ObstacleCategory?>(null) }
        val filtered = remember(filterCat) {
            if (filterCat == null) ObstacleCatalog.allElements else ObstacleCatalog.allElements.filter { it.category == filterCat }
        }
        ModalBottomSheet(onDismissRequest = { showCatalogSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text("Alle ${ObstacleCatalog.allElements.size} Spielelemente", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = filterCat == null, onClick = { filterCat = null }, label = { Text("Alle (108)") })
                    }
                    items(ObstacleCategory.entries) { cat ->
                        FilterChip(selected = filterCat == cat, onClick = { filterCat = cat }, label = { Text(cat.title) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filtered, key = { it.id }) { def ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(def.colorHex))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#${def.id} ${def.name}", style = MaterialTheme.typography.titleMedium)
                                    Text(def.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("Ab Rd. ${def.unlockRound}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomLevelRow(
    level: CustomLevelEntity,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val count = remember(level.elementsJson) { ObstacleCatalog.decodePlaced(level.elementsJson).size }
    Card(shape = RoundedCornerShape(18.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(level.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "$count Elemente · Rekord: ${level.bestScore} Pkt · Gespielt: ${level.timesPlayed}x",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Bearbeiten")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = MaterialTheme.colorScheme.error)
            }
            FilledTonalButton(onClick = onPlay) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Spielen", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun UpgradeStatRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    currentLevel: Int,
    coins: Int,
    cost: Int,
    onUpgrade: () -> Unit
) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.padding(10.dp), tint = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("$title · Lv. $currentLevel/10", style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = onUpgrade,
                enabled = currentLevel < 10 && coins >= cost
            ) {
                Text(if (currentLevel >= 10) "MAX" else "$cost C")
            }
        }
    }
}
