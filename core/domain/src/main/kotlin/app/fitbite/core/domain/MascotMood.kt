package app.fitbite.core.domain

import app.fitbite.core.model.MascotAction

/** 依時間與今日攝取狀況決定角色在首頁的動作與一句話。 */
object MascotMood {

    data class Mood(val action: MascotAction, val message: String)

    fun pick(hour: Int, consumedKcal: Int, targetKcal: Int): Mood {
        val ratio = if (targetKcal <= 0) 0.0 else consumedKcal.toDouble() / targetKcal
        return when {
            hour >= 23 || hour < 5 -> Mood(MascotAction.SLEEP, "很晚了，早點休息，明天再一起加油。")
            // 跟報表一致：105% 以內都算達標。
            ratio > 1.05 -> Mood(MascotAction.WALK, "今天吃得比較多，飯後一起散步走走吧。")
            ratio >= 0.8 -> Mood(MascotAction.CHEER, "今天的目標快完成了，做得很好！")
            // 晚上了還吃得很少：溫和提醒吃夠，不鼓勵餓肚子。
            hour in 20..22 && consumedKcal == 0 -> Mood(MascotAction.MEAL, "今天還沒有紀錄，吃過的話補記一下就好。")
            hour in 20..22 && ratio < 0.5 -> Mood(MascotAction.MEAL, "今天吃得有點少，肚子餓就吃點東西，吃夠身體才有力氣。")
            hour in 6..9 -> Mood(MascotAction.WAVE, "早安！記得吃早餐，給身體一點能量。")
            hour in 11..13 || hour in 17..19 -> Mood(MascotAction.MEAL, "吃飯時間到了，記得把這餐記下來。")
            hour in 14..16 -> Mood(MascotAction.WATER, "下午了，起來喝杯水吧。")
            else -> Mood(MascotAction.FRUIT, "嘴饞的話，來點水果是不錯的選擇。")
        }
    }
}
