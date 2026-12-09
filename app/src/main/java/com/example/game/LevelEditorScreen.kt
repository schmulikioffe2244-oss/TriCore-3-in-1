package com.example.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.CustomLevelEntity
import kotlin.math.PI
import kotlin.math.hypot

@Composable
fun LevelEditorScreen(
    initialLevel: CustomLevelEntity,
    onSave: (id: Long, name: String, desc: String, elements: List<PlacedElement>, goalOffsetX: Float, goalWidth: Float) -> Unit,
    onSaveAndPlay: (id: Long, name: String, desc: String, elements: List<PlacedElement>, goalOffsetX: Float, goalWidth: Float) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler { onCancel() }

    var levelName by remember(initialLevel) { mutableStateOf(initialLevel.name) }
    var placed by remember(initialLevel) {
        mutableStateOf(ObstacleCatalog.decodePlaced(initialLevel.elementsJson))
    }
    var goalOffsetX by remember(initialLevel) { mutableFloatStateOf(initialLevel.goalOffsetX) }
    var goalWidth by remember(initialLevel) { mutableFloatStateOf(initialLevel.goalWidthFraction) }
    var selectedCategory by remember { mutableStateOf(ObstacleCategory.DEFENDER) }
    var selectedPaletteElement by remember {
        mutableStateOf(ObstacleCatalog.allElements.first { it.category == ObstacleCategory.DEFENDER })
    }
    var selectedPlacedId by remember { mutableStateOf<Long?>(null) }
    var nextInstanceId by remember(initialLevel) {
        mutableLongStateOf((placed.maxOfOrNull { it.instanceId } ?: 0L) + 1L)
    }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    val categoryElements = remember(selectedCategory) {
        ObstacleCatalog.allElements.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Abbrechen")
            }
            OutlinedTextField(
                value = levelName,
                onValueChange = { levelName = it },
                label = { Text("Level-Name") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("editor_level_name_input")
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    onSave(initialLevel.id, levelName, "", placed, goalOffsetX, goalWidth)
                },
                modifier = Modifier.testTag("editor_save_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = "Speichern", tint = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = {
                    onSaveAndPlay(initialLevel.id, levelName, "", placed, goalOffsetX, goalWidth)
                },
                modifier = Modifier.testTag("editor_play_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Spielen", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Testen")
            }
        }

        // Goal sliders & selected element controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Tor-Breite (${(goalWidth * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = goalWidth,
                    onValueChange = { goalWidth = it },
                    valueRange = 0.20f..0.55f
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Tor-Position", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = goalOffsetX,
                    onValueChange = { goalOffsetX = it },
                    valueRange = 0.25f..0.75f
                )
            }
        }

        // Interactive Pitch Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(selectedPaletteElement, placed, selectedPlacedId) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                        val ny = (offset.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0.11f, 0.72f)
                        val hit = placed.lastOrNull { hypot(it.x - nx, it.y - ny) < 0.058f }
                        if (hit != null) {
                            selectedPlacedId = hit.instanceId
                        } else if (placed.size < 28) {
                            val newItem = PlacedElement(
                                instanceId = nextInstanceId++,
                                elementId = selectedPaletteElement.id,
                                x = nx,
                                y = ny
                            )
                            placed = placed + newItem
                            selectedPlacedId = newItem.instanceId
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawPitchBackground(
                    goalCenterX = goalOffsetX,
                    goalWidth = goalWidth,
                    goalTopY = 0.055f
                )
                for (item in placed) {
                    val def = ObstacleCatalog.getById(item.elementId)
                    drawElementOnPitch(
                        def = def,
                        normX = item.x,
                        normY = item.y,
                        angleRad = (item.rotationDeg * PI / 180.0).toFloat(),
                        scale = item.scale,
                        isSelected = item.instanceId == selectedPlacedId
                    )
                }
            }

            // Selected item floating actions
            val activeSelected = placed.firstOrNull { it.instanceId == selectedPlacedId }
            if (activeSelected != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ObstacleCatalog.getById(activeSelected.elementId).name,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = {
                            placed = placed.map {
                                if (it.instanceId == activeSelected.instanceId) {
                                    it.copy(rotationDeg = (it.rotationDeg + 30f) % 360f)
                                } else it
                            }
                        }) {
                            Icon(Icons.Default.RotateRight, contentDescription = "Drehen")
                        }
                        IconButton(onClick = {
                            placed = placed.filterNot { it.instanceId == activeSelected.instanceId }
                            selectedPlacedId = null
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Entfernen", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Category Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ObstacleCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = {
                        selectedCategory = cat
                        selectedPaletteElement = ObstacleCatalog.allElements.first { it.category == cat }
                    },
                    label = { Text(cat.title) }
                )
            }
        }

        // 108-Element Picker Row
        Text(
            text = "Tippe auf den Platz zum Hinzufügen (${placed.size}/28) · ${selectedPaletteElement.name}: ${selectedPaletteElement.description}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            maxLines = 2
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categoryElements, key = { it.id }) { def ->
                val isSelected = selectedPaletteElement.id == def.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = if (isSelected) 4.dp else 0.dp,
                    modifier = Modifier
                        .width(120.dp)
                        .clickable { selectedPaletteElement = def }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(def.colorHex))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = def.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
