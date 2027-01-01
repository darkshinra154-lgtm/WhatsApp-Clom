package com.example.whatsapp.presentation.chatscreen.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Forward
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.BubbleStyle
import com.example.whatsapp.models.ChatWallpaper
import com.example.whatsapp.models.Message
import com.example.whatsapp.models.MessageStatus
import com.example.whatsapp.models.MessageType
import com.example.whatsapp.ui.theme.LocalBubblePalette
import com.example.whatsapp.ui.theme.LocalBubbleStyle
import com.example.whatsapp.ui.theme.LocalThemePreference
import com.example.whatsapp.ui.theme.QuoteAccentBlue
import com.example.whatsapp.ui.theme.QuoteAccentGreen
import com.example.whatsapp.ui.theme.ReadTickBlue
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Custom WhatsApp-inspired Bezier tailed bubble shape.
 * Adapts automatically to outgoing vs incoming AND RTL vs LTR layout directions.
 */
class TailedBubbleShape(
    private val isSentByMe: Boolean,
    private val showTail: Boolean,
    private val cornerRadiusDp: Float = 16f,
    private val tailWidthDp: Float = 8f,
    private val tailHeightDp: Float = 10f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = with(density) { cornerRadiusDp.dp.toPx() }.coerceAtMost(size.minDimension / 2f)
        val tw = if (showTail) with(density) { tailWidthDp.dp.toPx() } else 0f
        val th = if (showTail) with(density) { tailHeightDp.dp.toPx() } else 0f
        val tailOnRight = if (layoutDirection == LayoutDirection.Ltr) isSentByMe else !isSentByMe

        val path = Path().apply {
            val left = if (!tailOnRight) tw else 0f
            val right = if (tailOnRight) size.width - tw else size.width
            val top = 0f
            val bottom = size.height

            // Start top-left corner
            moveTo(left + r, top)
            // Top edge
            lineTo(right - r, top)
            // Top-right corner
            quadraticTo(right, top, right, top + r)

            if (tailOnRight && showTail) {
                // Down to tail curve
                lineTo(right, bottom - th)
                quadraticTo(right, bottom - 2f, size.width, bottom)
                quadraticTo(right - tw * 0.35f, bottom, right - r, bottom)
            } else {
                lineTo(right, bottom - r)
                quadraticTo(right, bottom, right - r, bottom)
            }

            // Bottom edge
            lineTo(left + r, bottom)

            if (!tailOnRight && showTail) {
                quadraticTo(tw * 0.35f, bottom, 0f, bottom)
                quadraticTo(left, bottom - 2f, left, bottom - th)
            } else {
                quadraticTo(left, bottom, left, bottom - r)
            }

            // Left edge back to top-left
            lineTo(left, top + r)
            quadraticTo(left, top, left + r, top)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun ChatWallpaperBackground(
    wallpaper: ChatWallpaper,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = LocalThemePreference.current
    val (bgColor, patternColor) = remember(wallpaper, isDark) {
        when (wallpaper) {
            ChatWallpaper.CLASSIC -> if (isDark) {
                Color(0xFF0B141A) to Color(0xFF18262E)
            } else {
                Color(0xFFEFEAE2) to Color(0xFFE2DBCE)
            }
            ChatWallpaper.EMERALD -> if (isDark) {
                Color(0xFF081B16) to Color(0xFF103128)
            } else {
                Color(0xFFE3F4EC) to Color(0xFFCEE8DC)
            }
            ChatWallpaper.MIDNIGHT -> if (isDark) {
                Color(0xFF0D111D) to Color(0xFF1A2238)
            } else {
                Color(0xFFE6EAF5) to Color(0xFFD5DCF0)
            }
            ChatWallpaper.OCEAN -> if (isDark) {
                Color(0xFF071923) to Color(0xFF0E2C3E)
            } else {
                Color(0xFFE1F1F8) to Color(0xFFCDE5F0)
            }
            ChatWallpaper.SAND -> if (isDark) {
                Color(0xFF1C1611) to Color(0xFF2D231B)
            } else {
                Color(0xFFF6EFE6) to Color(0xFFEADFCC)
            }
            ChatWallpaper.MINIMAL -> if (isDark) {
                Color(0xFF0F1419) to Color.Transparent
            } else {
                Color(0xFFF7F8FA) to Color.Transparent
            }
        }
    }

    Box(modifier = modifier.background(bgColor)) {
        if (patternColor != Color.Transparent) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 76.dp.toPx()
                val cols = (size.width / step).toInt() + 2
                val rows = (size.height / step).toInt() + 2
                for (row in 0 until rows) {
                    for (col in 0 until cols) {
                        val offsetX = if (row % 2 == 0) 0f else step / 2f
                        val cx = col * step + offsetX
                        val cy = row * step
                        // Subtle alternating chat motif (dot, rounded bubble glyph, ring)
                        when ((row + col) % 3) {
                            0 -> drawRoundRect(
                                color = patternColor.copy(alpha = 0.5f),
                                topLeft = Offset(cx - 8f, cy - 6f),
                                size = Size(16f, 11f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            1 -> drawCircle(
                                color = patternColor.copy(alpha = 0.45f),
                                radius = 4.5f,
                                center = Offset(cx, cy)
                            )
                            else -> drawLine(
                                color = patternColor.copy(alpha = 0.4f),
                                start = Offset(cx - 6f, cy - 4f),
                                end = Offset(cx + 6f, cy + 4f),
                                strokeWidth = 2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
        content()
    }
}

@Composable
fun DateSeparatorPill(label: String) {
    val isDark = LocalThemePreference.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isDark) Color(0xFF1F2C33).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.9f),
            tonalElevation = 1.dp,
            shadowElevation = 1.dp
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun SystemNoticePill(text: String) {
    val isDark = LocalThemePreference.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isDark) Color(0xFF1A252C).copy(alpha = 0.88f) else Color(0xFFFFF8DC).copy(alpha = 0.92f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun RichMessageBubble(
    message: Message,
    isSentByMe: Boolean,
    showTail: Boolean,
    showSenderName: Boolean,
    voicePlayer: VoicePlayerHelper,
    onLongPress: () -> Unit,
    onSwipeReply: () -> Unit,
    onReplyQuoteClick: (String) -> Unit,
    onReactionClick: (String) -> Unit,
    onVotePoll: (String) -> Unit,
    onRsvpEvent: (String) -> Unit,
    onHideTranslation: () -> Unit,
    onOpenViewOnce: (Message) -> Unit = {}
) {
    if (message.type == MessageType.SYSTEM) {
        SystemNoticePill(text = message.message)
        return
    }

    val isDark = LocalThemePreference.current
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val layoutDirection = LocalLayoutDirection.current
    val colorScheme = MaterialTheme.colorScheme

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(stiffness = 600f),
        label = "swipe_reply_offset"
    )

    val bubblePalette = LocalBubblePalette.current
    val bubbleStyle = LocalBubbleStyle.current

    val bubbleShape: Shape = remember(isSentByMe, showTail, bubbleStyle) {
        when (bubbleStyle) {
            BubbleStyle.CLASSIC_TAIL -> TailedBubbleShape(isSentByMe = isSentByMe, showTail = showTail)
            BubbleStyle.GRADIENT -> RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isSentByMe) 20.dp else 6.dp,
                bottomEnd = if (isSentByMe) 6.dp else 20.dp
            )
            BubbleStyle.GLASS_OUTLINE -> RoundedCornerShape(18.dp)
        }
    }

    val bubbleBrush = remember(isSentByMe, bubblePalette, bubbleStyle, isDark) {
        when {
            bubbleStyle == BubbleStyle.GLASS_OUTLINE -> {
                val base = if (isSentByMe) bubblePalette.outgoingStart else bubblePalette.incoming
                Brush.linearGradient(
                    listOf(base.copy(alpha = if (isDark) 0.52f else 0.72f), base.copy(alpha = if (isDark) 0.36f else 0.55f))
                )
            }
            isSentByMe -> Brush.linearGradient(listOf(bubblePalette.outgoingStart, bubblePalette.outgoingEnd))
            else -> Brush.linearGradient(listOf(bubblePalette.incoming, bubblePalette.incoming))
        }
    }

    val bubbleBorderColor = remember(bubbleStyle, bubblePalette, isSentByMe, isDark) {
        if (bubbleStyle == BubbleStyle.GLASS_OUTLINE) {
            if (isSentByMe) bubblePalette.accent.copy(alpha = 0.6f)
            else if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f)
        } else {
            if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
        }
    }

    val textColor = if (isSentByMe) bubblePalette.outgoingText else bubblePalette.incomingText
    val metaColor = bubblePalette.metaColor
    val alignment = if (isSentByMe) Alignment.End else Alignment.Start
    val tailPadStart = if (!isSentByMe && showTail && bubbleStyle == BubbleStyle.CLASSIC_TAIL) 8.dp else 0.dp
    val tailPadEnd = if (isSentByMe && showTail && bubbleStyle == BubbleStyle.CLASSIC_TAIL) 8.dp else 0.dp

    val entrance = remember(message.id) { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(message.id) { entrance.value = true }
    val enterScale by animateFloatAsState(
        targetValue = if (entrance.value) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bubble_enter_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = enterScale
                scaleY = enterScale
                alpha = enterScale.coerceIn(0.6f, 1f)
            }
            .padding(vertical = if (showTail) 3.dp else 1.dp)
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (kotlin.math.abs(dragOffsetX) > 64f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwipeReply()
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        val allow = if (layoutDirection == LayoutDirection.Ltr) dragAmount > 0 || dragOffsetX > 0 else dragAmount < 0 || dragOffsetX < 0
                        if (allow) {
                            dragOffsetX = (dragOffsetX + dragAmount * 0.65f).coerceIn(-110f, 110f)
                        }
                    }
                )
            },
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .padding(horizontal = 6.dp)
        ) {
            if (kotlin.math.abs(dragOffsetX) > 22f) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Reply,
                    contentDescription = strings.reply,
                    tint = colorScheme.primary,
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.CenterStart)
                        .offset(x = (-28).dp)
                )
            }

            Box(
                modifier = Modifier
                    .widthIn(min = 96.dp, max = 296.dp)
                    .shadow(
                        elevation = if (isDark) 1.dp else 1.5.dp,
                        shape = bubbleShape,
                        clip = false
                    )
                    .clip(bubbleShape)
                    .background(brush = bubbleBrush)
                    .border(
                        width = if (bubbleStyle == BubbleStyle.GLASS_OUTLINE) 1.dp else 0.5.dp,
                        color = bubbleBorderColor,
                        shape = bubbleShape
                    )
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPress()
                        }
                    )
                    .animateContentSize()
                    .padding(
                        start = 11.dp + tailPadStart,
                        end = 11.dp + tailPadEnd,
                        top = 7.dp,
                        bottom = 6.dp
                    )
            ) {
                Column {
                    // Forwarded tag
                    if (message.isForwarded) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Forward,
                                contentDescription = null,
                                tint = metaColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.forwarded,
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                color = metaColor
                            )
                        }
                    }

                    // Group sender name
                    if (showSenderName && !isSentByMe && message.senderName.isNotBlank()) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = QuoteAccentBlue,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    // Reply quote box
                    if (!message.replyToId.isNullOrBlank() && !message.replyToText.isNullOrBlank()) {
                        Surface(
                            onClick = { onReplyQuoteClick(message.replyToId) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDark) Color.Black.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.06f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 5.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .height(42.dp)
                                        .background(if (isSentByMe) QuoteAccentGreen else QuoteAccentBlue)
                                )
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = message.replyToSender.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSentByMe) QuoteAccentGreen else QuoteAccentBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = message.replyToText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = metaColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Deleted tombstone
                    if (message.isDeletedForEveryone) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Block,
                                contentDescription = null,
                                tint = metaColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.messageDeleted,
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = metaColor
                            )
                        }
                    } else {
                        when (message.type) {
                            MessageType.IMAGE -> {
                                if (message.isViewOnce) {
                                    Surface(
                                        color = if (isDark) Color.Black.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.06f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !message.isViewedOnce) {
                                                onOpenViewOnce(message)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (message.isViewedOnce) metaColor.copy(alpha = 0.25f) else colorScheme.primary,
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "1",
                                                        color = if (message.isViewedOnce) metaColor else Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (message.isViewedOnce) strings.opened else strings.tapToViewOnce,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontStyle = if (message.isViewedOnce) FontStyle.Italic else FontStyle.Normal,
                                                color = if (message.isViewedOnce) metaColor else textColor
                                            )
                                        }
                                    }
                                } else if (!message.mediaUri.isNullOrBlank()) {
                                    var showFullImage by remember { mutableStateOf(false) }
                                    Image(
                                        painter = rememberAsyncImagePainter(message.mediaUri),
                                        contentDescription = strings.photoVideo,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showFullImage = true }
                                    )
                                    if (showFullImage) {
                                        FullscreenImageViewerDialog(
                                            imageUri = message.mediaUri,
                                            caption = message.message,
                                            onDismiss = { showFullImage = false }
                                        )
                                    }
                                    if (message.message.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = formatRichText(message.message),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = textColor
                                        )
                                    }
                                }
                            }

                            MessageType.VOICE -> {
                                VoiceMessageContent(
                                    mediaUri = message.mediaUri,
                                    durationSec = message.voiceDurationSec,
                                    isSentByMe = isSentByMe,
                                    textColor = textColor,
                                    metaColor = metaColor,
                                    voicePlayer = voicePlayer
                                )
                            }

                            MessageType.DOCUMENT -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isDark) Color.Black.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.05f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colorScheme.primary.copy(alpha = 0.16f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Description,
                                                contentDescription = null,
                                                tint = colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = message.documentName ?: strings.document,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.document,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = metaColor
                                        )
                                    }
                                }
                            }

                            MessageType.POLL -> {
                                PollMessageContent(
                                    question = message.pollQuestion ?: message.message,
                                    options = message.pollOptions,
                                    votes = message.pollVotes,
                                    textColor = textColor,
                                    metaColor = metaColor,
                                    onVote = onVotePoll
                                )
                            }

                            MessageType.EVENT -> {
                                EventMessageContent(
                                    title = message.eventTitle ?: message.message,
                                    date = message.eventDate.orEmpty(),
                                    location = message.eventLocation.orEmpty(),
                                    rsvps = message.eventRsvps,
                                    textColor = textColor,
                                    metaColor = metaColor,
                                    onRsvp = onRsvpEvent
                                )
                            }

                            MessageType.CONTACT -> {
                                Surface(
                                    color = if (isDark) Color.Black.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.05f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = (message.contactName ?: "?").take(1).uppercase(),
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = message.contactName ?: strings.contactCard,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textColor
                                            )
                                            if (!message.contactPhone.isNullOrBlank()) {
                                                Text(
                                                    text = message.contactPhone,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = metaColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            MessageType.LOCATION -> {
                                Surface(
                                    color = if (isDark) Color.Black.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.05f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "📍 ${message.locationLabel ?: strings.location}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        if (!message.locationCoords.isNullOrBlank()) {
                                            Text(
                                                text = message.locationCoords,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = metaColor
                                            )
                                        }
                                    }
                                }
                            }

                            MessageType.PRODUCT -> {
                                Surface(
                                    color = if (isDark) Color.Black.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.05f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "🛍 ${message.productName ?: strings.catalog}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        Text(
                                            text = "${"%.2f".format(message.productPrice)} ${message.productCurrency}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colorScheme.primary
                                        )
                                        if (message.message.isNotBlank()) {
                                            Text(
                                                text = message.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = metaColor
                                            )
                                        }
                                    }
                                }
                            }

                            MessageType.STICKER -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = message.stickerEmoji ?: message.message.ifBlank { "✨" },
                                        fontSize = 64.sp
                                    )
                                }
                            }

                            else -> {
                                Text(
                                    text = formatRichText(message.message),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = textColor
                                )
                            }
                        }

                        // Translated text block
                        if (!message.translatedText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = metaColor.copy(alpha = 0.35f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Translate,
                                        contentDescription = null,
                                        tint = QuoteAccentGreen,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = message.translatedLang?.uppercase().orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QuoteAccentGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = strings.hideTranslation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = metaColor,
                                    modifier = Modifier.clickable { onHideTranslation() }
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = message.translatedText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColor.copy(alpha = 0.92f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Metadata row: pinned / starred / edited / time / status checkmarks
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (message.isPinned) {
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = strings.pinnedMessage,
                                tint = metaColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        if (message.isStarred) {
                            Icon(
                                imageVector = Icons.Outlined.Star,
                                contentDescription = strings.starMessage,
                                tint = Color(0xFFFFB300),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        if (message.isEdited && !message.isDeletedForEveryone) {
                            Text(
                                text = strings.edited,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = metaColor
                            )
                        }
                        Text(
                            text = formatClockTime(message.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.5.sp,
                            color = metaColor
                        )
                        if (isSentByMe && !message.isDeletedForEveryone) {
                            MessageStatusIcon(status = message.status, tint = metaColor)
                        }
                    }
                }
            }
        }

        // Reaction pills row
        if (message.reactions.isNotEmpty() && !message.isDeletedForEveryone) {
            FlowRow(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .offset(y = (-6).dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                message.reactions.forEach { (emoji, users) ->
                    val reactedByMe = users.contains("me")
                    Surface(
                        onClick = { onReactionClick(emoji) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (reactedByMe) colorScheme.primary.copy(alpha = 0.2f) else colorScheme.surface,
                        border = BorderStroke(
                            0.7.dp,
                            if (reactedByMe) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.12f)
                        ),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = emoji, fontSize = 13.sp)
                            if (users.size > 1) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${users.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageStatusIcon(status: MessageStatus, tint: Color) {
    when (status) {
        MessageStatus.PENDING, MessageStatus.SENDING -> Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = status.name,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        MessageStatus.SENT -> Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = status.name,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        MessageStatus.DELIVERED -> Icon(
            imageVector = Icons.Outlined.DoneAll,
            contentDescription = status.name,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        MessageStatus.READ, MessageStatus.PLAYED -> Icon(
            imageVector = Icons.Outlined.DoneAll,
            contentDescription = status.name,
            tint = ReadTickBlue,
            modifier = Modifier.size(14.dp)
        )
        MessageStatus.FAILED -> Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = status.name,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun VoiceMessageContent(
    mediaUri: String?,
    durationSec: Int,
    isSentByMe: Boolean,
    textColor: Color,
    metaColor: Color,
    voicePlayer: VoicePlayerHelper
) {
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(1.0f) }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            progress = voicePlayer.currentProgress()
            delay(100)
        }
    }

    val bars = remember { listOf(0.35f, 0.7f, 0.45f, 0.9f, 0.6f, 0.8f, 0.5f, 0.95f, 0.4f, 0.75f, 0.55f, 0.65f, 0.85f, 0.45f, 0.7f) }
    val activeColor = if (isSentByMe) QuoteAccentGreen else QuoteAccentBlue

    Row(
        modifier = Modifier.widthIn(min = 210.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                if (!mediaUri.isNullOrBlank()) {
                    isPlaying = voicePlayer.playOrPause(
                        path = mediaUri,
                        speed = speed,
                        onProgress = { progress = it },
                        onCompleted = {
                            isPlaying = false
                            progress = 0f
                        }
                    )
                }
            }
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = activeColor,
                modifier = Modifier.size(28.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                bars.forEachIndexed { idx, amp ->
                    val frac = (idx + 1).toFloat() / bars.size.toFloat()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((22f * amp).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .clickable {
                                progress = frac
                                voicePlayer.seekTo(frac)
                            }
                            .background(if (frac <= progress) activeColor else metaColor.copy(alpha = 0.4f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = null,
                        tint = metaColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = String.format(Locale.US, "%d:%02d", durationSec / 60, durationSec % 60),
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor
                    )
                }
                Text(
                    text = "${speed}x",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = activeColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            speed = when (speed) {
                                1.0f -> 1.5f
                                1.5f -> 2.0f
                                else -> 1.0f
                            }
                            voicePlayer.setSpeed(speed)
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun PollMessageContent(
    question: String,
    options: List<String>,
    votes: Map<String, List<String>>,
    textColor: Color,
    metaColor: Color,
    onVote: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val totalVotes = votes.values.sumOf { it.size }.coerceAtLeast(0)
    Column(modifier = Modifier.widthIn(min = 210.dp)) {
        Text(
            text = question,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
        Spacer(modifier = Modifier.height(8.dp))
        options.forEach { option ->
            val optVoters = votes[option].orEmpty()
            val selected = optVoters.contains("me")
            val pct = if (totalVotes > 0) optVoters.size.toFloat() / totalVotes.toFloat() else 0f
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onVote(option) }
                    .padding(vertical = 5.dp, horizontal = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selected) "✓ $option" else option,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = textColor
                    )
                    Text(
                        text = "${optVoters.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { pct },
                    color = QuoteAccentGreen,
                    trackColor = metaColor.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "$totalVotes ${strings.votes}",
            style = MaterialTheme.typography.labelSmall,
            color = metaColor
        )
    }
}

@Composable
private fun EventMessageContent(
    title: String,
    date: String,
    location: String,
    rsvps: Map<String, String>,
    textColor: Color,
    metaColor: Color,
    onRsvp: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val myStatus = rsvps["me"]
    val goingCount = rsvps.values.count { it == "GOING" }
    Column(modifier = Modifier.widthIn(min = 215.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = QuoteAccentGreen.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Event,
                        contentDescription = null,
                        tint = QuoteAccentGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                if (date.isNotBlank()) {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.bodySmall,
                        color = metaColor
                    )
                }
            }
        }
        if (location.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = location,
                style = MaterialTheme.typography.bodySmall,
                color = QuoteAccentBlue
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("GOING" to strings.going, "MAYBE" to strings.maybe, "DECLINE" to strings.decline).forEach { (code, label) ->
                val selected = myStatus == code
                Surface(
                    onClick = { onRsvp(code) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) QuoteAccentGreen else metaColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else textColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$goingCount ${strings.going}",
            style = MaterialTheme.typography.labelSmall,
            color = metaColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageActionSheet(
    message: Message,
    isSentByMe: Boolean,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onStar: () -> Unit,
    onPin: () -> Unit,
    onForward: () -> Unit,
    onTranslate: () -> Unit,
    onDeleteForMe: () -> Unit,
    onDeleteForEveryone: () -> Unit,
    onReport: () -> Unit,
    onInfo: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val quickEmojis = listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "🔥")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            if (!message.isDeletedForEveryone) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        quickEmojis.forEach { emoji ->
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onReact(emoji)
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 24.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (!message.isDeletedForEveryone) {
                ActionSheetRow(Icons.AutoMirrored.Outlined.Reply, strings.reply) {
                    onReply()
                    onDismiss()
                }
                if (isSentByMe && message.type == MessageType.TEXT) {
                    ActionSheetRow(Icons.Outlined.Edit, strings.edit) {
                        onEdit()
                        onDismiss()
                    }
                }
                if (message.message.isNotBlank()) {
                    ActionSheetRow(Icons.Outlined.ContentCopy, strings.copy) {
                        onCopy()
                        onDismiss()
                    }
                    ActionSheetRow(Icons.Outlined.Translate, strings.translate) {
                        onTranslate()
                        onDismiss()
                    }
                }
                ActionSheetRow(
                    if (message.isStarred) Icons.Outlined.StarOutline else Icons.Outlined.Star,
                    if (message.isStarred) strings.unstarMessage else strings.starMessage
                ) {
                    onStar()
                    onDismiss()
                }
                ActionSheetRow(
                    Icons.Outlined.PushPin,
                    if (message.isPinned) strings.unpinMessage else strings.pinMessage
                ) {
                    onPin()
                    onDismiss()
                }
                ActionSheetRow(Icons.AutoMirrored.Outlined.Forward, strings.forward) {
                    onForward()
                    onDismiss()
                }
                ActionSheetRow(
                    Icons.Outlined.Info,
                    if (strings.isRtl) "معلومات الرسالة" else "Message info"
                ) {
                    onInfo()
                    onDismiss()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            }

            ActionSheetRow(
                Icons.Outlined.DeleteOutline,
                strings.deleteForMe,
                tint = MaterialTheme.colorScheme.error
            ) {
                onDeleteForMe()
                onDismiss()
            }
            if (isSentByMe && !message.isDeletedForEveryone) {
                ActionSheetRow(
                    Icons.Outlined.DeleteOutline,
                    strings.deleteForEveryone,
                    tint = MaterialTheme.colorScheme.error
                ) {
                    onDeleteForEveryone()
                    onDismiss()
                }
            }
            if (!isSentByMe) {
                ActionSheetRow(
                    Icons.Outlined.Flag,
                    strings.report,
                    tint = MaterialTheme.colorScheme.error
                ) {
                    onReport()
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun ActionSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}

/**
 * Parses lightweight WhatsApp-style inline markdown: *bold*, _italic_, ~strike~, `code`.
 */
fun formatRichText(raw: String): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '*' || ch == '_' || ch == '~' || ch == '`') {
                val end = raw.indexOf(ch, i + 1)
                if (end > i + 1) {
                    val inner = raw.substring(i + 1, end)
                    val style = when (ch) {
                        '*' -> SpanStyle(fontWeight = FontWeight.Bold)
                        '_' -> SpanStyle(fontStyle = FontStyle.Italic)
                        '~' -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                        else -> SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = Color.Black.copy(alpha = 0.08f)
                        )
                    }
                    pushStyle(style)
                    append(inner)
                    pop()
                    i = end + 1
                    continue
                }
            }
            append(ch)
            i++
        }
    }
}

fun formatClockTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    return fmt.format(Date(timestamp))
}

@Composable
fun FullscreenImageViewerDialog(
    imageUri: String,
    caption: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                scale = 2.5f
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        if (nextScale > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                }
        ) {
            Image(
                painter = rememberAsyncImagePainter(imageUri),
                contentDescription = caption.ifBlank { "Image preview" },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close",
                    tint = Color.White
                )
            }
            if (caption.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    Text(
                        text = caption,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
