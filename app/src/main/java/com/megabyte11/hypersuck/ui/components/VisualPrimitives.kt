package com.megabyte11.hypersuck.ui.components

import android.content.Context
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.megabyte11.hypersuck.core.i18n.tr
import com.megabyte11.hypersuck.ui.theme.ObsidianColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-memory LRU cache for real Android app icons loaded off the UI thread.
 * Keeps LazyColumn scrolling at a rock-solid 120 FPS.
 */
private object AppIconMemoryCache {
    private val cache = LruCache<String, ImageBitmap>(180)
    private val missing = mutableSetOf<String>()

    fun get(pkg: String): ImageBitmap? = synchronized(cache) { cache.get(pkg) }
    fun isKnownMissing(pkg: String): Boolean = synchronized(missing) { pkg in missing }

    fun put(pkg: String, bmp: ImageBitmap?) {
        if (bmp != null) {
            synchronized(cache) { cache.put(pkg, bmp) }
        } else {
            synchronized(missing) { missing.add(pkg) }
        }
    }
}

private suspend fun loadAppIconBitmap(context: Context, packageName: String, pxSize: Int = 96): ImageBitmap? {
    AppIconMemoryCache.get(packageName)?.let { return it }
    if (AppIconMemoryCache.isKnownMissing(packageName)) return null
    return withContext(Dispatchers.IO) {
        val loaded = runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(width = pxSize, height = pxSize).asImageBitmap()
        }.getOrNull()
        AppIconMemoryCache.put(packageName, loaded)
        loaded
    }
}

/**
 * Renders the real installed Android app icon with graceful fallback badge for
 * uninstalled or headless system stubs. Provides instant visual anchoring.
 */
@Composable
fun RealAppIcon(
    packageName: String,
    fallbackIcon: ImageVector = Icons.Rounded.Android,
    accent: Color = ObsidianColors.CyanNeon,
    size: Dp = 44.dp
) {
    val context = LocalContext.current
    var bitmap by remember(packageName) { mutableStateOf(AppIconMemoryCache.get(packageName)) }

    LaunchedEffect(packageName) {
        if (bitmap == null && !AppIconMemoryCache.isKnownMissing(packageName)) {
            bitmap = loadAppIconBitmap(context, packageName)
        }
    }

    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(
                if (bitmap != null) ObsidianColors.BgDeep.copy(alpha = 0.5f)
                else accent.copy(alpha = 0.14f)
            )
            .border(
                width = 1.dp,
                color = if (bitmap != null) ObsidianColors.BorderSubtle.copy(alpha = 0.65f) else accent.copy(alpha = 0.4f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

/**
 * Consistent left-aligned semantic icon anchor (Dual-Coding & Preattentive Processing).
 */
@Composable
fun LeadingIconBadge(
    icon: ImageVector,
    accent: Color,
    size: Dp = 38.dp,
    active: Boolean = true
) {
    val bgColor by animateColorAsState(
        targetValue = accent.copy(alpha = if (active) 0.18f else 0.08f),
        animationSpec = HyperMotion.ColorSpec,
        label = "badgeBg"
    )
    val borderColor by animateColorAsState(
        targetValue = accent.copy(alpha = if (active) 0.48f else 0.22f),
        animationSpec = HyperMotion.ColorSpec,
        label = "badgeBorder"
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) accent else ObsidianColors.TextMuted,
        animationSpec = HyperMotion.ColorSpec,
        label = "badgeTint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (active) 1f else 0.94f,
        animationSpec = HyperMotion.PressSpring,
        label = "badgeScale"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            }
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

data class SegmentOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val accent: Color = ObsidianColors.CyanNeon,
    val badgeCount: Int? = null
)

/**
 * 100% symmetrical full-width segmented capsule bar with smooth sliding active indicator.
 */
@Composable
fun <T> ObsidianSegmentedBar(
    options: List<SegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false
) {
    if (options.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val rawIndex = options.indexOfFirst { it.value == selected }
    val hasSelection = rawIndex >= 0
    val safeIndex = rawIndex.coerceAtLeast(0)
    val barHeight = if (compact) 36.dp else 48.dp
    val activeAccent by animateColorAsState(
        targetValue = options[safeIndex].accent,
        animationSpec = HyperMotion.ColorSpec,
        label = "segActiveAccent"
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (hasSelection) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "segIndicatorAlpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianColors.BgDeep.copy(alpha = 0.85f))
            .border(1.dp, ObsidianColors.BorderSubtle.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(3.dp)
    ) {
        val slotWidth = maxWidth / options.size
        val pillOffset by animateDpAsState(
            targetValue = slotWidth * safeIndex,
            animationSpec = HyperMotion.SlideSpring,
            label = "segSlideOffset"
        )

        // Single sliding glowing indicator behind options (hidden when selected is absent)
        if (indicatorAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(slotWidth)
                    .height(barHeight)
                    .graphicsLayer { alpha = indicatorAlpha }
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                activeAccent.copy(alpha = 0.25f),
                                activeAccent.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .border(1.dp, activeAccent.copy(alpha = 0.70f), RoundedCornerShape(11.dp))
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { opt ->
                val isSelected = opt.value == selected
                val fg by animateColorAsState(
                    targetValue = if (isSelected) opt.accent else ObsidianColors.TextSecondary,
                    animationSpec = HyperMotion.ColorSpec,
                    label = "segFg"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.10f else 1f,
                    animationSpec = HyperMotion.PressSpring,
                    label = "segIconScale"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelect(opt.value)
                        }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (compact) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (opt.icon != null) {
                                Icon(
                                    imageVector = opt.icon,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                        .size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = opt.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (opt.icon != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = opt.icon,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                            .size(16.dp)
                                    )
                                    if (opt.badgeCount != null && opt.badgeCount > 0) {
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "${opt.badgeCount}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = fg
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                            }
                            Text(
                                text = opt.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean human-readable status pill with smooth color transitions.
 */
@Composable
fun StatusPill(
    label: String,
    accent: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = accent.copy(alpha = 0.14f),
        animationSpec = HyperMotion.ColorSpec,
        label = "pillBg"
    )
    val border by animateColorAsState(
        targetValue = accent.copy(alpha = 0.38f),
        animationSpec = HyperMotion.ColorSpec,
        label = "pillBorder"
    )
    val fg by animateColorAsState(
        targetValue = accent,
        animationSpec = HyperMotion.ColorSpec,
        label = "pillFg"
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.8.dp, border, CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Compact circular icon-only badge for secondary flags so card status rows never wrap.
 */
@Composable
fun MicroIconBadge(
    icon: ImageVector,
    accent: Color,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .border(0.8.dp, accent.copy(alpha = 0.38f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(12.dp)
        )
    }
}

/**
 * Left-to-right horizontal shimmer skeleton card that mirrors real list geometry
 * to eliminate perceived lag and layout shifts during Shizuku audits.
 */
@Composable
fun ShimmerSkeletonCard(
    showBottomBar: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            ObsidianColors.SurfaceGlass,
            ObsidianColors.CobaltElectric.copy(alpha = 0.18f),
            ObsidianColors.SurfaceGlass
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 300f, 120f)
    )

    ObsidianGlassCard(accentBorder = ObsidianColors.BorderSubtle.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(brush)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
            }
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(brush)
            )
        }
        if (showBottomBar) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(brush)
            )
        }
    }
}

@Composable
fun ObsidianSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    accent: Color = ObsidianColors.CyanNeon
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                fontSize = 13.sp,
                color = ObsidianColors.TextMuted
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr("clear_search"),
                        tint = ObsidianColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accent.copy(alpha = 0.7f),
            unfocusedBorderColor = ObsidianColors.BorderSubtle.copy(alpha = 0.65f),
            focusedContainerColor = ObsidianColors.SurfaceGlass,
            unfocusedContainerColor = ObsidianColors.SurfaceGlass,
            focusedTextColor = ObsidianColors.TextPrimary,
            unfocusedTextColor = ObsidianColors.TextPrimary,
            cursorColor = accent
        )
    )
}
