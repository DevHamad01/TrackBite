package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.ui.components.SummaryCarouselCard
import com.example.ui.viewmodel.SummaryMetrics
import com.example.ui.theme.JournableTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class SummaryCardScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun summary_card_screenshot() {
    composeTestRule.setContent { JournableTheme { SummaryCarouselCard(SummaryMetrics(foodCalories = 1200, exerciseCalories = 300, remainingCalories = 1623)) } }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/summary_card.png")
  }
}
