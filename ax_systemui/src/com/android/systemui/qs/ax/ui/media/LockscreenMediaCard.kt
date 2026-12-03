/*
 * Copyright (C) 2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.qs.ax.ui.media

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.axion.blur.AxBlurLifecycle
import com.android.axion.blur.LocalAxBlurEnabled
import com.android.axion.blur.axBlurBackground
import com.android.compose.animation.Expandable
import com.android.compose.animation.rememberExpandableController
import com.android.systemui.common.ui.compose.Icon
import com.android.systemui.media.remedia.domain.model.MediaSessionModel
import com.android.systemui.media.remedia.shared.model.LockscreenMediaStyle
import com.android.systemui.qs.ax.res.R as AxR
import com.android.systemui.qs.ax.shared.model.LunarisQsNotificationMediaStyle
import com.android.systemui.qs.ax.ui.grid.LocalAxQsCellConfig
import com.android.systemui.qs.ax.ui.viewmodel.AxMediaViewModel
import com.android.systemui.qs.composefragment.cosMediaRipple

private val LockscreenNotificationCornerRadius = 36.dp

internal fun lockscreenMediaCornerRadius(style: LockscreenMediaStyle): Dp =
    when (style) {
        LockscreenMediaStyle.ALBUM_ART,
        LockscreenMediaStyle.ONE_UI -> LockscreenNotificationCornerRadius
        else -> 32.dp
    }

@Composable
internal fun lockscreenMediaHeight(style: LockscreenMediaStyle, width: Dp): Dp =
    when (style) {
        LockscreenMediaStyle.ALBUM_ART ->
            notificationMediaHeight(LunarisQsNotificationMediaStyle.ALBUM_COVER)
        LockscreenMediaStyle.ONE_UI ->
            notificationMediaHeight(LunarisQsNotificationMediaStyle.ONE_UI)
        LockscreenMediaStyle.COS ->
            maxOf(156.dp, width * (220f / 598f)) +
                with(LocalDensity.current) {
                    (24.sp.toDp() + 20.sp.toDp() - 44.dp).coerceAtLeast(0.dp)
                } + maxOf(14.dp, with(LocalDensity.current) { 12.sp.toDp() }) - 20.dp
        else -> nonQsGridMediaHeight
    }

@Composable
internal fun LockscreenMediaCard(
    session: MediaSessionModel,
    viewModel: AxMediaViewModel,
    style: LockscreenMediaStyle,
    interactive: Boolean,
    hasMultipleSessions: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary by
        animateColorAsState(
            session.colorScheme?.primary ?: MaterialTheme.colorScheme.primaryFixed,
            tween(250),
            label = "LockscreenMediaAccent",
        )
    val background by
        animateColorAsState(
            when (style) {
                LockscreenMediaStyle.ALBUM_ART -> LocalAxQsCellConfig.current.backgroundColor()
                LockscreenMediaStyle.ONE_UI ->
                    lerp(session.colorScheme?.background ?: Color(0xFF30242C), Color.Black, 0.8f)
                else -> session.colorScheme?.background ?: Color(0xFF30242C)
            },
            tween(250),
            label = "LockscreenMediaBackground",
        )
    val colors = AxMediaColors(primary, Color.Black, background, Color.White)
    val cornerRadius = lockscreenMediaCornerRadius(style)
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val pagerPadding = if (hasMultipleSessions && style == LockscreenMediaStyle.COS) 16.dp else 0.dp

    AxBlurLifecycle(enabled = true) {
        val themeColors = MaterialTheme.colorScheme
        val blurEnabled = LocalAxBlurEnabled.current
        val solidSurface = !blurEnabled
        Expandable(
            controller = rememberExpandableController(color = { Color.Transparent }, shape = shape),
            modifier =
                modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .cosMediaRipple(
                        trigger = Triple(session.key, session.title, session.subtitle),
                        cornerRadius = cornerRadius,
                        enabled = interactive,
                    ),
            defaultMinSize = false,
            useModifierBasedImplementation = true,
        ) { expandable ->
            val glass = style == LockscreenMediaStyle.ALBUM_ART || style == LockscreenMediaStyle.COS
            Box(
                Modifier.fillMaxSize()
                    .then(
                        if (glass) {
                            Modifier.axBlurBackground(
                                enabled = blurEnabled,
                                fallbackColor = themeColors.surface,
                                tintColor = Color.Black.copy(alpha = 0.32f),
                                cornerRadius = cornerRadius,
                            )
                        } else {
                            Modifier.background(background)
                        }
                    )
            ) {
                if (style == LockscreenMediaStyle.ONE_UI && session.background != null) {
                    MediaArtwork(
                        artwork = session.background,
                        songKey = "${session.key}:${session.title}:${session.subtitle}",
                        overlayColor = colors.background,
                    )
                }
                Column(
                    Modifier.fillMaxSize().padding(bottom = pagerPadding).clickable(
                        enabled = interactive,
                        role = Role.Button,
                    ) {
                        viewModel.openSession(session, expandable)
                    }
                ) {
                    AnimatedContent(
                        targetState = style,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = {
                            (fadeIn(tween(180)) togetherWith fadeOut(tween(120))).using(sizeTransform = null)
                        },
                        label = "LockscreenMediaStyle",
                    ) { currentStyle ->
                        val useSurfaceColors =
                            solidSurface &&
                                (currentStyle == LockscreenMediaStyle.ALBUM_ART ||
                                    currentStyle == LockscreenMediaStyle.COS)
                        val contentColor = if (useSurfaceColors) themeColors.onSurface else Color.White
                        when (currentStyle) {
                            LockscreenMediaStyle.ALBUM_ART ->
                                LunarisWideMediaPlayer(
                                    session = session,
                                    viewModel = viewModel,
                                    interactive = interactive,
                                    hasMultipleSessions = hasMultipleSessions,
                                    foreground = contentColor,
                                    secondaryForeground =
                                        if (useSurfaceColors) themeColors.onSurfaceVariant else contentColor,
                                )
                            LockscreenMediaStyle.ONE_UI ->
                                NotificationMediaContent(
                                    session = session,
                                    viewModel = viewModel,
                                    colors = colors,
                                    interactive = interactive,
                                    hasMultipleSessions = hasMultipleSessions,
                                )
                            else ->
                                CosLockscreenMediaPlayer(
                                    session = session,
                                    viewModel = viewModel,
                                    colors =
                                        if (useSurfaceColors) {
                                            colors.copy(
                                                primary = themeColors.primary,
                                                background = themeColors.surface,
                                                foreground = contentColor,
                                            )
                                        } else {
                                            colors.copy(primary = Color(0xFF80DEEA))
                                        },
                                    subtitleColor =
                                        if (useSurfaceColors) themeColors.onSurfaceVariant
                                        else contentColor.copy(alpha = 0.55f),
                                    interactive = interactive,
                                    onOpenApp = { viewModel.openSession(session, expandable) },
                                )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CosLockscreenMediaPlayer(
    session: MediaSessionModel,
    viewModel: AxMediaViewModel,
    colors: AxMediaColors,
    subtitleColor: Color,
    interactive: Boolean,
    onOpenApp: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val artworkSize = (maxWidth * (68f / 598f)).coerceIn(44.dp, 68.dp)
        val pauseSize = (maxWidth * (64f / 598f)).coerceIn(48.dp, 64.dp)
        val metadataHeight = with(LocalDensity.current) { 24.sp.toDp() + 20.sp.toDp() }
        val timestampHeight = with(LocalDensity.current) { 12.sp.toDp() }
        val padding =
            minOf(
                (maxWidth * (24f / 598f)).coerceIn(12.dp, 24.dp),
                ((maxHeight - maxOf(artworkSize, metadataHeight, 48.dp) -
                        maxOf(14.dp, timestampHeight) - pauseSize) / 2).coerceAtLeast(0.dp),
            )
        val contentWidth = (maxWidth - padding * 2).coerceAtLeast(0.dp)
        val leadingSpace = if (contentWidth >= 240.dp) 48.dp else 0.dp
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AlbumCoverArtwork(
                    artwork = session.background,
                    session = session,
                    size = artworkSize,
                    cornerRadius = 12.dp,
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    AnimatedMediaText(
                        text = session.title,
                        color = colors.foreground,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 24.sp),
                    )
                    AnimatedMediaText(
                        text = session.subtitle,
                        color = subtitleColor,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
                    )
                }
                Box(
                    modifier = Modifier.size(48.dp).clickable(enabled = interactive, role = Role.Button, onClick = onOpenApp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon = session.appIcon,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)),
                    )
                }
            }
            Column(Modifier.fillMaxWidth()) {
                MediaSeekBar(
                    session = session,
                    viewModel = viewModel,
                    colors = colors,
                    dense = true,
                    interactive = interactive,
                )
                MediaTimestamps(session = session, viewModel = viewModel, colors = colors)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (leadingSpace > 0.dp) Spacer(Modifier.width(leadingSpace))
                    CompactMediaActions(
                        session = session,
                        viewModel = viewModel,
                        foreground = colors.foreground,
                        interactive = interactive,
                        modifier = Modifier.weight(1f),
                        playPauseBackground = colors.foreground.copy(alpha = 0.16f),
                        playPauseSize = pauseSize,
                    )
                    AlbumCoverMediaOutput(
                        session = session,
                        viewModel = viewModel,
                        interactive = interactive,
                        modifier = Modifier.size(48.dp),
                        foreground = colors.foreground,
                        iconRes = AxR.drawable.ic_qs_media_output_album_cover,
                    )
                }
            }
        }
    }
}
