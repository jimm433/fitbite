package app.fitbite.feature.profile

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import app.fitbite.core.designsystem.component.ThinBar
import app.fitbite.core.designsystem.component.LocalWindowShape
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.cardShadow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fitbite.core.data.BadgeProgress
import app.fitbite.core.domain.Achievements

/** 讀取資料並算出成就，並記住已經看過的徽章（之後不再通知）。 */
internal suspend fun loadBadges(context: android.content.Context): List<Achievements.Badge> =
    BadgeProgress.load(context).also { BadgeProgress.markSeen(context, it) }

/** 「我的 → 成就徽章」。 */
@Composable
fun BadgesRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var badges by remember { mutableStateOf<List<Achievements.Badge>?>(null) }
    LaunchedEffect(Unit) { badges = loadBadges(context.applicationContext) }
    val list = remember(badges) { Achievements.visible(badges.orEmpty()) }
    val social = remember(badges) {
        val ctx = context.applicationContext
        app.fitbite.core.domain.SocialSummary.line(
            app.fitbite.core.data.SocialStats.interactionsSent(ctx),
            app.fitbite.core.data.SocialStats.receivedTotal(ctx),
            app.fitbite.core.domain.FriendInteraction.entries.associateWith { app.fitbite.core.data.SocialStats.sentOfType(ctx, it.name) },
            app.fitbite.core.domain.FriendInteraction.entries.associateWith { app.fitbite.core.data.SocialStats.receivedOfType(ctx, it.name) },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        BackHeader("成就徽章", onBack)
        val columns = if (LocalWindowShape.current.wide) 4 else 2
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero") { BadgesHero(unlocked = list.count { it.unlocked }, total = list.size, social = social) }
            // 同一排的卡片一樣高，圖示、名稱、進度才會對齊。
            items(list.chunked(columns), key = { it.first().id }) { row ->
                Row(modifier = Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { BadgeCard(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun BadgesHero(unlocked: Int, total: Int, social: String? = null) {
    val brand = LocalBrandPalette.current
    val shape = MaterialTheme.shapes.extraLarge
    Column(
        modifier = Modifier
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .cardShadow(shape)
            .heroBackground(shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$unlocked", style = MaterialTheme.typography.displaySmall, color = brand.primary)
            Text(
                " / $total 個已解鎖",
                style = MaterialTheme.typography.titleMedium,
                color = brand.onHero.copy(alpha = 0.78f),
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        ThinBar(if (total == 0) 0f else unlocked.toFloat() / total, track = brand.heroRingTrack)
        Text(
            "只看有沒有持續記錄、有沒有關心朋友，不看吃多吃少。",
            style = MaterialTheme.typography.bodySmall,
            color = brand.onHero.copy(alpha = 0.78f),
        )
        if (social != null) {
            Text(social, style = MaterialTheme.typography.bodySmall, color = brand.onHero)
        }
    }
}

@Composable
private fun BadgeCard(badge: Achievements.Badge, modifier: Modifier = Modifier) {
    val brand = LocalBrandPalette.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.cardShadow(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        if (badge.unlocked) brand.primaryContainer else brand.containerHigh,
                        CircleShape,
                    ),
            ) {
                FitIcon(
                    if (badge.unlocked) FitIcons.Medal else FitIcons.Lock,
                    Modifier.size(28.dp),
                    tint = if (badge.unlocked) brand.onPrimaryContainer else brand.inkSoft.copy(alpha = 0.7f),
                )
            }
            Text(badge.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            Text(
                badge.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.weight(1f))
            if (!badge.unlocked) {
                ThinBar(badge.fraction)
                Text(
                    "${badge.current.coerceAtMost(badge.goal)} / ${badge.goal}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text("已解鎖", style = MaterialTheme.typography.labelMedium, color = brand.primary)
            }
        }
    }
}
