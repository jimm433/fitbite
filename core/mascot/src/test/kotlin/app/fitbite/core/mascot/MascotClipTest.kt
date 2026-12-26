package app.fitbite.core.mascot

import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotClipTest {

    private fun frames(mascot: Mascot, action: MascotAction) =
        clipFrames(mascot, action) { File("src/main/assets/$it").exists() }

    @Test
    fun everyPoseChangeHasTweens() {
        for (mascot in Mascot.entries) for (action in MascotAction.entries) {
            val keys = mascotFrames(mascot, action)
            assertEquals("$mascot $action", keys.size * (TWEENS + 1), frames(mascot, action).size)
        }
    }

    @Test
    fun totalLengthStaysTheSame() {
        for (action in MascotAction.entries) {
            val original = mascotFrames(Mascot.KAKA, action).sumOf { it.durationMs }.toFloat()
            assertEquals(original, frames(Mascot.KAKA, action).map { it.durationMs }.sum(), 1f)
        }
    }

    @Test
    fun posesChangeAtLeast25TimesPerSecond() {
        val tweens = frames(Mascot.KAKA, MascotAction.WALK).filter { it.tween > 0 }
        assertTrue(tweens.all { it.durationMs <= 40f })
    }

    @Test
    fun goingBackPlaysTheSameTweensInReverse() {
        val exists = { path: String -> path.startsWith("mascot/kaka/wave_1-wave_2-") }
        assertEquals("mascot/kaka/wave_1-wave_2-2.webp", tweenAsset(Mascot.KAKA, "wave_1", "wave_2", 2, exists))
        assertEquals("mascot/kaka/wave_1-wave_2-6.webp", tweenAsset(Mascot.KAKA, "wave_2", "wave_1", 2, exists))
    }

    @Test
    fun withoutTweensTheOriginalFramesStillPlay() {
        val frames = clipFrames(Mascot.KAKA, MascotAction.WALK) { false }
        assertEquals(mascotFrames(Mascot.KAKA, MascotAction.WALK), frames.map { it.key })
    }
}
