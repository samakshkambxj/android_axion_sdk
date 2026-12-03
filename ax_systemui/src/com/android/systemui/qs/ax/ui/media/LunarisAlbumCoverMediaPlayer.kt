/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.systemui.qs.ax.ui.media

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon as MaterialIcon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.compose.animation.Expandable as ExpandableContainer
import com.android.compose.animation.rememberExpandableController
import com.android.systemui.common.shared.model.Icon as IconModel
import com.android.systemui.media.remedia.domain.model.MediaSessionModel
import com.android.systemui.qs.ax.res.R as AxR
import com.android.systemui.qs.ax.ui.viewmodel.AxMediaViewModel
import com.android.systemui.res.R as SysuiR

@Composable
internal fun LunarisAlbumCoverMediaPlayer(
    session: MediaSessionModel?,
    viewModel: AxMediaViewModel,
    interactive: Boolean,
    hasMultipleSessions: Boolean,
    glassColors: AxMediaColors? = null,
    lockscreen: Boolean = false,
) {
    val foreground = glassColors?.foreground ?: MaterialTheme.colorScheme.onSurface
    val title =
        session?.title?.takeIf { it.isNotBlank() }
            ?: stringResource(AxR.string.ax_qs_media_not_playing)
    Column(
        modifier =
            Modifier.fillMaxSize()
                .padding(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = if (hasMultipleSessions) 14.dp else 6.dp,
                )
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val artworkSize = minOf(48.dp, maxHeight, maxWidth * 0.42f)
            AlbumCoverArtwork(
                artwork = session?.background,
                session = session,
                size = artworkSize,
                modifier = Modifier.align(Alignment.TopStart),
            )
            AlbumCoverMediaOutput(
                session = session,
                viewModel = viewModel,
                interactive = interactive,
                modifier = Modifier.align(Alignment.TopEnd).size(minOf(48.dp, maxHeight)),
                foreground = foreground,
            )
        }
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = title,
                color = foreground,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 18.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            session?.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
                Text(
                    text = subtitle,
                    color =
                        if (lockscreen) foreground.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (lockscreen && glassColors != null) {
            MediaSeekBar(
                session = session,
                viewModel = viewModel,
                colors = glassColors,
                dense = true,
                interactive = interactive,
            )
            MediaTimestamps(session = session, viewModel = viewModel, colors = glassColors)
        }
        CompactMediaActions(
            session = session,
            viewModel = viewModel,
            foreground = foreground,
            interactive = interactive,
            animatePlayPause = lockscreen,
        )
    }
}

@Composable
internal fun AlbumCoverArtwork(
    artwork: IconModel?,
    session: MediaSessionModel?,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
) {
    val songKey = session?.let { "${it.key}:${it.appName}:${it.title}:${it.subtitle}" }.orEmpty()
    AxMediaAlbumCover(
        artwork = artwork,
        songKey = songKey,
        session = session,
        size = size,
        cornerRadius = cornerRadius,
        modifier = modifier,
    )
}

@Composable
internal fun AlbumCoverMediaOutput(
    session: MediaSessionModel?,
    viewModel: AxMediaViewModel,
    interactive: Boolean,
    modifier: Modifier,
    background: Color = Color.Transparent,
    foreground: Color = MaterialTheme.colorScheme.onSurface,
    iconRes: Int = AxR.drawable.ic_qs_media_output_album_cover,
) {
    val description =
        session?.outputDevice?.name?.toString()?.takeUnless { it.isBlank() || it == "null" }
            ?: stringResource(SysuiR.string.ax_dynamic_bar_media_output)
    val interactionSource = remember { MutableInteractionSource() }
    ExpandableContainer(
        controller = rememberExpandableController(color = { background }, shape = CircleShape),
        modifier = modifier,
        defaultMinSize = false,
        useModifierBasedImplementation = true,
    ) { expandable ->
        Box(
            modifier =
                Modifier.fillMaxSize().clip(CircleShape).clickable(
                    enabled = interactive && session != null,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(),
                ) {
                    session?.let { viewModel.openOutput(it.outputDevice, expandable) }
                },
            contentAlignment = Alignment.Center,
        ) {
            MaterialIcon(
                painter = painterResource(iconRes),
                contentDescription = description,
                tint = foreground,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}
