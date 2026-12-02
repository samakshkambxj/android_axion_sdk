/*
 * Copyright (C) 2026 AxionOS Project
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

package com.android.systemui.shared.clocks.view

import android.content.Context
import android.graphics.Bitmap
import android.util.AttributeSet
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.axion.customization.R
import com.android.systemui.plugins.keyguard.ui.clocks.ClockData
import com.android.systemui.plugins.keyguard.ui.clocks.ClockWeatherData
import com.android.systemui.shared.clocks.ClockSettingsRepository
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class NothingPillClockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : AxClockView(context, attrs, defStyleAttr, defStyleRes) {

    override val clockHeightBase: Int
        get() {
            if (isLargeClock) return super.clockHeightBase
            val density = context.resources.displayMetrics.density
            return (SMALL_CONTENT_HEIGHT_DP * density * scaleRatio).toInt()
        }

    override fun getTag(): String =
        if (isLargeClock) "NothingPillLargeClockView" else "NothingPillClockView"

    override fun setupPreview() {
        super.setupPreview()
        quickLook.onClockDataChanged(
            ClockData(
                weather = ClockWeatherData(
                    temp = PREVIEW_TEMPERATURE,
                    condition = PREVIEW_CONDITION,
                    tempUnit = PREVIEW_TEMPERATURE_UNIT,
                    iconBytes = previewWeatherIconBytes(),
                    tintIcon = true,
                ),
            ),
        )
    }

    @Composable
    override fun Content() {
        val (time, _, isDoze, screenOff, regionDark, _, _, display) = rememberClockState()
        val rowOrder by ClockSettingsRepository.nothingRowOrder.collectAsState()
        val dayMonthOrder by ClockSettingsRepository.nothingDayMonthOrder.collectAsState()
        val weatherOrder by ClockSettingsRepository.nothingWeatherOrder.collectAsState()
        val barPosition by ClockSettingsRepository.nothingBarPosition.collectAsState()

        val tint = tintColor(isDoze, screenOff, regionDark)
        val smallScale = rememberSmallClockSizeScale()
        val requestedScale = scaleRatio * if (isLargeClock) LARGE_SCALE else smallScale
        val dateParts = resolveDateParts()
        val timeText = formatTime(time)
        val groupedRows = remember(rowOrder) { groupRows(rowOrder) }
        val contentAlignment = when {
            isLeftAligned -> Alignment.CenterStart
            isRightAligned -> Alignment.CenterEnd
            else -> Alignment.Center
        }
        val columnAlignment = if (isRightAligned) Alignment.End else Alignment.Start
        val sidePadding = if (isSideAligned) {
            (clockPaddingStart / context.resources.displayMetrics.density).dp
        } else {
            0.dp
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isRightAligned) 0.dp else sidePadding,
                    end = if (isRightAligned) sidePadding else 0.dp,
                ),
            contentAlignment = contentAlignment,
        ) {
            val fitScale = if (maxWidth.value > 0f) {
                maxWidth.value / DESIGN_WIDTH_DP
            } else {
                1f
            }
            val scale = minOf(requestedScale, fitScale).coerceAtLeast(MIN_SCALE)

            Column(
                modifier = Modifier.wrapContentSize(),
                horizontalAlignment = columnAlignment,
                verticalArrangement = Arrangement.Center,
            ) {
                groupedRows.forEachIndexed { index, sections ->
                    if (index > 0) {
                        Spacer(modifier = Modifier.height(ROW_GAP_DP.dp * scale))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SECTION_GAP_DP.dp * scale),
                    ) {
                        sections.forEach { section ->
                            when (section) {
                                ClockSettingsRepository.NOTHING_ROW_DATE -> DateSection(
                                    parts = dateParts,
                                    dayMonthOrder = dayMonthOrder,
                                    tint = tint,
                                    scale = scale,
                                )
                                ClockSettingsRepository.NOTHING_ROW_TIME -> TimeSection(
                                    time = timeText,
                                    barPosition = barPosition,
                                    tint = tint,
                                    scale = scale,
                                )
                                ClockSettingsRepository.NOTHING_ROW_WEATHER -> WeatherSection(
                                    display = display,
                                    weatherOrder = weatherOrder,
                                    tint = tint,
                                    scale = scale,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun DateSection(
        parts: NothingDateParts,
        dayMonthOrder: String,
        tint: Color,
        scale: Float,
    ) {
        val description = "${parts.weekday}, ${parts.month} ${parts.day}"
        Row(
            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DATE_ITEM_GAP_DP.dp * scale),
        ) {
            Text(
                text = parts.weekday,
                style = TextStyle(
                    color = tint,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = DATE_TEXT_SP.sp * scale,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp * scale,
                    lineHeight = DATE_LINE_HEIGHT_SP.sp * scale,
                ),
                maxLines = 1,
            )

            val dayPill: @Composable () -> Unit = {
                DatePill(
                    text = parts.day,
                    tint = tint,
                    scale = scale,
                    filled = true,
                    minWidthDp = DAY_PILL_MIN_WIDTH_DP,
                )
            }
            val monthPill: @Composable () -> Unit = {
                DatePill(
                    text = parts.month,
                    tint = tint,
                    scale = scale,
                    filled = false,
                    minWidthDp = MONTH_PILL_MIN_WIDTH_DP,
                )
            }
            if (dayMonthOrder == ClockSettingsRepository.NOTHING_DAY_MONTH_ORDER_MONTH_FIRST) {
                monthPill()
                dayPill()
            } else {
                dayPill()
                monthPill()
            }
        }
    }

    @Composable
    private fun DatePill(
        text: String,
        tint: Color,
        scale: Float,
        filled: Boolean,
        minWidthDp: Float,
    ) {
        val shapeModifier = if (filled) {
            Modifier.background(Color.White, NothingPillShape)
        } else {
            Modifier.border(PILL_BORDER_DP.dp * scale, tint, NothingPillShape)
        }
        Box(
            modifier = Modifier
                .defaultMinSize(
                    minWidth = minWidthDp.dp * scale,
                    minHeight = DATE_PILL_HEIGHT_DP.dp * scale,
                )
                .then(shapeModifier)
                .padding(
                    horizontal = PILL_HORIZONTAL_PADDING_DP.dp * scale,
                    vertical = PILL_VERTICAL_PADDING_DP.dp * scale,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = TextStyle(
                    color = if (filled) PillTextColor else tint,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = DATE_TEXT_SP.sp * scale,
                    fontWeight = if (filled) FontWeight.Medium else FontWeight.Normal,
                    lineHeight = DATE_LINE_HEIGHT_SP.sp * scale,
                ),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun TimeSection(
        time: String,
        barPosition: String,
        tint: Color,
        scale: Float,
    ) {
        Row(
            modifier = Modifier.clearAndSetSemantics { contentDescription = time },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TIME_ITEM_GAP_DP.dp * scale),
        ) {
            if (barPosition == ClockSettingsRepository.NOTHING_BAR_POSITION_LEADING) {
                TimeBar(tint, scale)
            }
            Text(
                text = time,
                style = TextStyle(
                    color = tint,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = TIME_TEXT_SP.sp * scale,
                    fontWeight = FontWeight.Thin,
                    letterSpacing = (-0.5).sp * scale,
                    lineHeight = TIME_LINE_HEIGHT_SP.sp * scale,
                ),
                maxLines = 1,
            )
            if (barPosition == ClockSettingsRepository.NOTHING_BAR_POSITION_TRAILING) {
                TimeBar(tint, scale)
            }
        }
    }

    @Composable
    private fun TimeBar(tint: Color, scale: Float) {
        Box(
            modifier = Modifier
                .width(TIME_BAR_WIDTH_DP.dp * scale)
                .height(TIME_BAR_HEIGHT_DP.dp * scale)
                .background(tint),
        )
    }

    @Composable
    private fun WeatherSection(
        display: DateDisplay,
        weatherOrder: String,
        tint: Color,
        scale: Float,
    ) {
        if (display is DateDisplay.Hidden) return

        val condition = (display as? DateDisplay.Weather)?.condition.orEmpty()
        val text = when (display) {
            is DateDisplay.Weather -> display.temp
            else -> display.text
        }
        if (text.isBlank() && display.icon == null && condition.isBlank()) return

        val description = listOf(text, condition)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        val tapModifier = display.tapAction?.let { action ->
            Modifier.clickable(
                interactionSource = remember(action) { MutableInteractionSource() },
                indication = null,
            ) { fireTapAction(action) }
        } ?: Modifier
        val semanticsModifier = if (description.isNotBlank()) {
            Modifier.clearAndSetSemantics { contentDescription = description }
        } else {
            Modifier
        }

        Row(
            modifier = semanticsModifier.then(tapModifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val hasPrimaryContent = text.isNotBlank() || display.icon != null
            if (weatherOrder == ClockSettingsRepository.NOTHING_WEATHER_ORDER_TEXT_ICON) {
                WeatherText(text, tint, scale)
                if (text.isNotBlank() && display.icon != null) {
                    Spacer(modifier = Modifier.width(WEATHER_ITEM_GAP_DP.dp * scale))
                }
                WeatherIcon(display, tint, scale)
            } else {
                WeatherIcon(display, tint, scale)
                if (text.isNotBlank() && display.icon != null) {
                    Spacer(modifier = Modifier.width(WEATHER_ITEM_GAP_DP.dp * scale))
                }
                WeatherText(text, tint, scale)
            }

            if (condition.isNotBlank()) {
                if (hasPrimaryContent) {
                    Spacer(modifier = Modifier.width(CONDITION_GAP_DP.dp * scale))
                }
                ConditionPill(condition.uppercase(Locale.ENGLISH), scale)
            }
        }
    }

    @Composable
    private fun WeatherText(text: String, tint: Color, scale: Float) {
        if (text.isBlank()) return
        Text(
            text = text,
            modifier = Modifier.widthIn(max = MAX_INFO_TEXT_WIDTH_DP.dp * scale),
            style = TextStyle(
                color = tint,
                fontFamily = FontFamily.SansSerif,
                fontSize = WEATHER_TEXT_SP.sp * scale,
                fontWeight = FontWeight.Normal,
                lineHeight = WEATHER_LINE_HEIGHT_SP.sp * scale,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    @Composable
    private fun WeatherIcon(display: DateDisplay, tint: Color, scale: Float) {
        display.icon?.let { icon ->
            Image(
                bitmap = icon.asImageBitmap(),
                contentDescription = null,
                colorFilter = if (display.tintIcon) ColorFilter.tint(tint) else null,
                modifier = Modifier.size(WEATHER_ICON_SIZE_DP.dp * scale),
            )
        }
    }

    @Composable
    private fun ConditionPill(condition: String, scale: Float) {
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = CONDITION_PILL_HEIGHT_DP.dp * scale)
                .background(Color.White, NothingPillShape)
                .padding(
                    horizontal = CONDITION_HORIZONTAL_PADDING_DP.dp * scale,
                    vertical = PILL_VERTICAL_PADDING_DP.dp * scale,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = condition,
                modifier = Modifier.widthIn(max = MAX_CONDITION_TEXT_WIDTH_DP.dp * scale),
                style = TextStyle(
                    color = PillTextColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = CONDITION_TEXT_SP.sp * scale,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = CONDITION_LETTER_SPACING_SP.sp * scale,
                    lineHeight = CONDITION_LINE_HEIGHT_SP.sp * scale,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    private fun resolveDateParts(): NothingDateParts {
        val calendar = interactor.calendar
        return NothingDateParts(
            weekday = formatEnglishDate(calendar, "EEE"),
            day = calendar.get(Calendar.DAY_OF_MONTH).toString(),
            month = formatEnglishDate(calendar, "MMM"),
        )
    }

    private fun formatEnglishDate(calendar: Calendar, pattern: String): String {
        return SimpleDateFormat(pattern, Locale.ENGLISH).apply {
            timeZone = calendar.timeZone
        }.format(calendar.time).uppercase(Locale.ENGLISH)
    }

    private fun formatTime(time: String): String {
        if (time.isBlank() || time.contains(':')) return time
        return when (time.length) {
            3 -> "${time.substring(0, 1)}:${time.substring(1)}"
            4 -> "${time.substring(0, 2)}:${time.substring(2)}"
            6 -> "${time.substring(0, 2)}:${time.substring(2, 4)}:${time.substring(4)}"
            else -> time
        }
    }

    private fun groupRows(rowOrder: String): List<List<String>> {
        val sections = rowOrder.split(',')
        val rows = mutableListOf<List<String>>()
        var index = 0
        while (index < sections.size) {
            val current = sections[index]
            val next = sections.getOrNull(index + 1)
            val dateAndTime = setOf(
                ClockSettingsRepository.NOTHING_ROW_DATE,
                ClockSettingsRepository.NOTHING_ROW_TIME,
            )
            if (current in dateAndTime && next != null && next in dateAndTime && current != next) {
                rows.add(listOf(current, next))
                index += 2
            } else {
                rows.add(listOf(current))
                index++
            }
        }
        return rows
    }

    private fun previewWeatherIconBytes(): ByteArray? {
        val bitmap = loadDrawableIcon(R.drawable.ic_nothing_pill_weather_preview) ?: return null
        return ByteArrayOutputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.toByteArray()
        }
    }

    private data class NothingDateParts(
        val weekday: String,
        val day: String,
        val month: String,
    )

    companion object {
        private const val SMALL_CONTENT_HEIGHT_DP = 62f
        private const val LARGE_SCALE = 1.45f
        private const val DESIGN_WIDTH_DP = 300f
        private const val MIN_SCALE = 0.35f
        private const val ROW_GAP_DP = 4f
        private const val SECTION_GAP_DP = 12f
        private const val DATE_ITEM_GAP_DP = 6f
        private const val DATE_TEXT_SP = 20f
        private const val DATE_LINE_HEIGHT_SP = 24f
        private const val DAY_PILL_MIN_WIDTH_DP = 38f
        private const val MONTH_PILL_MIN_WIDTH_DP = 60f
        private const val DATE_PILL_HEIGHT_DP = 26f
        private const val PILL_BORDER_DP = 1f
        private const val PILL_HORIZONTAL_PADDING_DP = 9f
        private const val PILL_VERTICAL_PADDING_DP = 1f
        private const val TIME_TEXT_SP = 30f
        private const val TIME_LINE_HEIGHT_SP = 34f
        private const val TIME_ITEM_GAP_DP = 5f
        private const val TIME_BAR_WIDTH_DP = 5f
        private const val TIME_BAR_HEIGHT_DP = 28f
        private const val WEATHER_TEXT_SP = 22f
        private const val WEATHER_LINE_HEIGHT_SP = 26f
        private const val WEATHER_ICON_SIZE_DP = 24f
        private const val WEATHER_ITEM_GAP_DP = 8f
        private const val CONDITION_GAP_DP = 10f
        private const val CONDITION_TEXT_SP = 20f
        private const val CONDITION_LINE_HEIGHT_SP = 24f
        private const val CONDITION_LETTER_SPACING_SP = 0.5f
        private const val CONDITION_PILL_HEIGHT_DP = 28f
        private const val CONDITION_HORIZONTAL_PADDING_DP = 14f
        private const val MAX_INFO_TEXT_WIDTH_DP = 220f
        private const val MAX_CONDITION_TEXT_WIDTH_DP = 190f
        private const val PREVIEW_TEMPERATURE = "23"
        private const val PREVIEW_TEMPERATURE_UNIT = "°C"
        private const val PREVIEW_CONDITION = "Sunny Haze"
    }
}

private val NothingPillShape = RoundedCornerShape(percent = 50)
private val PillTextColor = Color(0xFF151515)
