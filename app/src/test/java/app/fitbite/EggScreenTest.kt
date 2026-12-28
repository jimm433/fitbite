package app.fitbite

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.feature.profile.EggScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class EggScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun threeCaresHatchTheEgg() {
        var hatched = 0
        rule.setContent { FitBiteTheme { EggScreen(hatched = false, onHatched = { hatched++ }) } }
        for (care in listOf("拍拍蛋", "幫蛋保暖", "再拍拍蛋")) {
            assertEquals(0, hatched)
            await(care)
            rule.onNodeWithText(care).assertIsEnabled().performClick()
        }
        await("是糯糯！")
        assertEquals(1, hatched)
    }

    private fun await(text: String) = rule.waitUntil("等不到「$text」", 20_000) {
        rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
}
