package com.absinthe.libchecker.domain.statistics.reference.ui

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.absinthe.libchecker.R
import com.absinthe.libchecker.annotation.NATIVE
import com.absinthe.libchecker.database.RulesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibReferenceActionBarIconInstrumentedTest {
  @get:org.junit.Rule val compose = createEmptyComposeRule()

  @Test
  fun oversizedIconsAreBoundedWithoutStretchingOrUpscaling() {
    for ((width, height) in listOf(1024 to 1024, 1024 to 256, 256 to 1024, 12 to 6)) {
      val icon = GradientDrawable().apply { setSize(width, height) }.boundedReferenceIcon(24)
      assertTrue(icon.intrinsicWidth in 1..24)
      assertTrue(icon.intrinsicHeight in 1..24)
      assertEquals(width.toFloat() / height, icon.intrinsicWidth.toFloat() / icon.intrinsicHeight, 0.001f)
      assertEquals(minOf(24, maxOf(width, height)), maxOf(icon.intrinsicWidth, icon.intrinsicHeight))
    }
  }

  @Test
  fun actionBarShowsReferenceIcon() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val rule = requireNotNull(runBlocking { RulesRepository.getRule("libAGFX.so", NATIVE, true) })
    assertNotEquals(R.drawable.ic_question, rule.iconRes)
    val intent = Intent(context, LibReferenceActivity::class.java)
      .putExtra(EXTRA_REF_NAME, "libAGFX.so")
      .putExtra(EXTRA_REF_LABEL, "BytePlus RTC")
      .putExtra(EXTRA_REF_TYPE, NATIVE)

    ActivityScenario.launch<LibReferenceActivity>(intent).use {
      val tag = "reference_icon_${rule.iconRes}"
      compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
      compose.onNodeWithTag(tag, useUnmergedTree = true).assertIsDisplayed().assertWidthIsEqualTo(24.dp).assertHeightIsEqualTo(24.dp)
      compose.onNodeWithText("libAGFX.so").assertIsDisplayed()
      compose.onNodeWithText("BytePlus RTC").assertIsDisplayed()
    }
  }
}
