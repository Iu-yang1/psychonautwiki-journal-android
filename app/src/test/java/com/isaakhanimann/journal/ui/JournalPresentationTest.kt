package com.isaakhanimann.journal.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import com.isaakhanimann.journal.data.hrt.HormoneChartData
import com.isaakhanimann.journal.data.hrt.GelStudyScenario
import com.isaakhanimann.journal.data.hrt.HormoneChartRequest
import com.isaakhanimann.journal.data.hrt.HormoneSample
import com.isaakhanimann.journal.data.hrt.HrtLab
import com.isaakhanimann.journal.data.hrt.NormalizedLab
import com.isaakhanimann.journal.data.room.experiences.entities.AdaptiveColor
import com.isaakhanimann.journal.data.room.experiences.entities.Experience
import com.isaakhanimann.journal.data.room.experiences.entities.SubstanceColor
import com.isaakhanimann.journal.data.room.experiences.relations.ExperienceWithIngestions
import com.isaakhanimann.journal.ui.components.JournalTopAppBar
import com.isaakhanimann.journal.ui.tabs.hrt.HormoneChart
import com.isaakhanimann.journal.ui.tabs.journal.JournalScreen
import com.isaakhanimann.journal.ui.tabs.journal.addingestion.time.FinishIngestionScreen
import com.isaakhanimann.journal.ui.tabs.journal.addingestion.time.IngestionTimePickerOption
import com.isaakhanimann.journal.ui.tabs.journal.components.ExperienceRow
import com.isaakhanimann.journal.ui.tabs.journal.JournalScreenPreviewProvider
import com.isaakhanimann.journal.ui.theme.JournalTheme
import com.isaakhanimann.journal.ui.utils.getDateWithWeekdayText
import com.isaakhanimann.journal.ui.utils.getInstant
import com.isaakhanimann.journal.ui.utils.getStringOfPattern
import androidx.compose.material3.Text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "en-rUS-w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JournalPresentationTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun journalCardShowsActualDateInsteadOfOlderSortDate() {
        val original = JournalScreenPreviewProvider().values.first().first()
        val entry = original.copy(experience = original.experience.copy(sortDate = original.sortInstant.minusSeconds(86400)))
        var opens = 0
        compose.setContent {
            JournalTheme {
                JournalScreen(
                    navigateToExperiencePopNothing = { opens++ },
                    navigateToAddIngestion = {},
                    navigateToCalendar = {},
                    isFavoriteEnabled = false,
                    onChangeIsFavorite = {},
                    isTimeRelativeToNow = false,
                    onChangeIsRelative = {},
                    searchText = "",
                    onChangeSearchText = {},
                    isSearchEnabled = false,
                    onChangeIsSearchEnabled = {},
                    experiences = listOf(entry),
                    selectedSubstances = emptyList(),
                    allSubstances = emptyList(),
                    onAddSubstance = {},
                    onRemoveSubstance = {}
                )
            }
        }
        compose.onNodeWithText(entry.sortInstant.getDateWithWeekdayText()).assertIsDisplayed()
        compose.onNodeWithText(entry.experience.sortDate.getDateWithWeekdayText()).assertDoesNotExist()
        snapshot("journal-light")
        compose.onNodeWithText(entry.experience.title).performClick()
        compose.runOnIdle { assertEquals(1, opens) }
    }

    @Test
    @Config(qualifiers = "zh-rCN-w360dp-h800dp")
    fun journalCardShowsMatchingDateTitleOnlyOnce() {
        val original = JournalScreenPreviewProvider().values.first().first()
        val title = original.sortInstant.getStringOfPattern("dd MMMM yyyy")
        val entry = original.copy(experience = original.experience.copy(title = title))
        compose.setContent {
            JournalTheme { ExperienceRow(entry, isTimeRelativeToNow = false) }
        }
        compose.onNodeWithText("2022年7月5日", substring = true).assertIsDisplayed()
        compose.onNodeWithText(title, useUnmergedTree = true).assertDoesNotExist()
        snapshot("journal-date-summary")
    }

    @Test
    @Config(qualifiers = "+night")
    fun selectedJournalDateAndRetryRemainVisibleAcrossMidnight() {
        val target = LocalDateTime.of(2026, 12, 12, 23, 55)
        val ingestion = target.plusMinutes(10)
        val entry = ExperienceWithIngestions(
            experience = Experience(1, "Evening journal", "", sortDate = target.getInstant(), location = null),
            ingestions = emptyList()
        )
        var retries = 0
        compose.setContent {
            JournalTheme {
                FinishIngestionScreen(
                    createSaveAndDismissAfter = { retries++ },
                    ingestionTimePickerOption = IngestionTimePickerOption.POINT_IN_TIME,
                    onChangeTimePickerOption = {},
                    onChangeStartDateOrTime = {},
                    localDateTimeStart = ingestion,
                    onChangeEndDateOrTime = {},
                    localDateTimeEnd = ingestion,
                    isLoadingColor = false,
                    selectedColor = SubstanceColor.Predefined(AdaptiveColor.BLUE),
                    onChangeColor = {},
                    alreadyUsedColors = emptyList(),
                    otherColors = listOf(AdaptiveColor.BLUE),
                    previousNotes = emptyList(),
                    note = "",
                    onNoteChange = {},
                    experiencesInRange = listOf(entry),
                    selectedExperience = entry,
                    onChangeOfSelectedExperience = {},
                    substanceName = "Example",
                    enteredTitle = "",
                    onChangeOfEnteredTitle = {},
                    isEnteredTitleOk = true,
                    consumerName = "",
                    onChangeOfConsumerName = {},
                    consumerNamesSorted = emptyList(),
                    saveFailed = true
                )
            }
        }
        compose.onNodeWithText(target.getDateWithWeekdayText()).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Part of Evening journal", substring = true, ignoreCase = true).assertIsDisplayed()
        snapshot("save-dark")
        compose.onNodeWithContentDescription("Done").performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    @Config(qualifiers = "zh-rCN-w360dp-h800dp")
    @OptIn(ExperimentalMaterial3Api::class)
    fun chartLegendIdentifiesHistoryForecastMeasurementAndGelReference() {
        val lab = HrtLab("sample", null, "E2", 12 * 3600000L, 100.0, "pg/mL", "=")
        val history = listOf(HormoneSample(0.0, 30.0), HormoneSample(12.0, 140.0), HormoneSample(24.0, 75.0))
        val forecast = listOf(HormoneSample(24.0, 75.0), HormoneSample(36.0, 120.0), HormoneSample(48.0, 50.0))
        val scenario = GelStudyScenario("reference", "EstroGel上臂资料情景", history, forecast, emptyList(), emptySet())
        val data = HormoneChartData(
            HormoneChartRequest(), 0.0, 24.0, 48.0,
            history, forecast,
            listOf(NormalizedLab(lab, "E2", 100.0, "pg/mL")),
            emptyList(), emptyList(), emptyList(), emptySet(), emptySet(),
            gelScenarios = listOf(scenario)
        )
        compose.setContent {
            JournalTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column {
                        JournalTopAppBar(title = { Text("HRT") })
                        Column(Modifier.padding(16.dp)) { HormoneChart(data, "pg/mL") }
                    }
                }
            }
        }
        listOf("历史估算", "预测曲线", "实测化验", scenario.label).forEach { label ->
            compose.onNodeWithText(label).assertIsDisplayed()
        }
        snapshot("hrt-zh")
    }

    @Test
    @Config(qualifiers = "zh-rTW-w360dp-h800dp")
    fun largeTextJournalCardKeepsDateAndTitleVisible() {
        val entry = JournalScreenPreviewProvider().values.first().first()
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, 2f)) {
                JournalTheme { ExperienceRow(entry, isTimeRelativeToNow = false) }
            }
        }
        compose.onNodeWithText("2022年7月5日", substring = true).assertIsDisplayed()
        compose.onNodeWithText(entry.experience.title).assertIsDisplayed()
    }

    private fun snapshot(name: String) {
        val outputDir = System.getenv("JOURNAL_UI_SCREENSHOT_DIR")?.let(::File) ?: return
        outputDir.mkdirs()
        val bitmap = compose.runOnIdle {
            val view = compose.activity.findViewById<View>(android.R.id.content)
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also {
                view.draw(Canvas(it))
            }
        }
        outputDir.resolve("$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
