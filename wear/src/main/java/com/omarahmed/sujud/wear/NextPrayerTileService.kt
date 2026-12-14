package com.omarahmed.sujud.wear

import androidx.concurrent.futures.SuspendToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.DeviceParametersBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.TypeBuilders
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.types.LayoutString
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import com.omarahmed.sujud.core.Countdown
import com.omarahmed.sujud.core.PrayerEvent
import com.omarahmed.sujud.core.R
import com.omarahmed.sujud.core.TimeFormatter
import com.omarahmed.sujud.core.preferences
import kotlinx.coroutines.Dispatchers
import java.time.Duration
import java.time.Instant

class NextPrayerTileService : TileService() {
    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> =
        SuspendToFutureAdapter.launchFuture(Dispatchers.Default) { tile(requestParams) }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> =
        SuspendToFutureAdapter.launchFuture(Dispatchers.Default) {
            ResourceBuilders.Resources.Builder().setVersion(RESOURCES_VERSION).build()
        }

    private fun tile(request: RequestBuilders.TileRequest): TileBuilders.Tile {
        val device = request.deviceConfiguration
        val now = Instant.now()
        val timeline = TimelineBuilders.Timeline.Builder()
        val timetable = preferences.settings.timetable()
        if (timetable == null) {
            timeline.addTimelineEntry(
                TimelineBuilders.TimelineEntry.Builder().setLayout(layout(openApp(device))).build(),
            )
        } else {
            val events = timetable.events(now, days = 3).filter { it.time > now }.take(ENTRIES)
            var start = now
            for (event in events) {
                timeline.addTimelineEntry(
                    TimelineBuilders.TimelineEntry.Builder()
                        .setValidity(
                            TimelineBuilders.TimeInterval.Builder()
                                .setStartMillis(start.toEpochMilli())
                                .setEndMillis(event.time.toEpochMilli())
                                .build(),
                        )
                        .setLayout(layout(nextPrayer(device, event, start)))
                        .build(),
                )
                start = event.time
            }
        }
        return TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setTileTimeline(timeline.build())
            .setFreshnessIntervalMillis(Duration.ofHours(6).toMillis())
            .build()
    }

    private fun layout(root: LayoutElementBuilders.LayoutElement) =
        LayoutElementBuilders.Layout.Builder().setRoot(root).build()

    private fun openAppClickable() = ModifiersBuilders.Clickable.Builder()
        .setId("open")
        .setOnClick(
            ActionBuilders.LaunchAction.Builder()
                .setAndroidActivity(
                    ActionBuilders.AndroidActivity.Builder()
                        .setPackageName(packageName)
                        .setClassName(MainActivity::class.java.name)
                        .build(),
                )
                .build(),
        )
        .build()

    private fun openApp(device: DeviceParametersBuilders.DeviceParameters) =
        materialScope(this, device) {
            primaryLayout(
                mainSlot = { text(getString(R.string.open_app).layoutString) },
                onClick = openAppClickable(),
            )
        }

    private fun nextPrayer(device: DeviceParametersBuilders.DeviceParameters, event: PrayerEvent, from: Instant) =
        materialScope(this, device) {
            primaryLayout(
                titleSlot = { text(getString(event.prayer.label).layoutString) },
                mainSlot = {
                    LayoutElementBuilders.Column.Builder()
                        .addContent(
                            text(
                                text = countdown(event.time, from),
                                typography = Typography.NUMERAL_MEDIUM,
                            ),
                        )
                        .addContent(
                            text(
                                text = getString(R.string.at_time, TimeFormatter.of(this@NextPrayerTileService).format(event.time)).layoutString,
                                typography = Typography.BODY_MEDIUM,
                            ),
                        )
                        .build()
                },
                onClick = openAppClickable(),
            )
        }

    private fun countdown(target: Instant, from: Instant): LayoutString {
        return LayoutString(
            Countdown.string(from, target),
            dynamicCountdown(target),
            TypeBuilders.StringLayoutConstraint.Builder("00:00:00").build(),
        )
    }

    companion object {
        private const val RESOURCES_VERSION = "1"
        private const val ENTRIES = 8
    }
}
