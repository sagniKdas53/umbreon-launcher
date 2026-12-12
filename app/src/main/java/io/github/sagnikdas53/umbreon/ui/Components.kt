package io.github.sagnikdas53.umbreon.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.defaultMinSize
import io.github.sagnikdas53.umbreon.data.BadgeStyle
import io.github.sagnikdas53.umbreon.data.AppEntry
import io.github.sagnikdas53.umbreon.data.ClockFormat
import io.github.sagnikdas53.umbreon.data.IconSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.Rect as AndroidRect

/** Draws a cached app icon, loading it off the main thread the first time it is seen. */
@Composable
fun AppIcon(entry: AppEntry, spec: IconSpec, modifier: Modifier = Modifier) {
    val cache = LocalIconCache.current
    val revision = cache.revision
    var bitmap by remember(entry.key, entry.version, spec, entry.iconOverride, revision) {
        mutableStateOf(cache.peek(entry, spec))
    }

    LaunchedEffect(entry.key, entry.version, spec, entry.iconOverride, revision) {
        if (bitmap == null) bitmap = cache.load(entry, spec)
    }

    val image = bitmap
    if (image == null) {
        // Reserve the space so the grid never reflows once icons arrive.
        Box(modifier)
    } else {
        Image(bitmap = image, contentDescription = null, modifier = modifier)
    }
}

/** An app icon with its unread badge, if badges are on and the app has any. */
@Composable
fun BadgedIcon(entry: AppEntry, spec: IconSpec, iconSizeDp: Int) {
    val badges = LocalBadges.current
    val count = badges.countFor(entry)
    Box(Modifier.size(iconSizeDp.dp)) {
        AppIcon(entry, spec, Modifier.size(iconSizeDp.dp))
        if (count > 0) {
            val dot = badges.style == BadgeStyle.DOT
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .then(if (dot) Modifier.size((iconSizeDp * 0.24f).dp) else Modifier.defaultMinSize(18.dp, 18.dp))
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .padding(horizontal = if (dot) 0.dp else 4.dp),
            ) {
                if (!dot) {
                    Text(
                        text = if (count > 99) "99+" else count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Where a tile is on screen, worked out only when it is tapped.
 *
 * Tiles used to copy their bounds into state from onGloballyPositioned, which runs for every
 * visible tile on every frame the drawer moves. Keeping the coordinates and asking them on demand
 * costs nothing while the drawer is being dragged.
 */
class BoundsHolder {
    internal var coordinates: LayoutCoordinates? = null

    fun rect(): AndroidRect {
        val c = coordinates?.takeIf { it.isAttached } ?: return AndroidRect()
        val r = c.boundsInWindow()
        return AndroidRect(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
    }
}

@Composable
fun rememberBounds(): BoundsHolder = remember { BoundsHolder() }

/** onPlaced, unlike onGloballyPositioned, does not run when only an ancestor moves. */
fun Modifier.trackBounds(holder: BoundsHolder): Modifier = onPlaced { holder.coordinates = it }

/** An icon with an optional label, reporting its on-screen bounds so app opens can animate. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    entry: AppEntry,
    spec: IconSpec,
    iconSizeDp: Int,
    showLabel: Boolean,
    onClick: (AndroidRect) -> Unit,
    onLongClick: (AndroidRect) -> Unit,
    modifier: Modifier = Modifier,
    labelColor: Color = LocalContentColor.current,
    labelShadow: Boolean = false,
) {
    val bounds = rememberBounds()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .trackBounds(bounds)
            .combinedClickable(
                onClick = { onClick(bounds.rect()) },
                onLongClick = { onLongClick(bounds.rect()) },
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
    ) {
        BadgedIcon(entry, spec, iconSizeDp)
        if (showLabel) {
            val isNew = entry.key.serialize() in LocalNewApps.current
            Text(
                text = if (isNew) "• ${entry.label}" else entry.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    shadow = if (labelShadow) {
                        Shadow(color = Color.Black.copy(alpha = 0.65f), offset = Offset(0f, 1f), blurRadius = 4f)
                    } else {
                        null
                    }
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The system delivers [Intent.ACTION_TIME_TICK] once a minute to registered receivers only,
 * which is exactly the cadence a clock needs -- no polling, no wakelocks.
 */
@Composable
fun rememberCurrentTime(): Long {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                now = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
        now = System.currentTimeMillis()
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return now
}

@Composable
fun ClockPanel(
    showClock: Boolean,
    showDate: Boolean,
    format: ClockFormat,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!showClock && !showDate) return

    val context = LocalContext.current
    val now = rememberCurrentTime()
    val locale = Locale.getDefault()

    val use24Hour = when (format) {
        ClockFormat.SYSTEM -> android.text.format.DateFormat.is24HourFormat(context)
        ClockFormat.H12 -> false
        ClockFormat.H24 -> true
    }
    val timePattern = if (use24Hour) "HH:mm" else "h:mm"
    val datePattern = remember(locale) {
        android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEEMMMMd")
    }

    val time = remember(now, timePattern, locale) {
        SimpleDateFormat(timePattern, locale).format(Date(now))
    }
    val date = remember(now, datePattern, locale) {
        SimpleDateFormat(datePattern, locale).format(Date(now))
    }

    Column(
        horizontalAlignment = Alignment.Start,
        modifier = modifier,
    ) {
        if (showClock) {
            Text(
                text = time,
                style = MaterialTheme.typography.displayMedium.copy(
                    shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 2f), 8f)
                ),
                color = Color.White,
                modifier = Modifier
                    .clickableNoRipple(onClockClick)
                    .padding(horizontal = 4.dp),
            )
        }
        if (showDate) {
            Text(
                text = date,
                style = MaterialTheme.typography.titleMedium.copy(
                    shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 1f), 6f)
                ),
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier
                    .clickableNoRipple(onDateClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

/** Taps on wallpaper text should not paint a ripple over the wallpaper. */
@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
}
