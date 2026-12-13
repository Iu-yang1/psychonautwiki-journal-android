package com.isaakhanimann.journal.ui.tabs.journal.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.isaakhanimann.journal.R
import com.isaakhanimann.journal.data.room.experiences.entities.getSubstanceColor
import com.isaakhanimann.journal.data.room.experiences.relations.ExperienceWithIngestionsCompanionsAndRatings
import com.isaakhanimann.journal.data.room.experiences.relations.IngestionWithCompanionAndCustomUnit
import com.isaakhanimann.journal.ui.utils.getDateWithWeekdayText
import com.isaakhanimann.journal.ui.utils.getLocalDateTime
import com.isaakhanimann.journal.ui.components.journalPress
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ExperienceRow(
    experienceWithIngestionsCompanionsAndRatings: ExperienceWithIngestionsCompanionsAndRatings,
    navigateToExperienceScreen: () -> Unit = {},
    isTimeRelativeToNow: Boolean = true,
    highlight: (() -> Float)? = null
) {
    val experience = experienceWithIngestionsCompanionsAndRatings.experience
    val ingestions = remember(experienceWithIngestionsCompanionsAndRatings.ingestionsWithCompanions) {
        experienceWithIngestionsCompanionsAndRatings.ingestionsWithCompanions.sortedBy { it.ingestion.time }
    }
    val date = experienceWithIngestionsCompanionsAndRatings.sortInstant
    val locale = LocalConfiguration.current.locales[0]
    val localDate = date.getLocalDateTime().toLocalDate()
    val dateLabel = remember(localDate, locale) {
        if (locale.language == "zh") localDate.format(DateTimeFormatter.ofPattern("yyyy年M月d日 EEE", locale))
        else date.getDateWithWeekdayText()
    }
    val titleRepeatsDate = remember(experience.title, localDate, locale) {
        experience.title.startsWith(localDate.dayOfMonth.toString().padStart(2, '0') + " ") &&
            setOf(locale, Locale.getDefault(), Locale.ENGLISH, Locale.SIMPLIFIED_CHINESE, Locale.TRADITIONAL_CHINESE).any {
                experience.title == localDate.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", it))
            }
    }
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    OutlinedCard(
        onClick = navigateToExperienceScreen,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .journalPress(interaction),
        colors = CardDefaults.outlinedCardColors(containerColor = colors.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (highlight == null) Modifier else Modifier.drawWithContent {
                    drawRect(colors.primary.copy(alpha = highlight() * 0.16f))
                    drawContent()
                })
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                if (experience.isFavorite) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = stringResource(R.string.is_favorite),
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                experienceWithIngestionsCompanionsAndRatings.rating?.sign?.let { rating ->
                    Surface(shape = MaterialTheme.shapes.small, color = colors.primaryContainer) {
                        Text(
                            text = rating,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (isTimeRelativeToNow) {
                RelativeDateTextNew(date, MaterialTheme.typography.labelMedium, colors.onSurfaceVariant)
            }
            if (!titleRepeatsDate) {
                Text(experience.title, style = MaterialTheme.typography.titleSmall)
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            val names = remember(ingestions) {
                ingestions.map { it.ingestion.substanceName }.distinct().joinToString(" · ")
            }
            val consumers = remember(ingestions) {
                ingestions.mapNotNull { it.ingestion.consumerName }.distinct().joinToString(", ")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ColorRectangle(ingestions = ingestions)
                Text(
                    text = names.ifEmpty { stringResource(R.string.journal_no_ingestions) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            if (consumers.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.consumed_by, consumers),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}


@Composable
fun ColorRectangle(ingestions: List<IngestionWithCompanionAndCustomUnit>) {
    val width = 7.dp
    val cornerRadius = 3.dp

    val modifier = Modifier
        .width(width)
        .height(24.dp)
        .clip(RoundedCornerShape(cornerRadius))

    when {
        ingestions.size >= 2 -> {
            val colors = ingestions.map {
                it.substanceCompanion?.getSubstanceColor()?.toColor() ?: Color.Gray
            }.distinct().let { if (it.size == 1) it + it else it }
            val brush = remember(colors) { Brush.verticalGradient(colors = colors) }
            Box(modifier = modifier.background(brush))
        }

        ingestions.size == 1 -> {
            val color =
                ingestions.first().substanceCompanion?.getSubstanceColor()?.toColor() ?: Color.Gray
            Box(modifier = modifier.background(color))
        }

        else -> {
            val color = MaterialTheme.colorScheme.surfaceVariant
            Box(modifier = modifier.background(color))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ExperienceRowPreview(
    @PreviewParameter(ExperienceWithIngestionsCompanionsAndRatingsPreviewProvider::class) experienceWithIngestionsCompanionsAndRatings: ExperienceWithIngestionsCompanionsAndRatings
) {
    Column {
        ExperienceRow(
            experienceWithIngestionsCompanionsAndRatings = experienceWithIngestionsCompanionsAndRatings,
            navigateToExperienceScreen = {},
            isTimeRelativeToNow = true
        )
        HorizontalDivider()
        ExperienceRow(
            experienceWithIngestionsCompanionsAndRatings = experienceWithIngestionsCompanionsAndRatings.copy(
                experience = experienceWithIngestionsCompanionsAndRatings.experience.copy(isFavorite = false)
            ),
            navigateToExperienceScreen = {},
            isTimeRelativeToNow = false
        )
    }
}
