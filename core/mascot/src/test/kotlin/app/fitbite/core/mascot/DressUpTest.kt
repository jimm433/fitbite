package app.fitbite.core.mascot

import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Outfit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DressUpTest {

    private fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    private fun dye(color: Int, scarf: Outfit.Scarf) = dyeScarf(color, scarfTint(scarf), scarf.brightness)

    /** 從每隻角色的領巾量到的顏色，偏黃的也要整片換到，不能留下綠色斑塊。 */
    @Test
    fun everyScarfShadeTurnsBlue() {
        val shades = listOf(rgb(157, 164, 121), rgb(161, 160, 122), rgb(134, 135, 87), rgb(143, 139, 95), rgb(171, 167, 123), rgb(152, 148, 106))
        for (shade in shades) {
            val dyed = dye(shade, Outfit.Scarf.BLUE)
            assertTrue(Integer.toHexString(dyed), (dyed and 0xFF) > (dyed shr 16 and 0xFF) + 30)
        }
    }

    @Test
    fun furStaysTheSame() {
        val fur = listOf(rgb(228, 167, 106), rgb(110, 112, 114), rgb(222, 186, 155), rgb(211, 189, 167), rgb(126, 123, 129), rgb(240, 228, 212), rgb(52, 50, 44))
        for (color in fur) for (scarf in Outfit.Scarf.entries) assertEquals(color, dye(color, scarf))
    }

    @Test
    fun everyPoseExceptCrownKnowsWhereTheHatGoes() {
        for (mascot in Mascot.entries) for (action in MascotAction.entries) for (frame in mascotFrames(mascot, action)) {
            // 糯糯戴皇冠的四張叫 reward，企企那張是 other_3。
            val crowned = frame.pose == "crown" || frame.pose.startsWith("reward") || frame.pose == "other_3"
            assertEquals("$mascot ${frame.pose}", !crowned, frame.resId in hatAnchors)
        }
    }
}
