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

    private fun settle() {
        ui.mainClock.advanceTimeBy(1300)
        ui.waitForIdle()
    }

    @Test fun pressAloneDoesNotFillDestination() {
        settle()
        val books=ui.onNodeWithText("Books")
        books.performTouchInput { down(center) }
        ui.mainClock.advanceTimeBy(150)
        ui.onNodeWithTag("outline-1",useUnmergedTree=true).assertExists()
        ui.onNodeWithTag("solid-0",useUnmergedTree=true).assertExists()
        books.performTouchInput { up() }
        settle()
        ui.onNodeWithTag("solid-1",useUnmergedTree=true).assertExists()
        check(!pillCovers(.52f,1,96f))
        check(pillCovers(.8f,1,96f))
    }

    @Test fun compactCreateAndReturn() {
        settle()
        fun bounds()=ui.onNodeWithTag("create-note").fetchSemanticsNode().boundsInRoot
        val full=bounds()
        val group=ui.onNodeWithTag("create-group").fetchSemanticsNode().boundsInRoot
        ui.onNodeWithTag("grid-0").performTouchInput { swipeUp() }
        settle()
        val square=bounds()
        check(square.width==square.height && square.right==group.right && square.bottom==group.bottom) { "square=$square group=$group" }
        ui.onNodeWithContentDescription("New note").assertIsDisplayed().performClick()
        settle()
        ui.onNodeWithContentDescription("Back").performClick()
        settle()
        ui.onNodeWithContentDescription("New note").assertIsDisplayed()
        ui.onNodeWithTag("grid-0").performTouchInput { swipeDown() }
        settle()
        ui.onNodeWithText("New note",useUnmergedTree=true).assertIsDisplayed()
        ui.onNodeWithContentDescription("Templates").assertIsDisplayed()
        check(bounds()==full)
    }

    @Test fun switchTabsFilterAndCustomize() {
        settle()
        ui.onNodeWithText("Weekend plans").assertIsDisplayed()
        ui.onNodeWithText("Weekend plans").performTouchInput { swipeLeft() }
        settle()
        ui.onNodeWithText("Travel ideas").assertIsDisplayed()
        ui.onNodeWithText("Travel ideas").performTouchInput { swipeRight() }
        settle()
        ui.onNodeWithText("Weekend plans").assertIsDisplayed()
        ui.onNodeWithText("Lists").performClick()
        settle()
        ui.onNodeWithText("Checklists").assertIsDisplayed()
        ui.onNodeWithText("All").performClick()
        settle()
        ui.onNodeWithText("Books").performTouchInput { click() }
        settle()
        ui.onNodeWithText("New notebook").assertIsDisplayed()
        ui.onNodeWithText("Notes").performTouchInput { click() }
        settle()
        ui.onNodeWithText("New note",useUnmergedTree=true).performClick()
        settle()
        ui.onNodeWithContentDescription("Color and paper").performClick()
        settle()
        ui.onNodeWithText("All 18",useUnmergedTree=true).performClick()
        settle()
        ui.onNodeWithText("Loop").performScrollTo().performClick()
        settle()
        ui.onNodeWithText("Ruled").performScrollTo().performClick()
        settle()
        ui.runOnIdle {
            check(ui.activity.db.notes.first().cover==17)
            check(ui.activity.db.notes.first().paper==3)
        }
    }
}
