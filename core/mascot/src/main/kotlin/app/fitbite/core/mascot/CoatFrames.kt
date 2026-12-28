package app.fitbite.core.mascot

import app.fitbite.core.model.Coat

// 由 tools/mascot/gen_coats.py 產生，請勿手動修改。

/** 異色的每一格：原本的圖對到改色的圖。 */
internal fun coatFrames(coat: Coat): Map<Int, Int> = when (coat) {
    Coat.SNOW -> mapOf(
        R.drawable.daily_kaka_apple to R.drawable.coat_snow_apple,
        R.drawable.daily_kaka_cheer to R.drawable.coat_snow_cheer,
        R.drawable.daily_kaka_crown to R.drawable.coat_snow_crown,
        R.drawable.daily_kaka_laugh to R.drawable.coat_snow_laugh,
        R.drawable.daily_kaka_meal_0 to R.drawable.coat_snow_meal_0,
        R.drawable.daily_kaka_meal_1 to R.drawable.coat_snow_meal_1,
        R.drawable.daily_kaka_meal_2 to R.drawable.coat_snow_meal_2,
        R.drawable.daily_kaka_meal_3 to R.drawable.coat_snow_meal_3,
        R.drawable.daily_kaka_sleep_0 to R.drawable.coat_snow_sleep_0,
        R.drawable.daily_kaka_sleep_1 to R.drawable.coat_snow_sleep_1,
        R.drawable.daily_kaka_sleep_2 to R.drawable.coat_snow_sleep_2,
        R.drawable.daily_kaka_sleep_3 to R.drawable.coat_snow_sleep_3,
        R.drawable.daily_kaka_surprise to R.drawable.coat_snow_surprise,
        R.drawable.daily_kaka_walk_0 to R.drawable.coat_snow_walk_0,
        R.drawable.daily_kaka_walk_1 to R.drawable.coat_snow_walk_1,
        R.drawable.daily_kaka_walk_2 to R.drawable.coat_snow_walk_2,
        R.drawable.daily_kaka_walk_3 to R.drawable.coat_snow_walk_3,
        R.drawable.daily_kaka_water_0 to R.drawable.coat_snow_water_0,
        R.drawable.daily_kaka_water_1 to R.drawable.coat_snow_water_1,
        R.drawable.daily_kaka_water_2 to R.drawable.coat_snow_water_2,
        R.drawable.daily_kaka_water_3 to R.drawable.coat_snow_water_3,
        R.drawable.daily_kaka_wave_0 to R.drawable.coat_snow_wave_0,
        R.drawable.daily_kaka_wave_1 to R.drawable.coat_snow_wave_1,
        R.drawable.daily_kaka_wave_2 to R.drawable.coat_snow_wave_2,
        R.drawable.daily_kaka_wave_3 to R.drawable.coat_snow_wave_3,
    )
    Coat.MILKTEA -> mapOf(
        R.drawable.daily_shiba_apple to R.drawable.coat_milktea_apple,
        R.drawable.daily_shiba_cheer to R.drawable.coat_milktea_cheer,
        R.drawable.daily_shiba_crown to R.drawable.coat_milktea_crown,
        R.drawable.daily_shiba_laugh to R.drawable.coat_milktea_laugh,
        R.drawable.daily_shiba_meal_0 to R.drawable.coat_milktea_meal_0,
        R.drawable.daily_shiba_meal_1 to R.drawable.coat_milktea_meal_1,
        R.drawable.daily_shiba_meal_2 to R.drawable.coat_milktea_meal_2,
        R.drawable.daily_shiba_meal_3 to R.drawable.coat_milktea_meal_3,
        R.drawable.daily_shiba_sleep_0 to R.drawable.coat_milktea_sleep_0,
        R.drawable.daily_shiba_sleep_1 to R.drawable.coat_milktea_sleep_1,
        R.drawable.daily_shiba_sleep_2 to R.drawable.coat_milktea_sleep_2,
        R.drawable.daily_shiba_sleep_3 to R.drawable.coat_milktea_sleep_3,
        R.drawable.daily_shiba_surprise to R.drawable.coat_milktea_surprise,
        R.drawable.daily_shiba_walk_0 to R.drawable.coat_milktea_walk_0,
        R.drawable.daily_shiba_walk_1 to R.drawable.coat_milktea_walk_1,
        R.drawable.daily_shiba_walk_2 to R.drawable.coat_milktea_walk_2,
        R.drawable.daily_shiba_walk_3 to R.drawable.coat_milktea_walk_3,
        R.drawable.daily_shiba_water_0 to R.drawable.coat_milktea_water_0,
        R.drawable.daily_shiba_water_1 to R.drawable.coat_milktea_water_1,
        R.drawable.daily_shiba_water_2 to R.drawable.coat_milktea_water_2,
        R.drawable.daily_shiba_water_3 to R.drawable.coat_milktea_water_3,
        R.drawable.daily_shiba_wave_0 to R.drawable.coat_milktea_wave_0,
        R.drawable.daily_shiba_wave_1 to R.drawable.coat_milktea_wave_1,
        R.drawable.daily_shiba_wave_2 to R.drawable.coat_milktea_wave_2,
        R.drawable.daily_shiba_wave_3 to R.drawable.coat_milktea_wave_3,
    )
    Coat.BLUEBERRY -> mapOf(
        R.drawable.daily_bear_apple to R.drawable.coat_blueberry_apple,
        R.drawable.daily_bear_cheer to R.drawable.coat_blueberry_cheer,
        R.drawable.daily_bear_crown to R.drawable.coat_blueberry_crown,
        R.drawable.daily_bear_laugh to R.drawable.coat_blueberry_laugh,
        R.drawable.daily_bear_meal_0 to R.drawable.coat_blueberry_meal_0,
        R.drawable.daily_bear_meal_1 to R.drawable.coat_blueberry_meal_1,
        R.drawable.daily_bear_meal_2 to R.drawable.coat_blueberry_meal_2,
        R.drawable.daily_bear_meal_3 to R.drawable.coat_blueberry_meal_3,
        R.drawable.daily_bear_sleep_0 to R.drawable.coat_blueberry_sleep_0,
        R.drawable.daily_bear_sleep_1 to R.drawable.coat_blueberry_sleep_1,
        R.drawable.daily_bear_sleep_2 to R.drawable.coat_blueberry_sleep_2,
        R.drawable.daily_bear_sleep_3 to R.drawable.coat_blueberry_sleep_3,
        R.drawable.daily_bear_surprise to R.drawable.coat_blueberry_surprise,
        R.drawable.daily_bear_walk_0 to R.drawable.coat_blueberry_walk_0,
        R.drawable.daily_bear_walk_1 to R.drawable.coat_blueberry_walk_1,
        R.drawable.daily_bear_walk_2 to R.drawable.coat_blueberry_walk_2,
        R.drawable.daily_bear_walk_3 to R.drawable.coat_blueberry_walk_3,
        R.drawable.daily_bear_water_0 to R.drawable.coat_blueberry_water_0,
        R.drawable.daily_bear_water_1 to R.drawable.coat_blueberry_water_1,
        R.drawable.daily_bear_water_2 to R.drawable.coat_blueberry_water_2,
        R.drawable.daily_bear_water_3 to R.drawable.coat_blueberry_water_3,
        R.drawable.daily_bear_wave_0 to R.drawable.coat_blueberry_wave_0,
        R.drawable.daily_bear_wave_1 to R.drawable.coat_blueberry_wave_1,
        R.drawable.daily_bear_wave_2 to R.drawable.coat_blueberry_wave_2,
        R.drawable.daily_bear_wave_3 to R.drawable.coat_blueberry_wave_3,
    )
    Coat.SAKURA -> mapOf(
        R.drawable.daily_fox_apple to R.drawable.coat_sakura_apple,
        R.drawable.daily_fox_cheer to R.drawable.coat_sakura_cheer,
        R.drawable.daily_fox_crown to R.drawable.coat_sakura_crown,
        R.drawable.daily_fox_laugh to R.drawable.coat_sakura_laugh,
        R.drawable.daily_fox_meal_0 to R.drawable.coat_sakura_meal_0,
        R.drawable.daily_fox_meal_1 to R.drawable.coat_sakura_meal_1,
        R.drawable.daily_fox_meal_2 to R.drawable.coat_sakura_meal_2,
        R.drawable.daily_fox_meal_3 to R.drawable.coat_sakura_meal_3,
        R.drawable.daily_fox_sleep_0 to R.drawable.coat_sakura_sleep_0,
        R.drawable.daily_fox_sleep_1 to R.drawable.coat_sakura_sleep_1,
        R.drawable.daily_fox_sleep_2 to R.drawable.coat_sakura_sleep_2,
        R.drawable.daily_fox_sleep_3 to R.drawable.coat_sakura_sleep_3,
        R.drawable.daily_fox_surprise to R.drawable.coat_sakura_surprise,
        R.drawable.daily_fox_walk_0 to R.drawable.coat_sakura_walk_0,
        R.drawable.daily_fox_walk_1 to R.drawable.coat_sakura_walk_1,
        R.drawable.daily_fox_walk_2 to R.drawable.coat_sakura_walk_2,
        R.drawable.daily_fox_walk_3 to R.drawable.coat_sakura_walk_3,
        R.drawable.daily_fox_water_0 to R.drawable.coat_sakura_water_0,
        R.drawable.daily_fox_water_1 to R.drawable.coat_sakura_water_1,
        R.drawable.daily_fox_water_2 to R.drawable.coat_sakura_water_2,
        R.drawable.daily_fox_water_3 to R.drawable.coat_sakura_water_3,
        R.drawable.daily_fox_wave_0 to R.drawable.coat_sakura_wave_0,
        R.drawable.daily_fox_wave_1 to R.drawable.coat_sakura_wave_1,
        R.drawable.daily_fox_wave_2 to R.drawable.coat_sakura_wave_2,
        R.drawable.daily_fox_wave_3 to R.drawable.coat_sakura_wave_3,
    )
}

fun pixelSheet(coat: Coat): Int = when (coat) {
    Coat.SNOW -> R.drawable.pixel_snow
    Coat.MILKTEA -> R.drawable.pixel_milktea
    Coat.BLUEBERRY -> R.drawable.pixel_blueberry
    Coat.SAKURA -> R.drawable.pixel_sakura
}
