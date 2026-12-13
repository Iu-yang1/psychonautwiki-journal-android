package com.isaakhanimann.journal.ui.tabs.journal.experience.components.ingestion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.isaakhanimann.journal.R
import com.isaakhanimann.journal.data.room.experiences.entities.AdaptiveColor
import com.isaakhanimann.journal.data.room.experiences.entities.CustomUnit
import com.isaakhanimann.journal.data.room.experiences.entities.SubstanceColor
import com.isaakhanimann.journal.data.room.experiences.entities.getSubstanceColor
import com.isaakhanimann.journal.ui.tabs.journal.experience.components.DotRows
import com.isaakhanimann.journal.ui.tabs.journal.experience.models.IngestionElement
import com.isaakhanimann.journal.ui.utils.localizedDisplayText

@Composable
fun IngestionRow(
    ingestionElement: IngestionElement,
    areDosageDotsHidden: Boolean,
    modifier: Modifier = Modifier,
    customUnit: CustomUnit? = null,
    time: @Composable () -> Unit,
) {
    val ingestionWithCompanionAndCustomUnit = ingestionElement.ingestionWithCompanionAndCustomUnit
    val ingestion = ingestionWithCompanionAndCustomUnit.ingestion
    val actualCustomUnit = customUnit ?: ingestionWithCompanionAndCustomUnit.customUnit

    val stackTime = LocalDensity.current.fontScale >= 1.5f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VerticalLine(color = ingestionWithCompanionAndCustomUnit.substanceCompanion?.getSubstanceColor() ?: SubstanceColor.Predefined(AdaptiveColor.RED))
        if (!stackTime) Column(modifier = Modifier.widthIn(min = 56.dp, max = 96.dp)) { time() }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (stackTime) time()
            val title = if (actualCustomUnit != null) {
                "${ingestion.substanceName}, ${actualCustomUnit.name}"
            } else {
                ingestion.substanceName
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )

            val doseText = buildAnnotatedString {
                append(ingestionWithCompanionAndCustomUnit.doseDescription)
                withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    val routeText = " ${ingestion.administrationRoute.localizedDisplayText()}"
                    if (actualCustomUnit == null) {
                        append(routeText)
                    } else {
                        val calculatedDose = ingestion.dose?.let { dose ->
                            actualCustomUnit.dose?.let { unitDose ->
                                if (unitDose > 0) {
                                    val calculatedAmount = dose * unitDose
                                    val amountStr = if (calculatedAmount == calculatedAmount.toLong().toDouble()) {
                                        calculatedAmount.toLong().toString()
                                    } else {
                                        calculatedAmount.toString()
                                    }
                                    "$amountStr ${actualCustomUnit.originalUnit}"
                                } else null
                            }
                        }
                        val calculatedText = if (calculatedDose != null) {
                            " = $calculatedDose"
                        } else {
                            " = ${stringResource(R.string.unknown_dose)}"
                        }
                        append(calculatedText + routeText)
                    }
                }
            }
            Text(text = doseText, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"))

            val note = ingestion.notes
            if (!note.isNullOrBlank()) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val numDots = ingestionElement.numDots
        if (numDots != null && !areDosageDotsHidden) {
            DotRows(numDots = numDots)
        }

    }
}


@Preview(showBackground = true)
@Composable
fun IngestionRowPreview(@PreviewParameter(IngestionRowPreviewProvider::class) ingestionElement: IngestionElement) {

    Column {
        IngestionRow(
            ingestionElement = ingestionElement,
            areDosageDotsHidden = false,
        ) {
            Text(
                text = "07:17",
                style = MaterialTheme.typography.labelMedium
            )
        }
        IngestionRow(
            ingestionElement = ingestionElement,
            areDosageDotsHidden = false,
        ) {
            Text(
                text = "Fri 07:17",
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
