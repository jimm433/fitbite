package app.fitbite.core.mascot

import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction

/** 對戰時的動作。 */
enum class BattlePose { IDLE, ATTACK, CAST, HELP, HURT, DOWN, WIN }

/** 四格對戰圖，依序是攻擊、放招、受傷、倒下；還沒有的角色不在這裡。 */
private val DRAWN: Map<Mascot, List<List<Int>>> = mapOf(
    Mascot.CAT to listOf(
        listOf(R.drawable.battle_cat_attack_0, R.drawable.battle_cat_attack_1, R.drawable.battle_cat_attack_2, R.drawable.battle_cat_attack_3),
        listOf(R.drawable.battle_cat_cast_0, R.drawable.battle_cat_cast_1, R.drawable.battle_cat_cast_2, R.drawable.battle_cat_cast_3),
        listOf(R.drawable.battle_cat_hurt_0, R.drawable.battle_cat_hurt_1, R.drawable.battle_cat_hurt_2, R.drawable.battle_cat_hurt_3),
        listOf(R.drawable.battle_cat_down_0, R.drawable.battle_cat_down_1, R.drawable.battle_cat_down_2, R.drawable.battle_cat_down_3),
    ),
    Mascot.SHIBA to listOf(
        listOf(R.drawable.battle_shiba_attack_0, R.drawable.battle_shiba_attack_1, R.drawable.battle_shiba_attack_2, R.drawable.battle_shiba_attack_3),
        listOf(R.drawable.battle_shiba_cast_0, R.drawable.battle_shiba_cast_1, R.drawable.battle_shiba_cast_2, R.drawable.battle_shiba_cast_3),
        listOf(R.drawable.battle_shiba_hurt_0, R.drawable.battle_shiba_hurt_1, R.drawable.battle_shiba_hurt_2, R.drawable.battle_shiba_hurt_3),
        listOf(R.drawable.battle_shiba_down_0, R.drawable.battle_shiba_down_1, R.drawable.battle_shiba_down_2, R.drawable.battle_shiba_down_3),
    ),
)

fun hasBattleArt(mascot: Mascot): Boolean = mascot in DRAWN

/** 現在該用哪張圖，[n] 是四格裡的第幾格；沒有對戰圖的角色用平常最像的動作代替。 */
fun battleFrame(mascot: Mascot, pose: BattlePose, n: Int): Int {
    val art = DRAWN[mascot] ?: return stand(mascot, pose)
    return when (pose) {
        BattlePose.IDLE -> art[1][3]
        BattlePose.ATTACK -> art[0][n]
        BattlePose.CAST, BattlePose.HELP -> art[1][n]
        BattlePose.HURT -> art[2][n]
        BattlePose.DOWN -> art[3][n]
        BattlePose.WIN -> stand(mascot, pose)
    }
}

/** 對戰會用到的每一張圖，先讀好才不會閃。 */
fun battleFrames(mascot: Mascot): Set<Int> =
    BattlePose.entries.flatMap { pose -> (0..3).map { battleFrame(mascot, pose, it) } }.toSet()

val EggIdle = listOf(R.drawable.egg_idle_0, R.drawable.egg_idle_1, R.drawable.egg_idle_2, R.drawable.egg_idle_3)

/** 孵蛋的每一格和停多久（毫秒）：開心、發光、裂開、探頭。 */
val EggHatch = listOf(
    R.drawable.egg_care_0 to 260, R.drawable.egg_care_1 to 260, R.drawable.egg_care_2 to 420,
    R.drawable.egg_warm_0 to 260, R.drawable.egg_warm_1 to 280, R.drawable.egg_warm_2 to 460,
    R.drawable.egg_crack_0 to 420, R.drawable.egg_crack_1 to 480, R.drawable.egg_crack_2 to 620,
    R.drawable.egg_mochi_0 to 700, R.drawable.egg_mochi_1 to 700, R.drawable.egg_mochi_2 to 560,
)

/** 平常的動作裡最像的一格；糯糯的畫格名稱和前八隻不同。 */
private fun stand(mascot: Mascot, pose: BattlePose): Int {
    val mochi = mascot == Mascot.MOCHI
    val (action, frame) = when (pose) {
        BattlePose.IDLE -> MascotAction.WAVE to "wave_0"
        BattlePose.ATTACK -> if (mochi) MascotAction.WAVE to "wave_2" else MascotAction.CHEER to "laugh"
        BattlePose.CAST, BattlePose.WIN -> MascotAction.CHEER to if (mochi) "cheer_2" else "cheer"
        BattlePose.HELP -> MascotAction.REWARD to if (mochi) "reward_2" else "crown"
        BattlePose.HURT -> if (mochi) MascotAction.WALK to "walk_2" else MascotAction.REWARD to "surprise"
        BattlePose.DOWN -> MascotAction.SLEEP to "sleep_1"
    }
    return mascotFrames(mascot, action).first { it.pose == frame }.resId
}
