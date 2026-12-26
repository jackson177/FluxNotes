package studio.flux.notes

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34], qualifiers="w392dp-h860dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExpressiveTest {
    @get:Rule val ui = createAndroidComposeRule<Main>()

    @Test fun switchTabsFilterAndCustomize() {
        ui.onNodeWithText("Weekend plans").assertIsDisplayed()
        ui.onNodeWithText("Lists").performClick()
        ui.onNodeWithText("Checklists").assertIsDisplayed()
        ui.onNodeWithText("All").performClick()
        ui.onAllNodesWithText("Books").onLast().performClick()
        ui.onNodeWithText("New notebook").assertIsDisplayed()
        ui.onAllNodesWithText("Notes").onLast().performClick()
        ui.onNodeWithText("New note").performClick()
        ui.onNodeWithContentDescription("Color and paper").performClick()
        ui.onNodeWithText("All 18").performClick()
        ui.onNodeWithText("Loop").performScrollTo().performClick()
        ui.onNodeWithText("Ruled").performScrollTo().performClick()
        ui.runOnIdle {
            check(ui.activity.db.notes.first().cover==17)
            check(ui.activity.db.notes.first().paper==3)
        }
    }
}
