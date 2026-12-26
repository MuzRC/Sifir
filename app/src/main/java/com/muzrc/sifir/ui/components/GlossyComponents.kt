package com.muzrc.sifir.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muzrc.sifir.ui.theme.GlassTopRim
import com.muzrc.sifir.ui.theme.SapphireBorder
import com.muzrc.sifir.ui.theme.SapphireBorderBright
import com.muzrc.sifir.ui.theme.SapphireCardBottom
import com.muzrc.sifir.ui.theme.SapphireCardTop
import com.muzrc.sifir.ui.theme.SapphireCyan
import com.muzrc.sifir.ui.theme.SapphireDanger
import com.muzrc.sifir.ui.theme.SapphireDangerDarkBottom
import com.muzrc.sifir.ui.theme.SapphireDangerDarkTop
import com.muzrc.sifir.ui.theme.SapphireDeep
import com.muzrc.sifir.ui.theme.SapphireElectric
import com.muzrc.sifir.ui.theme.SapphireSurface
import com.muzrc.sifir.ui.theme.TextPrimary
import com.muzrc.sifir.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun FrostedGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SapphireBorder,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(SapphireCardTop, SapphireCardBottom)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (borderColor == SapphireBorder) GlassTopRim else borderColor,
                        borderColor
                    )
                ),
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GlossyPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 52.dp,
    fontSize: TextUnit = 15.sp,
    isDanger: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glossyPrimaryScale"
    )

    val bgBrush = if (isDanger) {
        Brush.verticalGradient(listOf(SapphireDangerDarkTop, SapphireDangerDarkBottom))
    } else {
        Brush.verticalGradient(listOf(SapphireElectric, SapphireDeep))
    }
    val borderBrush = if (isDanger) {
        Brush.verticalGradient(listOf(Color(0xBBFB7185), Color(0x66F43F5E)))
    } else {
        Brush.verticalGradient(listOf(Color(0x80BAE6FD), Color(0x3338BDF8)))
    }
    val glowColor = if (isDanger) Color(0x66F43F5E) else Color(0x660284C7)
    val contentColor = if (isDanger) Color(0xFFFFE4E6) else Color.White
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = glowColor,
                spotColor = glowColor
            )
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height * 0.42f)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x22FFFFFF), Color.Transparent)
                    )
                )
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isDanger) SapphireDanger else contentColor,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlossySecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 52.dp,
    fontSize: TextUnit = 15.sp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glossySecondaryScale"
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF162440), Color(0xFF0C1528))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(GlassTopRim, SapphireBorderBright)
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height * 0.4f)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x16FFFFFF), Color.Transparent)
                    )
                )
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SapphireCyan,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = TextPrimary,
                fontSize = fontSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlossyToggleButton(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    fontSize: TextUnit = 14.sp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glossyToggleScale"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .clip(shape)
            .background(
                if (checked) {
                    Brush.verticalGradient(listOf(SapphireElectric, SapphireDeep))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF111B30), Color(0xFF090F1E)))
                }
            )
            .border(
                width = 1.dp,
                brush = if (checked) {
                    Brush.verticalGradient(listOf(Color(0x88BAE6FD), Color(0x4438BDF8)))
                } else {
                    Brush.verticalGradient(listOf(Color(0x22FFFFFF), SapphireBorder))
                },
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height * 0.42f)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color(0x20FFFFFF), Color.Transparent))
                    )
            )
        }
        Text(
            text = label,
            color = if (checked) Color.White else TextSecondary,
            fontSize = fontSize,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun <T> GlossyDropdownBox(
    selectedLabel: String,
    options: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(12.dp)

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF162544), Color(0xFF0C1528)))
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(GlassTopRim, SapphireBorderBright)),
                    shape = shape
                )
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    expanded = true
                }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = selectedLabel,
                color = SapphireCyan,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = SapphireCyan,
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(SapphireSurface)
                .border(1.dp, SapphireBorderBright, RoundedCornerShape(10.dp))
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selectedValue
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) SapphireCyan else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = SapphireCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        if (value != selectedValue) {
                            onSelect(value)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun GlossyFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glossyFabScale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(58.dp)
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                ambientColor = SapphireElectric,
                spotColor = SapphireElectric
            )
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(SapphireCyan, SapphireDeep)))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(Color(0x99FFFFFF), Color(0x3338BDF8))),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(listOf(Color(0x30FFFFFF), Color.Transparent))
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun SleekSlider(
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val fraction = ((value - min).toFloat() / (max - min).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    fun updateFromX(x: Float) {
        val ratio = (x / widthPx).coerceIn(0f, 1f)
        val mapped = min + (ratio * (max - min)).roundToInt()
        if (mapped != value) {
            onValueChange(mapped.coerceIn(min, max))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .onSizeChanged { size -> widthPx = size.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(min, max) {
                detectTapGestures { offset -> updateFromX(offset.x) }
            }
            .pointerInput(min, max) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val trackHeight = 7.dp.toPx()
            val thumbRadius = 11.dp.toPx()
            val pad = thumbRadius
            val usableWidth = (size.width - pad * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val thumbX = pad + usableWidth * fraction

            drawRoundRect(
                color = Color(0xFF17233B),
                topLeft = Offset(pad, centerY - trackHeight / 2f),
                size = Size(usableWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )

            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(SapphireDeep, SapphireElectric, SapphireCyan),
                    startX = pad,
                    endX = thumbX.coerceAtLeast(pad + 1f)
                ),
                topLeft = Offset(pad, centerY - trackHeight / 2f),
                size = Size((thumbX - pad).coerceAtLeast(0f), trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )

            drawCircle(
                color = Color(0x4438BDF8),
                radius = thumbRadius + 5.dp.toPx(),
                center = Offset(thumbX, centerY)
            )

            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White, SapphireCyan),
                    startY = centerY - thumbRadius,
                    endY = centerY + thumbRadius
                ),
                radius = thumbRadius,
                center = Offset(thumbX, centerY)
            )

            drawCircle(
                color = SapphireDeep,
                radius = 4.dp.toPx(),
                center = Offset(thumbX, centerY)
            )
        }
    }
}
