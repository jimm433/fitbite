package app.fitbite

import android.app.Application
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.compose
import app.fitbite.feature.widget.BoardWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Glance 每一層最多放 10 個，多的會悄悄不見；確認總覽小工具最下面的按鈕真的在。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "zh-rTW-w384dp-h832dp-xhdpi")
class BoardWidgetTest {
    @Test
    fun bottomButtonsAreThere() {
        val app = RuntimeEnvironment.getApplication()
        val views = runBlocking {
            CoroutineScope(Dispatchers.IO).async { BoardWidget().compose(app, size = DpSize(340.dp, 400.dp)) }.await()
        }
        val texts = texts(views.apply(app, FrameLayout(app)))
        listOf("搜尋食物", "今天紀錄", "+1 杯水").forEach { assertTrue("$it 不在 $texts", it in texts) }
    }

    private fun texts(view: View): List<String> = when (view) {
        is TextView -> listOf(view.text.toString())
        is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }
}
