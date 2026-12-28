package app.fitbite.core.mascot

import app.fitbite.core.model.Coat
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.of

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

/** 自己的夥伴換上異色就用改色的那張。 */
fun pixelSheet(mascot: Mascot, coats: Set<Coat>): Int = coats.of(mascot)?.let(::pixelSheet) ?: pixelSheet(mascot)

/** 現在該用左邊數來第幾格；[n] 是四格裡的第幾格。和網頁版的 arena.js 一致。 */
fun battleFrame(pose: BattlePose, n: Int = 0): Int = when (pose) {
    BattlePose.IDLE -> 7
    BattlePose.ATTACK -> n
    BattlePose.CAST, BattlePose.HELP -> 4 + n
    BattlePose.HURT -> 8 + n
    BattlePose.DOWN -> 12 + n
    BattlePose.WIN -> 16
}

/** 平常的蛋，每一格和停多久（毫秒）。 */
val EggIdle = listOf(R.drawable.egg_idle_0 to 950, R.drawable.egg_idle_1 to 220, R.drawable.egg_idle_2 to 220, R.drawable.egg_idle_3 to 340)

private val EggCare = listOf(R.drawable.egg_care_0 to 230, R.drawable.egg_care_1 to 260, R.drawable.egg_care_2 to 420, R.drawable.egg_care_3 to 260)
private val EggWarm = listOf(R.drawable.egg_warm_0 to 280, R.drawable.egg_warm_1 to 290, R.drawable.egg_warm_2 to 520, R.drawable.egg_warm_3 to 300)

private val EggCrack = listOf(
    R.drawable.egg_crack_0 to 520, R.drawable.egg_crack_1 to 490, R.drawable.egg_crack_2 to 450, R.drawable.egg_crack_3 to 230,
)

/** 每隻從蛋裡跳出來的四格。 */
private val EggBorn = mapOf(
    Mascot.MOCHI to listOf(R.drawable.egg_mochi_0, R.drawable.egg_mochi_1, R.drawable.egg_mochi_2, R.drawable.egg_mochi_3),
)

/** 蛋裂開後有幾格：裂開四格、跳出來四格。 */
const val EGG_HATCH = 8

/** 照顧三次就孵出來：拍拍、保暖、再拍拍。和網頁版的 battle.jsx 一致。 */
fun eggCares(pet: Mascot): List<List<Pair<Int, Int>>> =
    listOf(EggCare, EggWarm, EggCare + EggCrack + EggBorn.getValue(pet).zip(listOf(480, 560, 290, 1000)))
