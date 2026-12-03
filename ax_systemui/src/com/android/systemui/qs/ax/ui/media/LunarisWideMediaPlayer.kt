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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.systemui.media.remedia.domain.model.MediaSessionModel
import com.android.systemui.qs.ax.res.R as AxR
import com.android.systemui.qs.ax.ui.viewmodel.AxMediaViewModel

@Composable
internal fun LunarisWideMediaPlayer(
    session: MediaSessionModel?,
    viewModel: AxMediaViewModel,
    interactive: Boolean,
    hasMultipleSessions: Boolean,
    foreground: Color = MaterialTheme.colorScheme.onSurface,
    secondaryForeground: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val colors =
        AxMediaColors(
            primary = foreground,
            onPrimary = MaterialTheme.colorScheme.surface,
            background = MaterialTheme.colorScheme.surface,
            foreground = foreground,
        )
    val title =
        session?.title?.takeIf { it.isNotBlank() }
            ?: stringResource(AxR.string.ax_qs_media_not_playing)
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (hasMultipleSessions) 16.dp else 12.dp,
            )
    ) {
        val gap = 16.dp
        val artworkSize = minOf(maxHeight, maxWidth * 0.42f, (maxWidth - gap - 144.dp).coerceAtLeast(0.dp))
        val metadataHeight = with(LocalDensity.current) { 36.sp.toDp() }
        val showSubtitle = maxHeight >= metadataHeight + 96.dp
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumCoverArtwork(
                artwork = session?.background,
                session = session,
                size = artworkSize,
                cornerRadius = 20.dp,
            )
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = foreground,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 18.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        session?.subtitle?.takeIf { showSubtitle && it.isNotBlank() }?.let {
                            Text(
                                text = it,
                                color = secondaryForeground,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    AlbumCoverMediaOutput(
                        session = session,
                        viewModel = viewModel,
                        interactive = interactive,
                        background = foreground.copy(alpha = 0.08f),
                        foreground = foreground,
                        modifier = Modifier.size(40.dp),
                    )
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    CompactMediaActions(
                        session = session,
                        viewModel = viewModel,
                        foreground = foreground,
                        interactive = interactive,
                    )
                }
                MediaSeekBar(
                    session = session,
                    viewModel = viewModel,
                    colors = colors,
                    dense = true,
                    interactive = interactive,
                )
                MediaTimestamps(session = session, viewModel = viewModel, colors = colors)
            }
        }
    }
}
