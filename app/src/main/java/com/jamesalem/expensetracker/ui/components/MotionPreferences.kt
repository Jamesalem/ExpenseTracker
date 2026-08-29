// ui/components/MotionPreferences.kt
package com.jamesalem.expensetracker.ui.components

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * Whether decorative animation should run right now.
 *
 * Compose's LocalAccessibilityManager only exposes timeout calculation in this version, so
 * there is no reduce-motion flag to read from it. The platform signal that does exist is
 * ANIMATOR_DURATION_SCALE, which is what "Remove animations" in Accessibility settings and
 * every developer-options animation toggle actually write; a value of 0 means the user has
 * asked for no motion.
 *
 * Also false inside `@Preview`, so tooling renders the settled state rather than frame zero
 * of an entry animation.
 *
 * @param enabled call-site override, for callers that want to force a chart to render
 * statically regardless of system settings.
 */
@Composable
fun rememberAnimationsEnabled(enabled: Boolean = true): Boolean {
    val context = LocalContext.current
    val inspecting = LocalInspectionMode.current
    val durationScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
    }
    return enabled && !inspecting && durationScale > 0f
}
