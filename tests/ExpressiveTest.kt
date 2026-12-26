package studio.flux.notes

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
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

    private fun preview(label:String) {
        val view=ui.runOnIdle {
            val root=ui.activity.window.decorView
            android.graphics.Bitmap.createBitmap(root.width,root.height,android.graphics.Bitmap.Config.ARGB_8888).also {
                root.draw(android.graphics.Canvas(it))
            }
        }
        val bitmap=android.graphics.Bitmap.createScaledBitmap(view,392,860,true)
        val stream=java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG,86,stream)
        android.util.Base64.encodeToString(stream.toByteArray(),2).chunked(3000).forEach { println("sample-$label $it") }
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
        runCatching { preview("editor") }
        ui.onNodeWithContentDescription("Color and paper").performClick()
        settle()
        ui.onNodeWithText("All 18",useUnmergedTree=true).performClick()
        settle()
        ui.onNodeWithText("Loop").performScrollTo().performClick()
        settle()
        ui.onNodeWithText("Ruled").performScrollTo().performClick()
        settle()
        settle()
        runCatching { preview("style") }
        ui.runOnIdle {
            check(ui.activity.db.notes.first().cover==17)
            check(ui.activity.db.notes.first().paper==3)
        }
    }
}
