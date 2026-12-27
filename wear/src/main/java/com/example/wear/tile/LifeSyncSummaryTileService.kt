package com.example.wear.tile

import android.content.Context
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DeviceParametersBuilders
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material.ChipColors
import androidx.wear.protolayout.material.CompactChip
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.PrimaryLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.example.wear.MainActivity
import com.example.wear.R
import com.example.wear.data.local.WearDatabase
import com.example.wear.data.local.WearDayKey
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.guava.future

private const val RESOURCES_VERSION = "1"
private const val COLOR_BG = 0xFF080D11.toInt()
private const val COLOR_SURFACE = 0xFF131C24.toInt()
private const val COLOR_TEAL = 0xFF2CE6C5.toInt()
private const val COLOR_ON_TEAL = 0xFF003730.toInt()
private const val COLOR_CORAL = 0xFFFFA075.toInt()
private const val COLOR_TEXT = 0xFFE6EEF1.toInt()
private const val COLOR_MUTED = 0xFF9EB0B8.toInt()

class LifeSyncSummaryTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest
    ): ListenableFuture<TileBuilders.Tile> = serviceScope.future {
        val db = WearDatabase.getInstance(applicationContext)
        val dayKey = WearDayKey.today()
        val stepsRecord = db.stepsDao().getForDay(dayKey)
        val latestHr = db.heartRateDao().getLatest()
        val hydrationMl = db.hydrationDao().getTodayTotalMl(dayKey)
        val settings = db.settingsDao().get()
        val stepGoal = (settings?.dailyStepGoal ?: 8000L).coerceAtLeast(1L)

        val layout = buildTileLayout(
            context = applicationContext,
            deviceParameters = requestParams.deviceConfiguration,
            stepsText = stepsRecord?.steps?.toString() ?: getString(R.string.no_data_dash),
            stepsRatio = ((stepsRecord?.steps ?: 0L).toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f),
            hrText = latestHr?.let { "${it.bpm} bpm" } ?: getString(R.string.no_data_dash),
            hydrationText = "${hydrationMl} ml"
        )

        TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setFreshnessIntervalMillis(15 * 60 * 1000L)
            .setTileTimeline(
                TimelineBuilders.Timeline.Builder()
                    .addTimelineEntry(
                        TimelineBuilders.TimelineEntry.Builder()
                            .setLayout(
                                LayoutElementBuilders.Layout.Builder()
                                    .setRoot(layout)
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ListenableFuture<ResourceBuilders.Resources> = serviceScope.future {
        ResourceBuilders.Resources.Builder()
            .setVersion(RESOURCES_VERSION)
            .build()
    }

    private fun buildTileLayout(
        context: Context,
        deviceParameters: DeviceParametersBuilders.DeviceParameters,
        stepsText: String,
        stepsRatio: Float,
        hrText: String,
        hydrationText: String
    ): LayoutElementBuilders.LayoutElement {
        val openAppAction = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(context.packageName)
                    .setClassName(MainActivity::class.java.name)
                    .build()
            )
            .build()
        val clickable = ModifiersBuilders.Clickable.Builder()
            .setId("open_lifesync")
            .setOnClick(openAppAction)
            .build()

        val progressArc = LayoutElementBuilders.Arc.Builder()
            .setAnchorAngle(
                androidx.wear.protolayout.DimensionBuilders.degrees(0f)
            )
            .addContent(
                LayoutElementBuilders.ArcLine.Builder()
                    .setLength(androidx.wear.protolayout.DimensionBuilders.degrees(360f * stepsRatio))
                    .setThickness(dp(4f))
                    .setColor(argb(COLOR_TEAL))
                    .build()
            )
            .build()

        val metricsCard = LayoutElementBuilders.Row.Builder()
            .setWidth(expand())
            .setHeight(wrap())
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(COLOR_SURFACE))
                            .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(16f)).build())
                            .build()
                    )
                    .setPadding(
                        ModifiersBuilders.Padding.Builder()
                            .setStart(dp(12f))
                            .setEnd(dp(12f))
                            .setTop(dp(8f))
                            .setBottom(dp(8f))
                            .build()
                    )
                    .setClickable(clickable)
                    .build()
            )
            .addContent(
                metricColumn(context, "Steps", stepsText, COLOR_TEAL)
            )
            .addContent(
                LayoutElementBuilders.Spacer.Builder().setWidth(dp(8f)).build()
            )
            .addContent(
                metricColumn(context, "HR", hrText, COLOR_CORAL)
            )
            .build()

        val primary = PrimaryLayout.Builder(deviceParameters)
            .setResponsiveContentInsetEnabled(true)
            .setPrimaryLabelTextContent(
                Text.Builder(context, "LifeSync")
                    .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                    .setColor(argb(COLOR_TEAL))
                    .build()
            )
            .setContent(
                LayoutElementBuilders.Column.Builder()
                    .setWidth(expand())
                    .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                    .addContent(metricsCard)
                    .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(6f)).build())
                    .addContent(
                        Text.Builder(context, "Water: $hydrationText")
                            .setTypography(Typography.TYPOGRAPHY_CAPTION2)
                            .setColor(argb(COLOR_MUTED))
                            .build()
                    )
                    .build()
            )
            .setPrimaryChipContent(
                CompactChip.Builder(context, context.getString(R.string.tile_open_app), clickable, deviceParameters)
                    .setChipColors(ChipColors(argb(COLOR_TEAL), argb(COLOR_ON_TEAL)))
                    .build()
            )
            .build()

        return LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setBackground(
                        ModifiersBuilders.Background.Builder().setColor(argb(COLOR_BG)).build()
                    )
                    .build()
            )
            .addContent(primary)
            .addContent(progressArc)
            .build()
    }

    private fun metricColumn(
        context: Context,
        label: String,
        value: String,
        valueColor: Int
    ): LayoutElementBuilders.LayoutElement = LayoutElementBuilders.Column.Builder()
        .setWidth(expand())
        .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
        .addContent(
            Text.Builder(context, label)
                .setTypography(Typography.TYPOGRAPHY_CAPTION2)
                .setColor(argb(COLOR_MUTED))
                .build()
        )
        .addContent(
            Text.Builder(context, value)
                .setTypography(Typography.TYPOGRAPHY_TITLE3)
                .setColor(argb(valueColor))
                .build()
        )
        .build()
}
