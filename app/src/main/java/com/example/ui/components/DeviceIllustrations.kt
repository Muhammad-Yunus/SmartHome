package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.DeviceCategory

@Composable
fun DeviceProductIllustration(
    categoryKey: String,
    powerOn: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp
) {
    val category = DeviceCategory.fromKey(categoryKey)
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        when (category) {
            DeviceCategory.LAMP -> {
                // Thin hanging cord from top
                drawLine(
                    color = Color(0xFF1F2937),
                    start = Offset(w * 0.5f, 0f),
                    end = Offset(w * 0.5f, h * 0.34f),
                    strokeWidth = w * 0.032f
                )
                // Brass/silver socket cap
                drawRoundRect(
                    color = Color(0xFF374151),
                    topLeft = Offset(w * 0.43f, h * 0.30f),
                    size = Size(w * 0.14f, h * 0.08f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // Warm light glow beneath dome when ON
                if (powerOn) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x99FDE68A),
                                Color(0x33FBBF24),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.72f),
                            radius = w * 0.38f
                        ),
                        radius = w * 0.38f,
                        center = Offset(w * 0.5f, h * 0.72f)
                    )
                }
                // Matte black pendant dome shade
                val domePath = Path().apply {
                    moveTo(w * 0.44f, h * 0.36f)
                    lineTo(w * 0.56f, h * 0.36f)
                    cubicTo(w * 0.76f, h * 0.44f, w * 0.84f, h * 0.62f, w * 0.85f, h * 0.72f)
                    lineTo(w * 0.15f, h * 0.72f)
                    cubicTo(w * 0.16f, h * 0.62f, w * 0.24f, h * 0.44f, w * 0.44f, h * 0.36f)
                    close()
                }
                drawPath(
                    path = domePath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF111827), Color(0xFF374151), Color(0xFF0F172A)),
                        start = Offset(w * 0.18f, h * 0.35f),
                        end = Offset(w * 0.82f, h * 0.72f)
                    )
                )
                // Glowing bulb / inner diffuser rim
                drawOval(
                    color = if (powerOn) Color(0xFFFDE68A) else Color(0xFF6B7280),
                    topLeft = Offset(w * 0.24f, h * 0.68f),
                    size = Size(w * 0.52f, h * 0.08f)
                )
                drawCircle(
                    color = if (powerOn) Color(0xFFFFFBEB) else Color(0xFF9CA3AF),
                    radius = w * 0.075f,
                    center = Offset(w * 0.5f, h * 0.73f)
                )
            }

            DeviceCategory.VACUUM -> {
                // Sleek upright cordless vacuum cleaner
                // Floor shadow
                drawOval(
                    color = Color(0x1A000000),
                    topLeft = Offset(w * 0.22f, h * 0.86f),
                    size = Size(w * 0.56f, h * 0.08f)
                )
                // Handle grip
                drawLine(
                    color = Color(0xFF1F2937),
                    start = Offset(w * 0.48f, h * 0.10f),
                    end = Offset(w * 0.48f, h * 0.48f),
                    strokeWidth = w * 0.065f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF374151),
                    start = Offset(w * 0.44f, h * 0.10f),
                    end = Offset(w * 0.56f, h * 0.10f),
                    strokeWidth = w * 0.065f,
                    cap = StrokeCap.Round
                )
                // Main motor/canister body
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF1F2937), Color(0xFF4B5563), Color(0xFF111827))
                    ),
                    topLeft = Offset(w * 0.36f, h * 0.34f),
                    size = Size(w * 0.24f, h * 0.36f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                // Power indicator LED strip
                drawRoundRect(
                    color = if (powerOn) Color(0xFF38BDF8) else Color(0xFF6B7280),
                    topLeft = Offset(w * 0.46f, h * 0.40f),
                    size = Size(w * 0.04f, h * 0.12f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                // Suction nozzle base
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF374151), Color(0xFF111827))
                    ),
                    topLeft = Offset(w * 0.24f, h * 0.72f),
                    size = Size(w * 0.52f, h * 0.16f),
                    cornerRadius = CornerRadius(16f, 16f)
                )
                drawCircle(
                    color = Color(0xFF9CA3AF),
                    radius = w * 0.055f,
                    center = Offset(w * 0.30f, h * 0.80f)
                )
            }

            DeviceCategory.CCTV -> {
                // Mounting bracket base
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF9CA3AF), Color(0xFFE5E7EB), Color(0xFF6B7280))
                    ),
                    topLeft = Offset(w * 0.34f, h * 0.14f),
                    size = Size(w * 0.32f, h * 0.10f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Dark dome housing
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF4B5563), Color(0xFF111827)),
                        center = Offset(w * 0.42f, h * 0.44f),
                        radius = w * 0.34f
                    ),
                    radius = w * 0.30f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
                // Outer camera ring
                drawCircle(
                    color = Color(0xFF0B0F17),
                    radius = w * 0.20f,
                    center = Offset(w * 0.50f, h * 0.54f)
                )
                // Glass lens reflection
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF38BDF8), Color(0xFF1E3A8A), Color(0xFF090D16)),
                        center = Offset(w * 0.47f, h * 0.51f),
                        radius = w * 0.12f
                    ),
                    radius = w * 0.11f,
                    center = Offset(w * 0.50f, h * 0.54f)
                )
                // Status LED
                drawCircle(
                    color = if (powerOn) Color(0xFF22C55E) else Color(0xFFEF4444),
                    radius = w * 0.03f,
                    center = Offset(w * 0.64f, h * 0.42f)
                )
            }

            DeviceCategory.SPEAKER -> {
                // Soft base shadow
                drawOval(
                    color = Color(0x1A000000),
                    topLeft = Offset(w * 0.24f, h * 0.80f),
                    size = Size(w * 0.52f, h * 0.09f)
                )
                // Cylindrical speaker body
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0F172A))
                    ),
                    topLeft = Offset(w * 0.28f, h * 0.24f),
                    size = Size(w * 0.44f, h * 0.58f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                // Top bevel oval
                drawOval(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(w * 0.28f, h * 0.19f),
                    size = Size(w * 0.44f, h * 0.13f)
                )
                // Glowing cyan/blue LED top ring
                drawOval(
                    brush = Brush.horizontalGradient(
                        colors = if (powerOn) {
                            listOf(Color(0xFF38BDF8), Color(0xFF2575FC), Color(0xFF818CF8))
                        } else {
                            listOf(Color(0xFF475569), Color(0xFF64748B))
                        }
                    ),
                    topLeft = Offset(w * 0.30f, h * 0.21f),
                    size = Size(w * 0.40f, h * 0.09f),
                    style = Stroke(width = w * 0.03f)
                )
            }

            DeviceCategory.LIGHT -> {
                // Ceiling mount plate
                drawRoundRect(
                    color = Color(0xFF1F2937),
                    topLeft = Offset(w * 0.34f, h * 0.12f),
                    size = Size(w * 0.32f, h * 0.08f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                // Pivot arm
                drawLine(
                    color = Color(0xFF374151),
                    start = Offset(w * 0.50f, h * 0.20f),
                    end = Offset(w * 0.50f, h * 0.36f),
                    strokeWidth = w * 0.06f
                )
                if (powerOn) {
                    val beam = Path().apply {
                        moveTo(w * 0.34f, h * 0.62f)
                        lineTo(w * 0.68f, h * 0.46f)
                        lineTo(w * 0.84f, h * 0.88f)
                        lineTo(w * 0.20f, h * 0.88f)
                        close()
                    }
                    drawPath(
                        path = beam,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x88FDE68A), Color.Transparent)
                        )
                    )
                }
                // Cylindrical spotlight barrel
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF111827), Color(0xFF374151))
                    ),
                    topLeft = Offset(w * 0.30f, h * 0.32f),
                    size = Size(w * 0.40f, h * 0.30f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawCircle(
                    color = if (powerOn) Color(0xFFFEF08A) else Color(0xFF6B7280),
                    radius = w * 0.11f,
                    center = Offset(w * 0.56f, h * 0.53f)
                )
            }

            DeviceCategory.AIR_PURIFIER -> {
                // Base shadow
                drawOval(
                    color = Color(0x1A000000),
                    topLeft = Offset(w * 0.24f, h * 0.84f),
                    size = Size(w * 0.52f, h * 0.08f)
                )
                // Sleek rectangular purifier tower
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF1F2937), Color(0xFF374151), Color(0xFF111827))
                    ),
                    topLeft = Offset(w * 0.28f, h * 0.14f),
                    size = Size(w * 0.44f, h * 0.72f),
                    cornerRadius = CornerRadius(16f, 16f)
                )
                // Front recessed air intake screen
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(w * 0.34f, h * 0.22f),
                    size = Size(w * 0.32f, h * 0.44f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Status ring / glow
                drawCircle(
                    color = if (powerOn) Color(0xFF38BDF8) else Color(0xFF4B5563),
                    radius = w * 0.045f,
                    center = Offset(w * 0.50f, h * 0.76f)
                )
            }

            DeviceCategory.THERMOSTAT -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF334155), Color(0xFF0F172A))
                    ),
                    radius = w * 0.34f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
                drawCircle(
                    color = if (powerOn) Color(0xFF38BDF8) else Color(0xFF64748B),
                    radius = w * 0.24f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = w * 0.04f)
                )
            }
        }
    }
}

@Composable
fun SunCloudIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 54.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Sun glow & orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF3B0), Color(0xFFFFB020), Color(0xFFF59E0B)),
                center = Offset(w * 0.56f, h * 0.36f),
                radius = w * 0.25f
            ),
            radius = w * 0.22f,
            center = Offset(w * 0.58f, h * 0.38f)
        )

        // Fluffy 3D cloud foreground
        drawCircle(
            color = Color(0xFFF8FAFC),
            radius = w * 0.18f,
            center = Offset(w * 0.38f, h * 0.58f)
        )
        drawCircle(
            color = Color(0xFFFFFFFF),
            radius = w * 0.22f,
            center = Offset(w * 0.54f, h * 0.54f)
        )
        drawCircle(
            color = Color(0xFFE2E8F0),
            radius = w * 0.16f,
            center = Offset(w * 0.68f, h * 0.60f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White, Color(0xFFE2E8F0))
            ),
            topLeft = Offset(w * 0.22f, h * 0.54f),
            size = Size(w * 0.60f, h * 0.22f),
            cornerRadius = CornerRadius(30f, 30f)
        )
    }
}

@Composable
fun FourDotAssistantBadge(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Blue main dot
        drawCircle(color = Color(0xFF4285F4), radius = w * 0.26f, center = Offset(w * 0.34f, h * 0.38f))
        // Red dot
        drawCircle(color = Color(0xFFEA4335), radius = w * 0.14f, center = Offset(w * 0.72f, h * 0.30f))
        // Yellow dot
        drawCircle(color = Color(0xFFFBBC05), radius = w * 0.17f, center = Offset(w * 0.70f, h * 0.66f))
        // Green small dot
        drawCircle(color = Color(0xFF34A853), radius = w * 0.09f, center = Offset(w * 0.88f, h * 0.24f))
    }
}
