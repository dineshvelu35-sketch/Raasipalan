package com.raasipalan.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Targeted emulator test (phase-2 checklist): bottom navigation, the India/Abroad filter chips,
 * the district searchable dropdown, keyboard text entry, and SharedPreferences-backed persistence
 * of language/theme/birth-chart data across a fresh Store instance (the same thing a real process
 * restart would read). Does not assume a particular starting language/theme -- it reads whatever
 * is currently persisted, switches to English through the literal "English" label (never
 * translated, so it's a safe anchor regardless of starting state), then asserts in English from
 * that point on.
 */
@RunWith(AndroidJUnit4::class)
class NavigationPersistenceTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private fun appContext() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun navigation_dropdown_keyboard_and_persistence_allWork() {
        val startLang = Store(appContext()).lang

        // 1) Bottom nav: reach Settings regardless of current language, then force English.
        composeTestRule.onNodeWithText(L.t("settings", startLang)).performClick()
        composeTestRule.onNodeWithText("English").performClick()
        composeTestRule.waitForIdle()

        // Theme radio buttons: switch to Light, then Dark, then back to System default -- each
        // must be clickable without crashing, and the choice must be readable back from Store.
        composeTestRule.onNodeWithText(L.t("light", 0)).performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, Store(appContext()).theme)
        composeTestRule.onNodeWithText(L.t("dark", 0)).performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, Store(appContext()).theme)
        composeTestRule.onNodeWithText(L.t("system", 0)).performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, Store(appContext()).theme)

        // 2) Bottom nav: Home and Jaathagam tabs (English labels now that lang was switched).
        composeTestRule.onNodeWithText(L.t("home", 0)).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(L.t("jaathagam", 0)).performClick()
        composeTestRule.waitForIdle()

        // 3) FilterChip toggle: Abroad hides the State/District fields, India shows them again.
        composeTestRule.onNodeWithText(L.t("abroad", 0)).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText(L.t("district", 0)).assertCountEquals(0)
        composeTestRule.onNodeWithText(L.t("india", 0)).performClick()
        composeTestRule.waitForIdle()
        // Count in the tree rather than assertIsDisplayed: this screen scrolls, so the field can
        // legitimately be laid out below the current viewport -- what matters here is that it's
        // back in the tree at all, not that it happens to be scrolled into view at this moment.
        composeTestRule.onAllNodesWithText(L.t("district", 0)).assertCountEquals(1)

        // 4) Searchable dropdown: type a partial query into the District field and pick the
        // full-name match from the filtered list below it. The query is deliberately a strict
        // prefix ("Madu"), not the full name, so the one node reading exactly "Madurai" is
        // unambiguously the dropdown item, not the field's own (partial) current text.
        composeTestRule.onNodeWithText(L.t("district", 0)).performTextReplacement("Madu")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Madurai").performClick()
        composeTestRule.waitForIdle()

        // 5) Keyboard entry: directly edit the lat/lon/tz fields (plain text-field typing).
        composeTestRule.onNodeWithText(L.t("lat", 0)).performTextReplacement("9.9252")
        composeTestRule.onNodeWithText(L.t("lon", 0)).performTextReplacement("78.1198")
        composeTestRule.onNodeWithText(L.t("tz", 0)).performTextReplacement("5.5")
        composeTestRule.waitForIdle()

        // 6) Calculate, then confirm the chart result section actually rendered.
        composeTestRule.onNodeWithText(L.t("calc", 0)).performClick()
        composeTestRule.waitForIdle()
        // Same reasoning as above: the result card renders well below the fold once the chart,
        // planet table etc. are added above it, so check it exists rather than that it's in view.
        composeTestRule.onAllNodesWithText(L.t("lagnam", 0), substring = true).assertCountEquals(1)
        // "Share as PDF" appears once the jaathagam is calculated.
        composeTestRule.onAllNodesWithText(L.t("sharePdf", 0)).assertCountEquals(1)

        // 7) Persistence: a brand-new Store instance (simulating a fresh process) must read back
        // the same language, theme and birth data -- not just what's held in Compose state.
        val reloaded = Store(appContext())
        assertEquals(0, reloaded.lang)
        assertEquals(0, reloaded.theme)
        val birth = reloaded.birth
        assertNotNull("birth data should have been saved by Calculate", birth)
        assertTrue(birth!!.city.contains("Madurai"))
        assertEquals("5.5", birth.tz)
    }
}
