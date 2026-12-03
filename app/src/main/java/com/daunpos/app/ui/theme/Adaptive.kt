package com.daunpos.app.ui.theme

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Material adaptive width breakpoints based on the app window, not the physical device model.
 * Compact: < 600 dp; Medium: 600–839 dp; Expanded: >= 840 dp.
 *
 * Using screenWidthDp means split-screen, freeform windows and foldable posture changes
 * are reflected in the layout decision instead of relying on smallestScreenWidthDp.
 */
enum class WindowWidthClass { COMPACT, MEDIUM, EXPANDED }

val Configuration.windowWidthClass: WindowWidthClass
    get() = when {
        screenWidthDp < 600 -> WindowWidthClass.COMPACT
        screenWidthDp < 840 -> WindowWidthClass.MEDIUM
        else -> WindowWidthClass.EXPANDED
    }

/** True when the current app window is at least Medium (>= 600 dp, e.g. Tablet Portrait or Landscape). */
val Configuration.isTablet: Boolean
    get() = windowWidthClass != WindowWidthClass.COMPACT

/**
 * True when the current app window has enough horizontal width (>= 840 dp, e.g. Tablet Landscape)
 * for multi-pane / 2-column / 3-column side-by-side layouts without squishing content.
 * Tablet Portrait (600-839 dp / MEDIUM) should use spacious single-pane layouts instead.
 */
val Configuration.isExpandedTablet: Boolean
    get() = windowWidthClass == WindowWidthClass.EXPANDED

@Composable
fun isTabletDevice(): Boolean = LocalConfiguration.current.isTablet

@Composable
fun isExpandedTabletDevice(): Boolean = LocalConfiguration.current.isExpandedTablet

@Composable
fun currentWindowWidthClass(): WindowWidthClass = LocalConfiguration.current.windowWidthClass
