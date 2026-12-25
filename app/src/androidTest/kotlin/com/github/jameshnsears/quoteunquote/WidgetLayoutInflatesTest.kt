package com.github.jameshnsears.quoteunquote

import android.view.LayoutInflater
import android.widget.FrameLayout
import org.hamcrest.CoreMatchers.`is`
import org.hamcrest.MatcherAssert.assertThat
import org.junit.Test

/**
 * On-device inflation check for the widget layouts, run on the API 30
 * emulator in CI (and API 36). Guards against layouts/styles that only
 * resolve on newer APIs breaking the widget on the minSdk device.
 *
 * Rounded-corner clipping is intentionally not asserted here:
 * `android:clipToOutline` is API 31+, so on API 30 there is no framework
 * way to clip children to the rounded root background - corners are
 * cosmetic only. From API 31 the launcher masks the widget surface via
 * `android:radius` in the provider info.
 */
class WidgetLayoutInflatesTest : QuoteUnquoteModelUtility() {
    @Test
    fun widgetLayouts_inflateWithBackground() {
        val layouts =
            listOf(
                R.layout.quote_unquote_widget,
                R.layout.quote_unquote_widget_rhs,
                R.layout.quote_unquote_widget_no_toolbar,
                R.layout.quote_unquote_widget_system_theme_day,
                R.layout.quote_unquote_widget_system_theme_day_no_toolbar,
                R.layout.quote_unquote_widget_system_theme_night,
                R.layout.quote_unquote_widget_system_theme_night_no_toolbar,
            )
        for (layout in layouts) {
            val view =
                LayoutInflater.from(context).inflate(
                    layout,
                    FrameLayout(context),
                    false,
                )
            assertThat("layout $layout must have a background", view.background != null, `is`(true))
        }
    }
}
