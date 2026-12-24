package com.mgdevlab.opennutrilens.wear.tile

import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.degrees
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import com.mgdevlab.opennutrilens.wear.R
import com.mgdevlab.opennutrilens.wear.WearApplication
import com.mgdevlab.opennutrilens.wear.WearMainActivity
import com.mgdevlab.opennutrilens.wear.data.logic.WatchDisplayState
import com.mgdevlab.opennutrilens.wear.data.logic.WatchStateProjector
import com.mgdevlab.opennutrilens.wear.data.protocol.WatchDefaults
import java.time.ZonedDateTime
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * Water-only Galaxy Watch Tile matching the main Watch Water hero screen:
 * - Soft water-blue background (dark teal in App Theme)
 * - Thick rounded U-shaped bezel progress arc (`Arc` + `ArcLine`)
 * - Water drop icon + bold `ml` + muted goal
 * - Single frosted `+ X ml` button (tap body to open app with full `-` / `+` controls)
 * - Always-visible discreet sync status dot (teal when synced, terracotta/amber when out-of-date)
 * - 2-entry Timeline for zero-battery automatic local midnight visual rollover
 */
class WaterTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest,
    ): ListenableFuture<TileBuilders.Tile> = CallbackToFutureAdapter.getFuture { completer ->
        scope.launch {
            try {
                val app = applicationContext as WearApplication
                val clickedId = requestParams.currentState.lastClickableId
                val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

                val before = app.stateStore.read()
                if (clickedId == CLICK_ID_ADD_WATER) {
                    val currentProjected = WatchStateProjector.projectForDate(before, today)
                    val deltaMl = currentProjected.selectedContainer.amountMl
                    app.syncManager.onWaterTap(deltaMl = deltaMl, fromTile = false)
                    app.syncManager.flushNowAsync()
                }

                val latest = app.stateStore.read()
                val todayState = WatchStateProjector.projectForDate(latest, today)
                val nextDay = today.plus(1, DateTimeUnit.DAY)
                val midnightState = todayState.copy(
                    localDate = nextDay,
                    waterMl = 0,
                    isDateStale = true,
                    isOutOfDate = true,
                )

                val nextMidnightEpochMs = ZonedDateTime.now()
                    .toLocalDate()
                    .plusDays(1)
                    .atStartOfDay(ZonedDateTime.now().zone)
                    .toInstant()
                    .toEpochMilli()

                val todayLayout = buildWaterTileLayout(requestParams = requestParams, state = todayState)
                val midnightLayout = buildWaterTileLayout(requestParams = requestParams, state = midnightState)

                val timeline = TimelineBuilders.Timeline.Builder()
                    .addTimelineEntry(
                        TimelineBuilders.TimelineEntry.Builder()
                            .setValidity(
                                TimelineBuilders.TimeInterval.Builder()
                                    .setStartMillis(0L)
                                    .setEndMillis(nextMidnightEpochMs)
                                    .build(),
                            )
                            .setLayout(todayLayout)
                            .build(),
                    )
                    .addTimelineEntry(
                        TimelineBuilders.TimelineEntry.Builder()
                            .setValidity(
                                TimelineBuilders.TimeInterval.Builder()
                                    .setStartMillis(nextMidnightEpochMs)
                                    .setEndMillis(Long.MAX_VALUE)
                                    .build(),
                            )
                            .setLayout(midnightLayout)
                            .build(),
                    )
                    .build()

                val tile = TileBuilders.Tile.Builder()
                    .setResourcesVersion(RESOURCES_VERSION)
                    .setFreshnessIntervalMillis(0L)
                    .setTileTimeline(timeline)
                    .build()

                completer.set(tile)
            } catch (e: Exception) {
                completer.setException(e)
            }
        }
        "WaterTileRequest"
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> = CallbackToFutureAdapter.getFuture { completer ->
        val resources = ResourceBuilders.Resources.Builder()
            .setVersion(RESOURCES_VERSION)
            .addIdToImageMapping(
                RES_ICON_WATER,
                ResourceBuilders.ImageResource.Builder()
                    .setAndroidResourceByResId(
                        ResourceBuilders.AndroidImageResourceByResId.Builder()
                            .setResourceId(R.drawable.ic_water_drop)
                            .build(),
                    )
                    .build(),
            )
            .build()
        completer.set(resources)
        "WaterTileResourcesRequest"
    }

    private fun buildWaterTileLayout(
        requestParams: RequestBuilders.TileRequest,
        state: WatchDisplayState,
    ): LayoutElementBuilders.Layout {
        val isAppTheme = state.watchThemeMode == WatchDefaults.THEME_APP_THEME
        val bgArgb = if (isAppTheme) 0xFF143E3A.toInt() else 0xFF124D75.toInt()
        val arcTrackArgb = if (isAppTheme) 0xFF1B4F4A.toInt() else 0xFF165B8A.toInt()
        val arcFillArgb = if (isAppTheme) 0xFF6AD8C9.toInt() else 0xFF56CCF2.toInt()
        val pillBgArgb = if (isAppTheme) 0x66123632.toInt() else 0x660E354E.toInt()
        val pillBorderArgb = if (isAppTheme) 0x668EE6D9.toInt() else 0x6698DCFA.toInt()
        val textArgb = 0xFFFFFFFF.toInt()
        val mutedTextArgb = if (isAppTheme) 0xFFD0ECE7.toInt() else 0xFFC2D4E3.toInt()
        val syncDotArgb = if (state.isOutOfDate) 0xFFE76F51.toInt() else 0xFF6AD8C9.toInt()

        val launchAppClickable = ModifiersBuilders.Clickable.Builder()
            .setId(CLICK_ID_OPEN_APP)
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(
                        ActionBuilders.AndroidActivity.Builder()
                            .setPackageName(packageName)
                            .setClassName(WearMainActivity::class.java.name)
                            .build(),
                    )
                    .build(),
            )
            .build()

        val addWaterClickable = ModifiersBuilders.Clickable.Builder()
            .setId(CLICK_ID_ADD_WATER)
            .setOnClick(ActionBuilders.LoadAction.Builder().build())
            .build()

        val totalSweepDeg = 244f
        val fillSweepDeg = (totalSweepDeg * state.waterFraction).coerceIn(0f, totalSweepDeg)
        val arcThicknessDp = 18f
        val arcPaddingDp = 4f

        val arcTrack = LayoutElementBuilders.Arc.Builder()
            .setAnchorAngle(degrees(0f))
            .setAnchorType(LayoutElementBuilders.ARC_ANCHOR_CENTER)
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setPadding(ModifiersBuilders.Padding.Builder().setAll(dp(arcPaddingDp)).build())
                    .build(),
            )
            .addContent(
                LayoutElementBuilders.ArcLine.Builder()
                    .setLength(degrees(totalSweepDeg))
                    .setThickness(dp(arcThicknessDp))
                    .setColor(argb(arcTrackArgb))
                    .setStrokeCap(LayoutElementBuilders.STROKE_CAP_ROUND)
                    .build(),
            )
            .build()

        val arcFill = LayoutElementBuilders.Arc.Builder()
            .setAnchorAngle(degrees(-122f + (fillSweepDeg / 2f)))
            .setAnchorType(LayoutElementBuilders.ARC_ANCHOR_CENTER)
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setPadding(ModifiersBuilders.Padding.Builder().setAll(dp(arcPaddingDp)).build())
                    .build(),
            )
            .apply {
                if (fillSweepDeg > 0f) {
                    addContent(
                        LayoutElementBuilders.ArcLine.Builder()
                            .setLength(degrees(fillSweepDeg))
                            .setThickness(dp(arcThicknessDp))
                            .setColor(argb(arcFillArgb))
                            .setStrokeCap(LayoutElementBuilders.STROKE_CAP_ROUND)
                            .build(),
                    )
                }
            }
            .build()

        val centerColumn = materialScope(
            context = this,
            deviceConfiguration = requestParams.deviceConfiguration,
            allowDynamicTheme = false,
        ) {
            LayoutElementBuilders.Column.Builder()
                .setWidth(expand())
                .setHeight(expand())
                .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .setModifiers(
                    ModifiersBuilders.Modifiers.Builder()
                        .setPadding(
                            ModifiersBuilders.Padding.Builder()
                                .setTop(dp(26f))
                                .setBottom(dp(18f))
                                .setStart(dp(24f))
                                .setEnd(dp(24f))
                                .build(),
                        )
                        .build(),
                )
                .addContent(
                    LayoutElementBuilders.Image.Builder()
                        .setResourceId(RES_ICON_WATER)
                        .setWidth(dp(18f))
                        .setHeight(dp(18f))
                        .setColorFilter(
                            LayoutElementBuilders.ColorFilter.Builder()
                                .setTint(argb(textArgb))
                                .build(),
                        )
                        .build(),
                )
                .addContent(
                    LayoutElementBuilders.Spacer.Builder()
                        .setHeight(dp(8f))
                        .build(),
                )
                .addContent(
                    text(
                        text = "${state.waterMl}".layoutString,
                        typography = Typography.DISPLAY_LARGE,
                        color = LayoutColor(textArgb),
                    ),
                )
                .addContent(
                    text(
                        text = "${state.waterGoalMl} ml".layoutString,
                        typography = Typography.BODY_MEDIUM,
                        color = LayoutColor(mutedTextArgb),
                    ),
                )
                .addContent(
                    LayoutElementBuilders.Spacer.Builder()
                        .setHeight(dp(10f))
                        .build(),
                )
                // Single frosted '+ X ml' pill matching the main Water screen
                .addContent(
                    LayoutElementBuilders.Box.Builder()
                        .setWidth(wrap())
                        .setHeight(dp(34f))
                        .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                        .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
                        .setModifiers(
                            ModifiersBuilders.Modifiers.Builder()
                                .setClickable(addWaterClickable)
                                .setBackground(
                                    ModifiersBuilders.Background.Builder()
                                        .setColor(argb(pillBgArgb))
                                        .setCorner(
                                            ModifiersBuilders.Corner.Builder()
                                                .setRadius(dp(17f))
                                                .build(),
                                        )
                                        .build(),
                                )
                                .setBorder(
                                    ModifiersBuilders.Border.Builder()
                                        .setWidth(dp(1f))
                                        .setColor(argb(pillBorderArgb))
                                        .build(),
                                )
                                .setPadding(
                                    ModifiersBuilders.Padding.Builder()
                                        .setStart(dp(16f))
                                        .setEnd(dp(16f))
                                        .build(),
                                )
                                .build(),
                        )
                        .addContent(
                            text(
                                text = "+ ${state.selectedContainer.amountMl} ml".layoutString,
                                typography = Typography.LABEL_MEDIUM,
                                color = LayoutColor(textArgb),
                            ),
                        )
                        .build(),
                )
                .addContent(
                    LayoutElementBuilders.Spacer.Builder()
                        .setHeight(dp(8f))
                        .build(),
                )
                // Always-visible discreet sync status dot (green/teal = synced, terracotta = out-of-date)
                .addContent(
                    LayoutElementBuilders.Box.Builder()
                        .setWidth(dp(7f))
                        .setHeight(dp(7f))
                        .setModifiers(
                            ModifiersBuilders.Modifiers.Builder()
                                .setBackground(
                                    ModifiersBuilders.Background.Builder()
                                        .setColor(argb(syncDotArgb))
                                        .setCorner(
                                            ModifiersBuilders.Corner.Builder()
                                                .setRadius(dp(4f))
                                                .build(),
                                        )
                                        .build(),
                                )
                                .build(),
                        )
                        .build(),
                )
                .build()
        }

        val root = LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(launchAppClickable)
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(bgArgb))
                            .build(),
                    )
                    .build(),
            )
            .addContent(arcTrack)
            .addContent(arcFill)
            .addContent(centerColumn)
            .build()

        return LayoutElementBuilders.Layout.Builder()
            .setRoot(root)
            .build()
    }

    companion object {
        private const val RESOURCES_VERSION = "5"
        private const val RES_ICON_WATER = "ic_water_drop"
        private const val CLICK_ID_ADD_WATER = "add_water"
        private const val CLICK_ID_OPEN_APP = "open_app"
    }
}
