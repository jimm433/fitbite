package app.fitbite.core.designsystem.component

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
import app.fitbite.core.model.NutrientEdits
import app.fitbite.core.model.NutrientField
import app.fitbite.core.model.Nutrients

/**
 * 自己填營養素：蛋白質、碳水、脂肪直接看得到，糖、纖維、鈉收在下面，已經有數字就先打開。
 * [edits] 是 [NutrientEdits]，沒動過的欄位顯示 [base]。[fields] 只放要給人填的欄位。
 */
@Composable
fun NutrientFields(
    edits: List<String?>,
    base: Nutrients,
    onEdits: (List<String?>) -> Unit,
    fields: List<NutrientField> = NutrientField.entries,
    title: String = "營養素（可不填，沒填的當作不知道）",
) {
    val extra = fields.filter { !it.isMacro }
    var showAll by rememberSaveable { mutableStateOf(extra.any { NutrientEdits.text(edits, it, base).isNotEmpty() }) }
    // 字體放大時一排兩格，數字才不會被切掉。
    val perRow = if (isLargeText()) 2 else 3
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(title)
        fields.filter { showAll || it.isMacro }.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { field ->
                    val text = NutrientEdits.text(edits, field, base)
                    NumberInputBox(
                        label = field.labelZh,
                        value = text,
                        onValueChange = { onEdits(NutrientEdits.edit(edits, field, it)) },
                        unit = field.unit,
                        placeholder = "—",
                        modifier = Modifier.weight(1f),
                        isError = !field.isValid(text),
                    )
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (!showAll && extra.isNotEmpty()) {
            TextButton(onClick = { showAll = true }) { Text("再填" + extra.joinToString("、") { it.labelZh }) }
        }
    }
}
