package app.fitbite.feature.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.NumberInputBox
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.isLargeText
import app.fitbite.core.domain.NutrientField
import app.fitbite.core.domain.NutrientInput

/**
 * 自己填營養素：蛋白質、碳水、脂肪直接看得到，糖、纖維、鈉收在下面，已經有數字就先打開。
 * [texts] 的順序和 [NutrientField] 相同，空白代表不知道。
 */
@Composable
internal fun NutrientFields(texts: List<String>, onChange: (List<String>) -> Unit) {
    var showAll by rememberSaveable { mutableStateOf(NutrientField.entries.any { !it.isMacro && texts[it.ordinal].isNotEmpty() }) }
    // 字體放大時一排兩格，數字才不會被切掉。
    val perRow = if (isLargeText()) 2 else 3
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel("營養素（可不填，沒填的當作不知道）")
        NutrientField.entries.filter { showAll || it.isMacro }.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { field ->
                    val text = texts[field.ordinal]
                    NumberInputBox(
                        label = field.labelZh,
                        value = text,
                        onValueChange = { new -> onChange(texts.mapIndexed { i, old -> if (i == field.ordinal) new else old }) },
                        unit = field.unit,
                        placeholder = "—",
                        modifier = Modifier.weight(1f),
                        isError = !NutrientInput.isValid(field, text),
                    )
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (!showAll) TextButton(onClick = { showAll = true }) { Text("再填糖、膳食纖維、鈉") }
    }
}
