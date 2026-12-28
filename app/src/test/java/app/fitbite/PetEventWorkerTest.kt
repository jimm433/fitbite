package app.fitbite

import android.Manifest
import android.app.Application
import app.fitbite.core.data.NotificationRules
import app.fitbite.core.domain.PetEvent
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Mascot
import app.fitbite.feature.reminder.PetEventWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PetEventWorkerTest {

    @Test
    fun tellsEachEventOnceAndCanBeTurnedOff() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val today = DayClock.today().toEpochDay()
        fun event(id: String, start: Long) = PetEvent(id, Mascot.BEAR, "熊熊大魔王來了", "來挑戰看看。", start, start + 6, kind = PetEvent.Kind.BOSS)
        val rules = NotificationRules.getInstance(app)
        val before = rules.state.value
        rules.update { it.copy(quietOn = false, dailyCap = null) }
        try {
            assertFalse(PetEventWorker.tell(app, emptyList()))
            assertFalse(PetEventWorker.tell(app, listOf(event("tell-later", today + 1))))
            assertTrue(PetEventWorker.tell(app, listOf(event("tell-now", today))))
            assertFalse(PetEventWorker.tell(app, listOf(event("tell-now", today))))
            rules.update { it.copy(events = false) }
            assertFalse(PetEventWorker.tell(app, listOf(event("tell-off", today))))
        } finally {
            rules.update { before }
        }
    }
}
