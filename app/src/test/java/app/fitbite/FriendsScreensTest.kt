package app.fitbite

import org.robolectric.Shadows.shadowOf
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsActions
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.model.DayClock
import app.fitbite.feature.friends.FriendsScreen
import app.fitbite.feature.friends.FriendsUiState
import app.fitbite.feature.friends.MyAccount
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 好友分頁真的點點看：點好友打開對話，再從對話打開對方的資料。 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rTW-w384dp-h832dp-xhdpi")
class FriendsScreensTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun openFriend() {
        // 夥伴會一直動，畫面不會靜止，所以時間自己推。
        rule.mainClock.autoAdvance = false
        val day = DayClock.today().toEpochDay()
        val state = FriendsUiState(
            loading = false,
            signedIn = true,
            account = MyAccount("me", "柚子", "ABC123", streak = 12, lastLoggedDay = day),
            friends = listOf(
                FriendStatus("a", "林廷叡", "KAKA", 1, 9, day, day, friendSinceDay = day - 20, meals = listOf("蛋餅", "雞腿便當"), mealsDay = day),
                FriendStatus("b", "阿哲", "SHIBA", 3, 0, day - 2, null, friendSinceDay = day - 5),
            ),
        )
        rule.setContent {
            FitBiteTheme(darkTheme = true) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    FriendsScreen(
                        state = state, busy = false, sentVersion = 0, sentToday = { _, _ -> false },
                        onAdd = {}, onAccept = {}, onDecline = {}, onCancel = {}, onRemoveFriend = {}, onSend = { _, _ -> },
                        onShareCode = {}, onRename = {}, onSignOut = {}, onDeleteCloud = {}, onInboxSeen = {}, onDeleteInbox = {},
                    )
                }
            }
        }
        settle()
        // 清單、加好友、大家的今天、設定都在這一頁打得開。
        shot("friends-page")
        tap("大家的今天")
        rule.onNodeWithText("一次跟大家互動").assertExists()
        back()
        rule.onNodeWithText("一次跟大家互動").assertDoesNotExist()
        tapIcon("加好友")
        rule.onNodeWithText("朋友給我代碼").assertExists()
        back()
        tapIcon("我的好友設定")
        rule.onNodeWithText("暫停分享").assertExists()
        back()

        tap("林廷叡")
        // 互動收在笑臉裡，分四類，切過去才看得到那一類的三個。
        rule.onNodeWithText("推薦食物").assertDoesNotExist()
        tapIcon("互動和貼圖")
        tap("一起吃")
        rule.onNodeWithText("推薦食物").assertExists()
        // 點名字看對方的資料。
        tapIcon("林廷叡 的資料與設定")
        rule.onNodeWithText("我們的小檔案").assertExists()
    }

    private fun back() {
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)).performSemanticsAction(SemanticsActions.Dismiss)
        settle()
    }

    private fun tapIcon(description: String) {
        rule.onNode(hasContentDescription(description) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        settle()
    }

    private fun tap(text: String) {
        rule.onNode(hasText(text) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        settle()
    }

    private fun settle() = repeat(5) {
        rule.mainClock.advanceTimeBy(300)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun shot(name: String) =
        rule.onRoot().captureRoboImage("${System.getProperty("screens.dir") ?: "build/screens"}/$name.png")
}
