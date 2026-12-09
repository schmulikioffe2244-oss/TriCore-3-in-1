package com.example.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.GameProgressEntity
import kotlin.math.hypot

@Composable
fun FootballMatchScreen(
    config: ActiveMatchConfig,
    progress: GameProgressEntity,
    onMatchFinished: (ScoreBreakdown) -> Unit,
    onPlayNextRandom: () -> Unit,
    onReplay: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    var replayKey by remember(config) { mutableIntStateOf(0) }
    val engine = remember(config, replayKey) {
        FootballMatchEngine(config.layout, progress)
    }
    var snapshot by remember(engine) { mutableStateOf(engine.getSnapshot()) }
    var reportedFinish by remember(engine) { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var aimingState by remember { mutableStateOf(Triple(false, 0f to 0f, 0f to 0f)) }

    LaunchedEffect(engine) {
        var lastNs = 0L
        while (!snapshot.isFinished) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    engine.step(dt)
                    snapshot = engine.getSnapshot()
                    aimingState = engine.getAimInfo()
                }
                lastNs = frameNs
            }
        }
        val bd = snapshot.breakdown
        if (bd != null && !reportedFinish) {
            reportedFinish = true
            onMatchFinished(bd)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1410))
            .statusBarsPadding()
    ) {
        // Top HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("match_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Zurück",
                    tint = Color.White
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = config.layout.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = config.layout.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFA7F3D0),
                    maxLines = 1
                )
            }

            Surface(
                color = if (snapshot.timeLeftSec < 10f) Color(0xFFDC2626) else Color(0xFF1E293B),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "${snapshot.timeLeftSec.toInt()}s",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Active power-up pills & banner
        if (snapshot.eventBanner.isNotBlank() || snapshot.fireShotActive || snapshot.freezeRemainingSec > 0f || snapshot.shieldCharges > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (snapshot.eventBanner.isNotBlank()) {
                    Surface(
                        color = Color(0xFFF59E0B),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = snapshot.eventBanner,
                            color = Color.Black,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (snapshot.fireShotActive) {
                    Spacer(Modifier.width(6.dp))
                    Surface(color = Color(0xFFEF4444), shape = RoundedCornerShape(12.dp)) {
                        Text("Feuerschuss", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
                if (snapshot.freezeRemainingSec > 0f) {
                    Spacer(Modifier.width(6.dp))
                    Surface(color = Color(0xFF38BDF8), shape = RoundedCornerShape(12.dp)) {
                        Text("Eis ${snapshot.freezeRemainingSec.toInt()}s", color = Color.Black, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
                if (snapshot.shieldCharges > 0) {
                    Spacer(Modifier.width(6.dp))
                    Surface(color = Color(0xFF3B82F6), shape = RoundedCornerShape(12.dp)) {
                        Text("Schild x${snapshot.shieldCharges}", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }

        // 2D Pitch Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(20.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(engine) {
                    var dragIsAim = false
                    detectDragGestures(
                        onDragStart = { offset ->
                            val nx = (offset.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (offset.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val distToBall = hypot(nx - snapshot.ballX, ny - snapshot.ballY)
                            val distPlayerToBall = hypot(snapshot.playerX - snapshot.ballX, snapshot.playerY - snapshot.ballY)
                            if (distToBall < 0.14f && distPlayerToBall < 0.18f) {
                                dragIsAim = true
                                engine.startAim(nx, ny)
                            } else {
                                dragIsAim = false
                                engine.setMoveTarget(nx, ny)
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val nx = (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            if (dragIsAim) {
                                engine.updateAim(nx, ny)
                            } else {
                                engine.setMoveTarget(nx, ny)
                            }
                        },
                        onDragEnd = {
                            if (dragIsAim) {
                                engine.releaseAimAndShoot()
                            } else {
                                engine.setMoveTarget(null, null)
                            }
                        },
                        onDragCancel = {
                            if (dragIsAim) {
                                engine.releaseAimAndShoot()
                            } else {
                                engine.setMoveTarget(null, null)
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawPitchBackground(
                    goalCenterX = snapshot.goalCenterX,
                    goalWidth = snapshot.goalWidth,
                    goalTopY = snapshot.goalTopY
                )

                val frozen = snapshot.freezeRemainingSec > 0f
                for (obs in snapshot.obstacles) {
                    if (!obs.alive) continue
                    drawElementOnPitch(
                        def = obs.def,
                        normX = obs.x,
                        normY = obs.y,
                        angleRad = obs.angleRad,
                        scale = obs.scale,
                        isFrozen = frozen && obs.def.category == ObstacleCategory.DEFENDER,
                        isBlinkVisible = obs.blinkVisible
                    )
                }

                // Particles
                for (p in snapshot.particles) {
                    val alpha = (p.lifeSec / p.maxLifeSec).coerceIn(0f, 1f)
                    drawCircle(
                        color = Color(p.colorHex).copy(alpha = alpha),
                        radius = p.radius * minOf(size.width, size.height),
                        center = Offset(p.x * size.width, p.y * size.height)
                    )
                }

                if (aimingState.first) {
                    drawAimGuide(
                        ballX = snapshot.ballX,
                        ballY = snapshot.ballY,
                        startX = aimingState.second.first,
                        startY = aimingState.second.second,
                        currX = aimingState.third.first,
                        currY = aimingState.third.second
                    )
                }

                drawPlayerAndBall(snapshot)
            }
        }

        // Bottom Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ziehen = Dribbeln · Am Ball zurückziehen = Zielen",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFD1FAE5)
                )
                Text(
                    text = "Schüsse: ${snapshot.shotsTaken} · Ringe: ${snapshot.ringsPassed} · Banden: ${snapshot.wallBounces}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF94A3B8)
                )
            }

            Spacer(Modifier.width(8.dp))

            Button(
                onClick = { engine.quickShootTowardGoal() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF59E0B),
                    contentColor = Color.Black
                ),
                modifier = Modifier.testTag("quick_shoot_button")
            ) {
                Icon(Icons.Default.Bolt, contentDescription = "Direktschuss", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Schuss!")
            }
        }
    }

    // Post-Match Breakdown Dialog
    val breakdown = snapshot.breakdown
    if (snapshot.isFinished && breakdown != null) {
        Dialog(onDismissRequest = {}) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (breakdown.won) Icons.Default.EmojiEvents else Icons.Default.SportsSoccer,
                        contentDescription = null,
                        tint = if (breakdown.won) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (breakdown.won) "TOOOR! Geschafft!" else "Runde beendet",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (breakdown.won) {
                        Row(modifier = Modifier.padding(vertical = 6.dp)) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (idx < breakdown.stars) Color(0xFFF59E0B) else Color.Gray.copy(alpha = 0.3f),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = breakdown.summaryLine,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(10.dp))

                    ScoreRow("Direkt-Treffer-Bonus", "+${breakdown.directGoalPoints} Pkt")
                    ScoreRow("Technik / Dribbling / Bande", "+${breakdown.trickDribblePoints} Pkt")
                    ScoreRow("Ringe, Kisten & Extras", "+${breakdown.actionBonusPoints} Pkt")
                    ScoreRow("Schwierigkeits-Bonus", "+${breakdown.difficultyBonus} Pkt")
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    ScoreRow("Gesamtpunkte", "${breakdown.totalScore} Pkt", bold = true)
                    ScoreRow("Verdiente Coins", "+${breakdown.coinsEarned} Coins", bold = true)
                    ScoreRow("Erfahrung (XP)", "+${breakdown.xpEarned} XP", bold = true)

                    Spacer(Modifier.height(16.dp))

                    if (config.isRandomMode) {
                        Button(
                            onClick = onPlayNextRandom,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("next_random_match_button")
                        ) {
                            Text(if (breakdown.won) "Nächstes Random-Level" else "Neues Random-Level")
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                replayKey++
                                onReplay()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("replay_match_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nochmal")
                        }
                        FilledTonalButton(
                            onClick = onExit,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("exit_match_button")
                        ) {
                            Text("Übersicht")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
