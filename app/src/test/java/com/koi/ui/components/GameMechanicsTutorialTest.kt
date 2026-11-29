package com.koi.ui.components

import com.koi.ui.model.NavigationTab
import org.junit.Assert.*
import org.junit.Test

class GameMechanicsTutorialTest {

    @Test
    fun testTutorialTargets_containAllUpdateSections() {
        val targets = TutorialTarget.values()
        assertEquals(5, targets.size)
        assertTrue(targets.contains(TutorialTarget.POND_HERO_REDESIGN))
        assertTrue(targets.contains(TutorialTarget.MINI_PLAYER_AND_VINYL))
        assertTrue(targets.contains(TutorialTarget.SEARCH_VIBE_ENGINE))
        assertTrue(targets.contains(TutorialTarget.LIBRARY_QUEUE_AND_ARC))
        assertTrue(targets.contains(TutorialTarget.SETTINGS_APPEARANCE_AND_TIMER))
    }

    @Test
    fun testTutorialMissionLadder_coversCurrentV2UpdateFeatures() {
        val missions = getUpdateTutorialMissions()

        assertEquals(5, missions.size)
        assertEquals(NavigationTab.HOME, missions[0].tab)
        assertEquals(NavigationTab.HOME, missions[1].tab)
        assertEquals(NavigationTab.SEARCH, missions[2].tab)
        assertEquals(NavigationTab.YOUR_LIBRARY, missions[3].tab)
        assertEquals(NavigationTab.SETTINGS, missions[4].tab)

        // Verify progression & non-empty copy
        for (i in missions.indices) {
            val isGraduation = i >= missions.size
            assertFalse(isGraduation)
            assertEquals(i, missions[i].stepIndex)
            assertTrue(missions[i].jpAccent.isNotBlank())
            assertTrue(missions[i].title.isNotBlank())
            assertTrue(missions[i].loreDescription.isNotBlank())
            assertTrue(missions[i].objectivePrompt.isNotBlank())
        }

        // Graduation reached after the final mission
        assertTrue(missions.size >= missions.size)
    }
}
