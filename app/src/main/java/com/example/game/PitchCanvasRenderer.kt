package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

fun DrawScope.drawPitchBackground(
    goalCenterX: Float,
    goalWidth: Float,
    goalTopY: Float
) {
    val w = size.width
    val h = size.height

    // Alternating mowed grass stripes
    val stripeCount = 10
    val stripeH = h / stripeCount
    for (i in 0 until stripeCount) {
        drawRect(
            color = if (i % 2 == 0) Color(0xFF0E7A4F) else Color(0xFF128C5C),
            topLeft = Offset(0f, i * stripeH),
            size = Size(w, stripeH + 1f)
        )
    }

    val lineColor = Color.White.copy(alpha = 0.65f)
    val stroke = Stroke(width = 3f)

    // Outer pitch boundary
    val padX = w * 0.04f
    val topY = h * goalTopY
    val botY = h * 0.96f
    drawRect(
        color = lineColor,
        topLeft = Offset(padX, topY),
        size = Size(w - padX * 2f, botY - topY),
        style = stroke
    )

    // Halfway line & center circle
    val midY = (topY + botY) / 2f
    drawLine(lineColor, Offset(padX, midY), Offset(w - padX, midY), strokeWidth = 3f)
    drawCircle(lineColor, radius = w * 0.14f, center = Offset(w / 2f, midY), style = stroke)
    drawCircle(lineColor, radius = 5f, center = Offset(w / 2f, midY))

    // Penalty box at top
    val boxW = w * 0.56f
    val boxH = h * 0.16f
    drawRect(
        color = lineColor,
        topLeft = Offset((w - boxW) / 2f, topY),
        size = Size(boxW, boxH),
        style = stroke
    )

    // Goal net & posts
    val gLeft = (goalCenterX - goalWidth / 2f) * w
    val gRight = (goalCenterX + goalWidth / 2f) * w
    val gDepth = h * 0.042f
    val netTop = (topY - gDepth).coerceAtLeast(4f)

    drawRect(
        color = Color.White.copy(alpha = 0.16f),
        topLeft = Offset(gLeft, netTop),
        size = Size(gRight - gLeft, topY - netTop)
    )
    // Net grid
    val cols = 8
    for (c in 1 until cols) {
        val nx = gLeft + (gRight - gLeft) * (c.toFloat() / cols)
        drawLine(Color.White.copy(alpha = 0.35f), Offset(nx, netTop), Offset(nx, topY), strokeWidth = 1.5f)
    }
    drawLine(Color.White, Offset(gLeft, netTop), Offset(gRight, netTop), strokeWidth = 4f)
    drawLine(Color.White, Offset(gLeft, netTop), Offset(gLeft, topY), strokeWidth = 5f)
    drawLine(Color.White, Offset(gRight, netTop), Offset(gRight, topY), strokeWidth = 5f)
    // Goal posts
    drawCircle(Color(0xFFFACC15), radius = 7f, center = Offset(gLeft, topY))
    drawCircle(Color(0xFFFACC15), radius = 7f, center = Offset(gRight, topY))
}

fun DrawScope.drawElementOnPitch(
    def: GameElementDef,
    normX: Float,
    normY: Float,
    angleRad: Float,
    scale: Float,
    isFrozen: Boolean = false,
    isBlinkVisible: Boolean = true,
    isSelected: Boolean = false
) {
    if (!isBlinkVisible) return
    val w = size.width
    val h = size.height
    val cx = normX * w
    val cy = normY * h
    val r = def.radius * scale * minOf(w, h)
    val baseColor = if (isFrozen) Color(0xFF7DD3FC) else Color(def.colorHex)

    if (isSelected) {
        drawCircle(
            color = Color(0xFFFACC15),
            radius = r * 1.32f,
            center = Offset(cx, cy),
            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
        )
    }

    when (def.shape) {
        ElementShape.ZONE_PATCH -> {
            drawCircle(
                color = baseColor.copy(alpha = 0.34f),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = baseColor.copy(alpha = 0.8f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            )
        }
        ElementShape.WIND_ARROW -> {
            drawRoundRect(
                color = baseColor.copy(alpha = 0.28f),
                topLeft = Offset(cx - r, cy - r * 0.7f),
                size = Size(r * 2f, r * 1.4f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            val rotDeg = when (def.behavior) {
                ElementBehavior.WIND_RIGHT -> 90f
                ElementBehavior.WIND_LEFT -> -90f
                else -> 0f
            }
            rotate(degrees = rotDeg, pivot = Offset(cx, cy)) {
                val p = Path().apply {
                    moveTo(cx, cy - r * 0.45f)
                    lineTo(cx + r * 0.4f, cy + r * 0.1f)
                    lineTo(cx + r * 0.14f, cy + r * 0.1f)
                    lineTo(cx + r * 0.14f, cy + r * 0.48f)
                    lineTo(cx - r * 0.14f, cy + r * 0.48f)
                    lineTo(cx - r * 0.14f, cy + r * 0.1f)
                    lineTo(cx - r * 0.4f, cy + r * 0.1f)
                    close()
                }
                drawPath(p, color = baseColor)
            }
        }
        ElementShape.SHIELD_PERSON -> {
            // Jersey circle + shoulder pads
            drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = r * 0.95f, center = Offset(cx + 2f, cy + 4f))
            drawCircle(color = baseColor, radius = r * 0.88f, center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = r * 0.88f, center = Offset(cx, cy), style = Stroke(3f))
            // Head
            drawCircle(color = Color(0xFFFDE68A), radius = r * 0.38f, center = Offset(cx, cy - r * 0.12f))
        }
        ElementShape.KEEPER_GLOVES -> {
            drawRoundRect(
                color = baseColor,
                topLeft = Offset(cx - r * 1.15f, cy - r * 0.6f),
                size = Size(r * 2.3f, r * 1.2f),
                cornerRadius = CornerRadius(r * 0.55f, r * 0.55f)
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - r * 1.15f, cy - r * 0.6f),
                size = Size(r * 2.3f, r * 1.2f),
                cornerRadius = CornerRadius(r * 0.55f, r * 0.55f),
                style = Stroke(3f)
            )
            drawCircle(color = Color.White, radius = r * 0.32f, center = Offset(cx - r * 0.72f, cy))
            drawCircle(color = Color.White, radius = r * 0.32f, center = Offset(cx + r * 0.72f, cy))
        }
        ElementShape.ROUND_BUMPER -> {
            drawCircle(color = baseColor.copy(alpha = 0.35f), radius = r * 1.15f, center = Offset(cx, cy))
            drawCircle(color = baseColor, radius = r * 0.85f, center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = r * 0.45f, center = Offset(cx, cy), style = Stroke(4f))
        }
        ElementShape.RECT_WALL -> {
            rotate(degrees = (angleRad * 180.0 / PI).toFloat(), pivot = Offset(cx, cy)) {
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(cx - r * 1.25f, cy - r * 0.36f),
                    size = Size(r * 2.5f, r * 0.72f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(cx - r * 1.25f, cy - r * 0.36f),
                    size = Size(r * 2.5f, r * 0.72f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(2.5f)
                )
            }
        }
        ElementShape.CRATE_BOX -> {
            val s = r * 1.5f
            drawRoundRect(
                color = baseColor,
                topLeft = Offset(cx - s / 2f, cy - s / 2f),
                size = Size(s, s),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawLine(Color(0xFFFEF3C7), Offset(cx - s / 2f, cy - s / 2f), Offset(cx + s / 2f, cy + s / 2f), 3f)
            drawLine(Color(0xFFFEF3C7), Offset(cx + s / 2f, cy - s / 2f), Offset(cx - s / 2f, cy + s / 2f), 3f)
            drawRoundRect(
                color = Color(0xFF451A03),
                topLeft = Offset(cx - s / 2f, cy - s / 2f),
                size = Size(s, s),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(3f)
            )
        }
        ElementShape.ROTOR_BLADE -> {
            rotate(degrees = (angleRad * 180.0 / PI).toFloat(), pivot = Offset(cx, cy)) {
                val arms = if (def.id in listOf(30, 31)) 3 else 2
                for (a in 0 until arms) {
                    rotate(degrees = a * (180f / arms), pivot = Offset(cx, cy)) {
                        drawRoundRect(
                            color = baseColor,
                            topLeft = Offset(cx - r * 1.15f, cy - r * 0.18f),
                            size = Size(r * 2.3f, r * 0.36f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                }
                drawCircle(color = Color.White, radius = r * 0.28f, center = Offset(cx, cy))
            }
        }
        ElementShape.PORTAL_RING -> {
            drawCircle(color = baseColor.copy(alpha = 0.25f), radius = r * 1.1f, center = Offset(cx, cy))
            drawCircle(color = baseColor, radius = r * 0.85f, center = Offset(cx, cy), style = Stroke(7f))
            drawCircle(color = Color.White, radius = r * 0.45f, center = Offset(cx, cy), style = Stroke(3f))
        }
        ElementShape.TARGET_RING -> {
            drawCircle(color = baseColor, radius = r * 0.9f, center = Offset(cx, cy), style = Stroke(6f))
            drawCircle(color = Color.White, radius = r * 0.52f, center = Offset(cx, cy), style = Stroke(3f))
            drawCircle(color = baseColor, radius = r * 0.2f, center = Offset(cx, cy))
        }
        ElementShape.STAR_POWERUP -> {
            drawCircle(color = baseColor.copy(alpha = 0.28f), radius = r * 1.15f, center = Offset(cx, cy))
            val starPath = Path().apply {
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) r * 0.9f else r * 0.42f
                    val ang = (-PI / 2 + i * PI / 5).toFloat()
                    val sx = cx + cos(ang) * rad
                    val sy = cy + sin(ang) * rad
                    if (i == 0) moveTo(sx, sy) else lineTo(sx, sy)
                }
                close()
            }
            drawPath(starPath, color = baseColor)
            drawPath(starPath, color = Color.White, style = Stroke(2.5f))
        }
        ElementShape.COIN_DISC -> {
            drawCircle(color = baseColor, radius = r * 0.82f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFFEF08A), radius = r * 0.62f, center = Offset(cx, cy), style = Stroke(3f))
        }
        ElementShape.CANNON_TURRET -> {
            drawCircle(color = baseColor, radius = r * 0.85f, center = Offset(cx, cy))
            drawRoundRect(
                color = Color(0xFF94A3B8),
                topLeft = Offset(cx - r * 0.24f, cy - r * 1.1f),
                size = Size(r * 0.48f, r * 0.9f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawCircle(color = Color(0xFFF97316), radius = r * 0.3f, center = Offset(cx, cy))
        }
        ElementShape.VORTEX_SPIRAL -> {
            drawCircle(color = baseColor.copy(alpha = 0.22f), radius = r, center = Offset(cx, cy))
            drawCircle(color = baseColor, radius = r * 0.72f, center = Offset(cx, cy), style = Stroke(4f))
            drawCircle(color = Color.White, radius = r * 0.42f, center = Offset(cx, cy), style = Stroke(3f))
            drawCircle(color = baseColor, radius = r * 0.16f, center = Offset(cx, cy))
        }
    }
}

fun DrawScope.drawPlayerAndBall(snap: MatchSnapshot) {
    val w = size.width
    val h = size.height
    val minDim = minOf(w, h)

    // Player shadow & jersey
    val px = snap.playerX * w
    val py = snap.playerY * h
    val pr = 0.036f * minDim
    if (snap.shieldCharges > 0) {
        drawCircle(
            color = Color(0xFF3B82F6).copy(alpha = 0.35f),
            radius = pr * 1.55f,
            center = Offset(px, py)
        )
        drawCircle(
            color = Color(0xFF93C5FD),
            radius = pr * 1.55f,
            center = Offset(px, py),
            style = Stroke(3f)
        )
    }
    if (snap.speedBoostRemainingSec > 0f) {
        drawCircle(
            color = Color(0xFFFACC15).copy(alpha = 0.3f),
            radius = pr * 1.4f,
            center = Offset(px, py)
        )
    }
    drawCircle(color = Color.Black.copy(alpha = 0.3f), radius = pr, center = Offset(px + 2f, py + 4f))
    drawCircle(color = Color(0xFF2563EB), radius = pr, center = Offset(px, py))
    drawCircle(color = Color.White, radius = pr, center = Offset(px, py), style = Stroke(3.5f))
    drawCircle(color = Color(0xFFFDE68A), radius = pr * 0.44f, center = Offset(px, py))

    // Soccer ball
    val bx = snap.ballX * w
    val by = snap.ballY * h
    val br = 0.024f * minDim
    if (snap.fireShotActive) {
        drawCircle(color = Color(0xFFEF4444).copy(alpha = 0.42f), radius = br * 1.7f, center = Offset(bx, by))
    }
    drawCircle(color = Color.Black.copy(alpha = 0.28f), radius = br, center = Offset(bx + 2f, by + 3f))
    drawCircle(color = Color.White, radius = br, center = Offset(bx, by))
    drawCircle(color = Color(0xFF1E293B), radius = br * 0.36f, center = Offset(bx, by))
    drawCircle(color = Color(0xFF1E293B), radius = br, center = Offset(bx, by), style = Stroke(2.5f))
}

fun DrawScope.drawAimGuide(
    ballX: Float,
    ballY: Float,
    startX: Float,
    startY: Float,
    currX: Float,
    currY: Float
) {
    val w = size.width
    val h = size.height
    val dx = startX - currX
    val dy = startY - currY
    val dist = hypot(dx, dy)
    if (dist < 0.025f) return

    val bx = ballX * w
    val by = ballY * h
    val norm = dist.coerceAtLeast(0.001f)
    val length = (dist / 0.24f).coerceIn(0.3f, 1.25f) * 0.32f * minOf(w, h)
    val ex = bx + (dx / norm) * length
    val ey = by + (dy / norm) * length

    drawLine(
        color = Color(0xFFFACC15),
        start = Offset(bx, by),
        end = Offset(ex, ey),
        strokeWidth = 6f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
    )
    drawCircle(color = Color(0xFFFACC15), radius = 8f, center = Offset(ex, ey))
}
