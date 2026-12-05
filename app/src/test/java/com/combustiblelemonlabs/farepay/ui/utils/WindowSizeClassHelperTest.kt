package com.combustiblelemonlabs.farepay.ui.utils

import android.content.res.Configuration
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Unit tests for [isTabletSize].
 *
 * Verifies tablet size detection logic based on screen width density pixels.
 */
class WindowSizeClassHelperTest {

    @Test
    fun `isTabletSize returns true for screen width at 600dp`() {
        // Arrange
        val tabletConfig = Configuration().apply {
            screenWidthDp = 600
        }

        // Act
        val result = isTabletSize(tabletConfig)

        // Assert
        assertTrue(result, "Screen width of 600dp should be detected as tablet size")
    }

    @Test
    fun `isTabletSize returns true for screen width above 600dp`() {
        // Arrange
        val largeTabletConfig = Configuration().apply {
            screenWidthDp = 800
        }

        // Act
        val result = isTabletSize(largeTabletConfig)

        // Assert
        assertTrue(result, "Screen width of 800dp should be detected as tablet size")
    }

    @Test
    fun `isTabletSize returns false for screen width below 600dp`() {
        // Arrange
        val phoneConfig = Configuration().apply {
            screenWidthDp = 599
        }

        // Act
        val result = isTabletSize(phoneConfig)

        // Assert
        assertFalse(result, "Screen width of 599dp should not be detected as tablet size")
    }

    @Test
    fun `isTabletSize returns false for small phone width`() {
        // Arrange
        val smallPhoneConfig = Configuration().apply {
            screenWidthDp = 360
        }

        // Act
        val result = isTabletSize(smallPhoneConfig)

        // Assert
        assertFalse(result, "Screen width of 360dp should not be detected as tablet size")
    }

    @Test
    fun `isTabletSize returns false for default configuration`() {
        // Arrange
        val defaultConfig = Configuration()

        // Act
        val result = isTabletSize(defaultConfig)

        // Assert
        assertFalse(result, "Default configuration with 0dp screen width should not be tablet size")
    }
}
