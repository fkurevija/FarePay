package com.combustiblelemonlabs.farepay.ui.utils

import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.Composable

/**
 * Returns true when the screen is tablet-sized (screenWidthDp >= 600dp).
 */
fun isTabletSize(configuration: Configuration): Boolean =
    configuration.screenWidthDp >= 600

/**
 * Returns true when the current screen is tablet-sized (screenWidthDp >= 600dp).
 */
@Composable
fun isTabletSize(): Boolean =
    isTabletSize(LocalConfiguration.current)
