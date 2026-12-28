package app.fitbite.core.mascot

import app.fitbite.core.model.Mascot

/** 對戰時的動作。 */
enum class BattlePose { IDLE, ATTACK, CAST, HELP, HURT, DOWN, WIN }

/** 對戰用的像素圖，一張裡有四種大小：從第 [top] 列開始，每格 [cells]×[cells]。 */
enum class PixelSize(val top: Int, val cells: Int) { CUT(0, 72), BIG(72, 64), SMALL(136, 52), FAR(188, 44) }

/** 一隻的所有對戰動作，由 tools/mascot/gen_pixel.py 產生。 */
fun pixelSheet(mascot: Mascot): Int = when (mascot) {
    Mascot.KAKA -> R.drawable.pixel_kaka
    Mascot.CAT -> R.drawable.pixel_cat
    Mascot.SHIBA -> R.drawable.pixel_shiba
    Mascot.PENGUIN -> R.drawable.pixel_penguin
    Mascot.BUNNY -> R.drawable.pixel_bunny
    Mascot.BEAR -> R.drawable.pixel_bear
    Mascot.FOX -> R.drawable.pixel_fox
    Mascot.PANDA -> R.drawable.pixel_panda
    Mascot.MOCHI -> R.drawable.pixel_mochi
}

/** 有攻擊、放招、受傷、倒下各四格的角色；還沒有的用平常最像的動作代替。 */
private val DRAWN = setOf(Mascot.CAT, Mascot.SHIBA)

fun hasBattleArt(mascot: Mascot): Boolean = mascot in DRAWN

/** 現在該用左邊數來第幾格；[n] 是四格裡的第幾格。和網頁版的 arena.js 一致。 */
fun battleFrame(mascot: Mascot, pose: BattlePose, n: Int = 0): Int = if (mascot in DRAWN) {
    when (pose) {
        BattlePose.IDLE -> 7
        BattlePose.ATTACK -> n
        BattlePose.CAST, BattlePose.HELP -> 4 + n
        BattlePose.HURT -> 8 + n
        BattlePose.DOWN -> 12 + n
        BattlePose.WIN -> 16
    }
} else {
    when (pose) {
        BattlePose.IDLE -> 0
        BattlePose.ATTACK -> 1
        BattlePose.CAST, BattlePose.WIN -> 2
        BattlePose.HELP -> 3
        BattlePose.HURT -> 4
        BattlePose.DOWN -> 5
    }
}

val EggIdle = listOf(R.drawable.egg_idle_0, R.drawable.egg_idle_1, R.drawable.egg_idle_2, R.drawable.egg_idle_3)

/** 孵蛋的每一格和停多久（毫秒）：開心、發光、裂開、探頭。 */
val EggHatch = listOf(
    R.drawable.egg_care_0 to 260, R.drawable.egg_care_1 to 260, R.drawable.egg_care_2 to 420,
    R.drawable.egg_warm_0 to 260, R.drawable.egg_warm_1 to 280, R.drawable.egg_warm_2 to 460,
    R.drawable.egg_crack_0 to 420, R.drawable.egg_crack_1 to 480, R.drawable.egg_crack_2 to 620,
    R.drawable.egg_mochi_0 to 700, R.drawable.egg_mochi_1 to 700, R.drawable.egg_mochi_2 to 560,
)
