package app.fitbite

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.Rewards
import app.fitbite.core.model.Mascot
import app.fitbite.feature.profile.ArenaScreen
import app.fitbite.feature.profile.BattleScreen
import app.fitbite.feature.profile.StagesScreen
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 對戰畫面：真的出招，停在動畫中間拍照，再打到分出勝負。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rTW-w384dp-h800dp-xhdpi")
class ArenaScreensTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val dir = System.getProperty("screens.dir") ?: "build/screens"
    private val rewards = Rewards.State(0, pastDays = 20, items = mapOf(Battle.Item.TEA to 1, Battle.Item.ORANGE to 2))
    private val shiba = Battle.fighter(Mascot.SHIBA).let { it.moves + it.ults.last() }

    private fun snap(name: String) = rule.onRoot().captureRoboImage("$dir/arena-$name.png")
    private fun tap(text: String) = rule.onNodeWithText(text).performClick()
    private fun forward(ms: Long) = rule.mainClock.advanceTimeBy(ms)

    /** 一直往前演，直到看得到這段字。 */
    private fun playUntil(text: String) {
        repeat(200) {
            if (rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()) return
            forward(100)
        }
        error("等不到「$text」")
    }

    private fun open(foe: Battle.Entrant, stage: Int = 1, onWin: () -> Int = { 0 }) {
        rule.setContent {
            FitBiteTheme(darkTheme = false) { ArenaScreen(Mascot.SHIBA, foe, stage = stage, rewards = rewards, ult = Battle.Ult.FINAL, onWin = { onWin() }) }
        }
        rule.mainClock.autoAdvance = false
        // 圖在背景讀，等它畫上去。
        Thread.sleep(2_000)
        forward(100)
    }

    @Test
    fun movesAndWin() {
        var wins = 0
        open(Battle.Entrant(Mascot.CAT, 260, 1)) { wins++; 5 }
        snap("start")
        rule.onNodeWithContentDescription("道具").performClick()
        playUntil(Battle.Item.TEA.nameZh)
        forward(400)
        snap("bag")
        tap(Battle.Item.TEA.nameZh)
        forward(400)
        snap("item")
        playUntil("還可以出招")
        tap(shiba[Battle.ULTIMATE])
        forward(650)
        snap("cutin")
        forward(1_250)
        snap("ultimate")
        repeat(30) {
            if (wins > 0) return@repeat
            repeat(100) { if (wins == 0 && rule.onAllNodesWithText("換你出招").fetchSemanticsNodes().isEmpty()) forward(100) }
            if (wins == 0) {
                tap(shiba[Battle.BASIC])
                forward(100)
            }
        }
        playUntil("勝利")
        forward(600)
        snap("win")
        assertEquals(1, wins)
    }

    @Test
    fun lose() {
        open(Battle.Entrant(Mascot.MOCHI, 900, 900))
        tap(shiba[Battle.ELEMENTAL])
        forward(750)
        snap("elemental")
        repeat(30) {
            if (rule.onAllNodesWithText("再接再厲").fetchSemanticsNodes().isNotEmpty()) return@repeat
            forward(1_000)
            if (rule.onAllNodesWithText("換你出招").fetchSemanticsNodes().isNotEmpty()) tap(shiba[Battle.BASIC])
        }
        playUntil("再接再厲")
        forward(600)
        snap("lose")
    }

    @Test
    @Config(qualifiers = "zh-rTW-w320dp-h568dp-xhdpi")
    fun smallScreen() {
        open(Battle.Entrant(Mascot.BEAR, 300, 20, boss = true))
        snap("small")
    }

    /** 平板和攤開的折疊機。 */
    @Test
    @Config(qualifiers = "zh-rTW-w800dp-h600dp-xhdpi")
    fun wideScreen() {
        open(Battle.Entrant(Mascot.PENGUIN, 200, 20, boss = true))
        snap("wide")
    }

    /** 大廳的絕招卡：點還沒學會的看得到要幾級，點會的就帶上。 */
    @Test
    fun ultDeck() {
        var worn: Battle.Ult? = null
        rule.setContent {
            FitBiteTheme(darkTheme = false) { BattleScreen(rewards, Mascot.SHIBA, level = 4, onEquip = { _, ult -> worn = ult }) }
        }
        val names = Battle.fighter(Mascot.SHIBA).ults
        rule.onNodeWithText(names[3]).performScrollTo().performClick()
        assertEquals(null, worn)
        rule.onNodeWithText(names[2]).performClick()
        assertEquals(Battle.Ult.PIERCE, worn)
        // 圖在背景讀，等它畫上去。
        Thread.sleep(1_000)
        snap("deck")
    }

    private val journey = rewards.copy(stage = 6, stars = mapOf(1 to 7, 2 to 7, 3 to 3, 4 to 5, 5 to 1, 6 to 7))

    /** 闖關地圖：選別關、換世界、開打。 */
    @Test
    fun stageMap() {
        var fought = 0
        rule.setContent { FitBiteTheme(darkTheme = false) { StagesScreen(journey, Mascot.SHIBA, onFight = { fought = it }) } }
        rule.mainClock.autoAdvance = false
        Thread.sleep(1_500)
        forward(100)
        snap("map")
        rule.onNodeWithContentDescription("第 3 關，2 顆星").performClick()
        forward(100)
        rule.onNodeWithText("1-3 空手上陣").assertExists()
        tap("開始對戰")
        assertEquals(3, fought)
        rule.onNodeWithContentDescription("下一個世界").performClick()
        forward(100)
        Thread.sleep(1_000)
        forward(100)
        rule.onNodeWithText("先打贏上一個世界的關主").assertExists()
        tap("還沒開")
        assertEquals(3, fought)
        snap("map-shut")
    }

    @Test
    @Config(qualifiers = "zh-rTW-w320dp-h568dp-xhdpi")
    fun smallMap() {
        rule.setContent { FitBiteTheme(darkTheme = false) { StagesScreen(journey.copy(stage = 45), Mascot.KAKA) } }
        rule.mainClock.autoAdvance = false
        Thread.sleep(1_500)
        forward(100)
        snap("map-small")
    }
}
