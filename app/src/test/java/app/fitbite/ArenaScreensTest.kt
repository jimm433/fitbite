package app.fitbite

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.PetEvent
import app.fitbite.core.domain.Rewards
import app.fitbite.core.model.Coat
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.Outfit
import app.fitbite.feature.profile.ArenaScreen
import app.fitbite.feature.profile.BattleScreen
import app.fitbite.feature.profile.LocalCoats
import app.fitbite.feature.profile.NewCoat
import app.fitbite.feature.profile.StagesScreen
import app.fitbite.feature.profile.TeamScreen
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
            FitBiteTheme(darkTheme = false) { ArenaScreen(listOf(Mascot.SHIBA), listOf(foe), stage = stage, rewards = rewards, ults = listOf(Battle.Ult.FINAL), onWin = { onWin() }) }
        }
        rule.mainClock.autoAdvance = false
        // 圖在背景讀，等它畫上去。
        Thread.sleep(2_000)
        forward(100)
    }

    @Test
    fun eventBoss() {
        val raid = PetEvent("boss1", Mascot.BEAR, "", "", 0, 6, kind = PetEvent.Kind.BOSS)
        rule.setContent { FitBiteTheme(darkTheme = false) { BattleScreen(rewards, Mascot.SHIBA, raids = listOf(raid)) } }
        Thread.sleep(2_000)
        rule.onNodeWithText("限時大魔王").performScrollTo()
        snap("raid-lobby")
    }

    @Test
    fun eventBossWin() {
        var won = 0
        rule.setContent {
            FitBiteTheme(darkTheme = false) {
                ArenaScreen(listOf(Mascot.SHIBA), listOf(Battle.eventFoe(Mascot.BEAR, 0).copy(hp = 1)), stage = 0, rewards = rewards, event = true, prize = Outfit.Hat.HORNS, onWin = { won++; Rewards.EVENT_POINTS })
            }
        }
        rule.mainClock.autoAdvance = false
        Thread.sleep(2_000)
        forward(100)
        snap("raid-start")
        tap(shiba[Battle.BASIC])
        playUntil("打贏大魔王，拿到 50 點和魔王角")
        forward(600)
        snap("raid-win")
        assertEquals(1, won)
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
        playUntil("1-3 空手上陣")
        tap("開始對戰")
        assertEquals(3, fought)
        rule.onNodeWithContentDescription("下一個世界").performClick()
        playUntil("先打贏上一個世界的關主")
        Thread.sleep(1_000)
        forward(100)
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

    private fun openTeam(at: Int, state: Rewards.State, onChoose: (Int, Mascot) -> Unit = { _, _ -> }, onFight: (Int) -> Unit = {}) {
        rule.setContent { FitBiteTheme(darkTheme = false) { TeamScreen(state, Mascot.SHIBA, at, onChoose = onChoose, onFight = onFight) } }
        rule.mainClock.autoAdvance = false
        Thread.sleep(1_500)
        forward(100)
    }

    /** 自己的卡卡是異色，對面的還是原本的樣子。 */
    @Test
    fun coatsAreOnlyMine() {
        rule.setContent {
            CompositionLocalProvider(LocalCoats provides setOf(Coat.SNOW)) {
                FitBiteTheme(darkTheme = false) { ArenaScreen(listOf(Mascot.KAKA), listOf(Battle.Entrant(Mascot.KAKA, 900, 1)), stage = 1, rewards = rewards) }
            }
        }
        rule.mainClock.autoAdvance = false
        Thread.sleep(2_000)
        forward(100)
        snap("coat")
        rule.onNodeWithText("卡卡").assertExists()
        tap(Battle.fighter(Mascot.KAKA).moves[0])
        playUntil("雪白卡卡使出${Battle.fighter(Mascot.KAKA).moves[0]}")
        repeat(3) {
            playUntil("換你出招")
            tap(Battle.fighter(Mascot.KAKA).moves[0])
            forward(200)
        }
        playUntil("換你出招")
        tap(Battle.fighter(Mascot.KAKA).ults[0])
        forward(500)
        snap("coat-ult")
    }

    @Test
    fun drawnCoatShowsItself() {
        var taken = 0
        rule.setContent { FitBiteTheme(darkTheme = false) { NewCoat(Coat.SAKURA, onClose = {}) { taken++ } } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("是櫻花狐狐！").fetchSemanticsNodes().isNotEmpty() }
        Thread.sleep(1_000)
        rule.onNode(isDialog()).captureRoboImage("$dir/arena-coat-new.png")
        tap("換上牠")
        assertEquals(1, taken)
    }

    /** 三對三選隊伍：先點位置，再點要換誰。 */
    @Test
    fun teamPick() {
        var chosen: Pair<Int, Mascot>? = null
        var fought = 0
        openTeam(0, rewards.copy(hatched = setOf(Mascot.MOCHI)), onChoose = { slot, pet -> chosen = slot to pet }) { fought = it }
        rule.onNodeWithContentDescription("第 2 個上場：卡卡").performClick()
        playUntil("第 2 個上場，換成誰？")
        rule.onNodeWithContentDescription("糯糯，雷屬性，有利").performClick()
        assertEquals(1 to Mascot.MOCHI, chosen)
        snap("team")
        tap("開始對戰")
        assertEquals(1, fought)
    }

    @Test
    @Config(qualifiers = "zh-rTW-w320dp-h568dp-xhdpi")
    fun teamSmall() {
        openTeam(20, rewards.copy(teams = 19))
        snap("team-small")
    }

    /** 三對三：主動換一次，倒下時選下一隻，三隻都倒就輸。 */
    @Test
    fun teamFight() {
        val pets = listOf(Mascot.SHIBA, Mascot.KAKA, Mascot.CAT)
        val foes = Battle.teamFoes(10).map { it.copy(hp = 900, atk = 150) }
        rule.setContent { FitBiteTheme(darkTheme = false) { ArenaScreen(pets, foes, stage = 0, rewards = rewards, team = 10) } }
        rule.mainClock.autoAdvance = false
        Thread.sleep(2_000)
        forward(100)
        snap("team-start")
        rule.onNodeWithContentDescription("換卡卡上場", substring = true).performClick()
        forward(400)
        snap("team-swap")
        playUntil("還可以出招")
        var picked = 0
        repeat(40) {
            if (rule.onAllNodesWithText("再接再厲").fetchSemanticsNodes().isNotEmpty()) return@repeat
            if (rule.onAllNodesWithText("換誰上場？").fetchSemanticsNodes().isNotEmpty()) {
                forward(400)
                if (picked++ == 0) snap("team-down")
                rule.onAllNodesWithText("體力 ", substring = true).onFirst().performClick()
            } else {
                pets.map { Battle.fighter(it).moves[0] }.firstOrNull { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }?.let { tap(it) }
            }
            forward(3_500)
        }
        playUntil("再接再厲")
        assertEquals(2, picked)
        forward(600)
        snap("team-lose")
    }
}
