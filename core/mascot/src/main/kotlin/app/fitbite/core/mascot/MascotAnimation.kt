package app.fitbite.core.mascot

import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import kotlinx.coroutines.delay

/**
 * 角色循環動畫。系統關閉動畫（減少動態效果）時只顯示第一格。
 */
@Composable
fun MascotAnimation(
    mascot: Mascot,
    action: MascotAction,
    modifier: Modifier = Modifier,
    contentDescription: String? = "${mascot.nameZh}正在${action.labelZh}",
) {
    val frames = remember(mascot, action) { mascotFrames(mascot, action) }
    val context = LocalContext.current
    val animate = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    var index by remember(mascot, action) { mutableIntStateOf(0) }
    if (animate) {
        LaunchedEffect(frames) {
            while (true) {
                delay(frames[index].durationMs.toLong())
                index = (index + 1) % frames.size
            }
        }
    }
    Image(
        painter = painterResource(frames[index].resId),
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

/** 角色的靜態頭像（揮手第一格），用於選擇清單與 Widget。 */
fun mascotPortrait(mascot: Mascot): Int = mascotFrames(mascot, MascotAction.WAVE).first().resId
