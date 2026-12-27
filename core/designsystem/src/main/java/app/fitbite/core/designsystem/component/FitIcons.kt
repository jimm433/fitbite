package app.fitbite.core.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import app.fitbite.core.designsystem.R
import app.fitbite.core.model.MealType

/** 全 App 共用的一套線條圖示（Phosphor Icons，MIT 授權）。畫面上的圖示一律從這裡拿，不用 emoji 代替。 */
object FitIcons {
    val House = R.drawable.ic_house
    val EnvelopeSimple = R.drawable.ic_envelope_simple
    val Notebook = R.drawable.ic_notebook
    val Plus = R.drawable.ic_plus
    val Users = R.drawable.ic_users
    val User = R.drawable.ic_user
    val EggCrack = R.drawable.ic_egg_crack
    val BowlFood = R.drawable.ic_bowl_food
    val BowlSteam = R.drawable.ic_bowl_steam
    val Cookie = R.drawable.ic_cookie
    val Moon = R.drawable.ic_moon
    val Drop = R.drawable.ic_drop
    val Hamburger = R.drawable.ic_hamburger
    val PintGlass = R.drawable.ic_pint_glass
    val Calculator = R.drawable.ic_calculator
    val Stack = R.drawable.ic_stack
    val Barcode = R.drawable.ic_barcode
    val MagnifyingGlass = R.drawable.ic_magnifying_glass
    val Scales = R.drawable.ic_scales
    val CalendarDots = R.drawable.ic_calendar_dots
    val Orange = R.drawable.ic_orange
    val Bell = R.drawable.ic_bell
    val GearSix = R.drawable.ic_gear_six
    val Medal = R.drawable.ic_medal
    val CaretRight = R.drawable.ic_caret_right
    val CaretDown = R.drawable.ic_caret_down
    val ArrowLeft = R.drawable.ic_arrow_left
    val Target = R.drawable.ic_target
    val Camera = R.drawable.ic_camera
    val Heartbeat = R.drawable.ic_heartbeat
    val PawPrint = R.drawable.ic_paw_print
    val SneakerMove = R.drawable.ic_sneaker_move
    val PencilSimple = R.drawable.ic_pencil_simple
    val ChartBar = R.drawable.ic_chart_bar
    val ChatCircle = R.drawable.ic_chat_circle
    val Trophy = R.drawable.ic_trophy
    val ForkKnife = R.drawable.ic_fork_knife
    val Tag = R.drawable.ic_tag
    val NotePencil = R.drawable.ic_note_pencil
    val FolderSimple = R.drawable.ic_folder_simple
    val PushPin = R.drawable.ic_push_pin
    val BellSlash = R.drawable.ic_bell_slash
    val SunHorizon = R.drawable.ic_sun_horizon
    val Megaphone = R.drawable.ic_megaphone
    val SignOut = R.drawable.ic_sign_out
    val Trash = R.drawable.ic_trash
    val Cake = R.drawable.ic_cake
    val Question = R.drawable.ic_question
    val PauseCircle = R.drawable.ic_pause_circle
    val IdentificationCard = R.drawable.ic_identification_card
    val Lock = R.drawable.ic_lock
    val HandHeart = R.drawable.ic_hand_heart
    val HandWaving = R.drawable.ic_hand_waving
    val BellRinging = R.drawable.ic_bell_ringing
    val PersonSimpleWalk = R.drawable.ic_person_simple_walk
    val PersonArmsSpread = R.drawable.ic_person_arms_spread
    val UsersThree = R.drawable.ic_users_three
    val ArrowsDownUp = R.drawable.ic_arrows_down_up
    val UserPlus = R.drawable.ic_user_plus
    val DotsThree = R.drawable.ic_dots_three
    val Smiley = R.drawable.ic_smiley
    val PaperPlaneRight = R.drawable.ic_paper_plane_right
    val HouseFill = R.drawable.ic_house_fill
    val NotebookFill = R.drawable.ic_notebook_fill
    val UsersFill = R.drawable.ic_users_fill
    val UserFill = R.drawable.ic_user_fill
    val DropFill = R.drawable.ic_drop_fill
    val BowlFoodFill = R.drawable.ic_bowl_food_fill
    val HeartFill = R.drawable.ic_heart_fill
    val ForkKnifeFill = R.drawable.ic_fork_knife_fill
    val HandPalmFill = R.drawable.ic_hand_palm_fill
    val FlameFill = R.drawable.ic_flame_fill
    val SneakerMoveFill = R.drawable.ic_sneaker_move_fill
    val OrangeFill = R.drawable.ic_orange_fill
    val BellFill = R.drawable.ic_bell_fill
    val LeafFill = R.drawable.ic_leaf_fill
    val LightningFill = R.drawable.ic_lightning_fill
    val LightningSlashFill = R.drawable.ic_lightning_slash_fill
    val MountainsFill = R.drawable.ic_mountains_fill
    val SwordFill = R.drawable.ic_sword_fill
    val ShieldFill = R.drawable.ic_shield_fill
    val CoffeeFill = R.drawable.ic_coffee_fill
    val PepperFill = R.drawable.ic_pepper_fill
    val CloverFill = R.drawable.ic_clover_fill
    val StarFill = R.drawable.ic_star_fill
    val CrownSimpleFill = R.drawable.ic_crown_simple_fill
    val BackpackFill = R.drawable.ic_backpack_fill

    fun of(meal: MealType): Int = when (meal) {
        MealType.BREAKFAST -> EggCrack
        MealType.LUNCH -> BowlFood
        MealType.DINNER -> BowlSteam
        MealType.SNACK -> Cookie
        MealType.LATE_NIGHT -> Moon
    }
}

/** 畫一個 [FitIcons] 圖示；純裝飾時 [description] 留 null。 */
@Composable
fun FitIcon(icon: Int, modifier: Modifier = Modifier, description: String? = null, tint: Color = LocalContentColor.current) {
    Icon(painterResource(icon), contentDescription = description, modifier = modifier, tint = tint)
}
