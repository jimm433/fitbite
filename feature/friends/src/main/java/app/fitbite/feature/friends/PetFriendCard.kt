package app.fitbite.feature.friends

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.data.PetBondStore
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.PetCare
import app.fitbite.core.domain.PetFriend
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.MascotAction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

/** 預設好友（自己的夥伴）；資料都在手機裡，不用登入。使用者把夥伴藏起來時是 null。 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun petFriendFlow(context: Context): Flow<PetFriend?> {
    val diary = DiaryRepository.getInstance(context)
    val water = WaterRepository.getInstance(context)
    val profile = ProfileRepository.getInstance(context)
    val bond = PetBondStore.getInstance(context)
    // 每分鐘看一次時間，換日或換時段時自動更新。
    val clock = flow {
        while (true) {
            emit(DayClock.today().toEpochDay() to DayClock.routineHour())
            delay(60_000)
        }
    }.distinctUntilChanged()
    return MascotRepository.getInstance(context).preference.flatMapLatest { pref ->
        if (!pref.visible) return@flatMapLatest flowOf(null)
        clock.flatMapLatest { (day, hour) ->
            combine(
                diary.loggedDays(0),
                diary.entriesFor(day),
                water.mlFor(day),
                profile.profile,
                bond.state,
            ) { days, entries, waterMl, settings, petting ->
                PetFriend.of(
                    mascot = pref.mascot,
                    loggedDays = days.size,
                    petDays = petting.days,
                    pettedToday = petting.lastDay == day,
                    mealsLogged = entries.map { it.mealType }.toSet(),
                    waterMl = waterMl,
                    waterGoalMl = Hydration.goalMl(settings?.weightKg ?: 60.0),
                    hour = hour,
                )
            }
        }
    }
}

@Composable
internal fun PetFriendCard(pet: PetFriend) {
    val context = LocalContext.current
    val outfit by remember { OutfitStore.getInstance(context) }.outfit.collectAsStateWithLifecycle()
    // 剛摸過時先歡呼、說摸摸的那句話；換夥伴就回到平常的樣子。
    var justPetted by remember(pet.mascot) { mutableStateOf(false) }
    FriendsPanel {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MascotAnimation(
                    pet.mascot,
                    if (justPetted) MascotAction.CHEER else pet.action,
                    modifier = Modifier.size(56.dp),
                    outfit = outfit,
                )
                Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(pet.mascot.nameZh, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "你的夥伴 · Lv.${pet.level} · ${pet.bondStage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PillButton(
                    text = if (pet.pettedToday) "再摸一下" else "摸摸",
                    filled = !pet.pettedToday,
                    onClick = {
                        justPetted = true
                        PetBondStore.getInstance(context).pet(DayClock.today().toEpochDay())
                    },
                )
            }
            Text(
                if (justPetted) PetCare.petLine(DayClock.today().toEpochDay()) else pet.line,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
