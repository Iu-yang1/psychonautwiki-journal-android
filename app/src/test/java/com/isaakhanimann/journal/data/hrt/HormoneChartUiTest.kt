package com.isaakhanimann.journal.data.hrt

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.isaakhanimann.journal.ui.tabs.hrt.HormoneSimulationSummary
import com.isaakhanimann.journal.ui.tabs.hrt.HormoneModelEditor
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class HormoneChartUiTest {
    @get:Rule val compose = createComposeRule()
    private val catalog get() = HormoneReferenceCatalog.parse(requireNotNull(javaClass.classLoader!!.getResourceAsStream("hrt_reference_models.json")).bufferedReader().use { it.readText() })
    private fun data(excluded: List<HormoneExclusion> = emptyList()) = HormoneChartData(HormoneChartRequest(), 0.0, 24.0, 48.0,
        listOf(HormoneSample(0.0, 0.0), HormoneSample(24.0, 50.0)), listOf(HormoneSample(24.0, 50.0), HormoneSample(48.0, 100.0)),
        listOf(NormalizedLab(HrtLab("lab", null, "E2", 12*3600000L, 367.1, "pmol/L", "<"), "E2", 100.0, "pg/mL")),
        listOf("1"), listOf("plan:p:1"), excluded, setOf(catalog.models.first().id), emptySet())

    @Test fun chartDistinguishesHistoryForecastAndMeasurementAndOpensValues() {
        compose.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) { HormoneSimulationSummary(data(), "pg/mL", catalog, {}, {}) } } }
        compose.onNodeWithText("E2 用药", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("历史估算实线、预测曲线虚线、独立化验点；可点按查看时点").assertExists()
        compose.onNodeWithContentDescription("曲线详情").performScrollTo().performClick()
        compose.onNodeWithText("数值表").performClick()
        compose.onNodeWithText("数值表 · pg/mL").assertIsDisplayed()
    }

    @Test fun chartCursorReportsOriginalSampleValueInSelectedUnits() {
        val chart = data().copy(measured = emptyList())
        compose.setContent { MaterialTheme { HormoneSimulationSummary(chart, "pmol/L", catalog, {}, {}) } }
        compose.onNodeWithContentDescription("历史估算实线、预测曲线虚线、独立化验点；可点按查看时点")
            .performTouchInput { click(Offset(width * 0.9f, height * 0.1f)) }
        compose.onNodeWithText("研究参考采样值 367.100 pmol/L", substring = true).assertIsDisplayed()
    }

    @Test fun exclusionCorrectionCallbackAndOriginalRecordNavigationAreAvailable() {
        var edited: Int? = null; var recordsOpened = false
        val chart = data(listOf(HormoneExclusion("12", "Estradiol Gel", 0, "missing_application_site")))
        compose.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) { HormoneSimulationSummary(chart, "pg/mL", catalog, { recordsOpened = true }, { edited = it }) } } }
        compose.onNodeWithContentDescription("曲线详情").performScrollTo().performClick()
        compose.onNodeWithText("查看未纳入项（1）").performClick()
        compose.onNodeWithText("需要补充给药部位").assertIsDisplayed()
        compose.onNodeWithText("补全此记录").performClick()
        compose.runOnIdle { assertEquals(12, edited) }
        compose.onNodeWithContentDescription("曲线详情").performScrollTo().performClick()
        compose.onNodeWithText("历史数据适配").performClick()
        compose.runOnIdle { assertTrue(recordsOpened) }
    }

    @Test fun noAdmittedHistoryDoesNotInventASolidZeroCurve() {
        val chart = data().copy(history = emptyList(), forecast = emptyList(), includedActual = emptyList(), includedPlanned = emptyList())
        compose.setContent { MaterialTheme { HormoneSimulationSummary(chart, "pmol/L", catalog, {}, {}) } }
        compose.onNodeWithText("暂无可纳入 E2 模型的历史用药记录").assertIsDisplayed()
        compose.onNodeWithText("E2 用药", substring = true).assertDoesNotExist()
        compose.onNodeWithText("pmol/L", substring = true).assertExists()
    }

    @Test fun antiandrogenIsShownAsRecognizedRatherThanAModelCompletionFailure() {
        val chart = data().copy(recognizedHrt = listOf(HormoneContextRecord(7, "Cyproterone Acetate", "抗雄激素", 12.5, "mg", 0, "non_e2_record")))
        compose.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) { HormoneSimulationSummary(chart, "pg/mL", catalog, {}, {}) } } }
        compose.onNodeWithText("已识别 1 条").performScrollTo().performClick()
        compose.onNodeWithText("Cyproterone Acetate").assertIsDisplayed()
        compose.onNodeWithText("已识别 · 抗雄激素").assertIsDisplayed()
        compose.onNodeWithText("补全此记录").assertDoesNotExist()
    }

    @Test fun gelActiveMgHasAVisibleScenarioChartWithoutAProductOrSite() {
        val scenario = GelStudyScenario("reference", "凝胶资料情景", listOf(HormoneSample(0.0, 0.0), HormoneSample(24.0, 80.0)), emptyList(), listOf("1"), emptySet())
        val chart = data().copy(history = emptyList(), forecast = emptyList(), includedActual = emptyList(), gelScenarios = listOf(scenario))
        compose.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) { HormoneSimulationSummary(chart, "pg/mL", catalog, {}, {}) } } }
        compose.onNodeWithContentDescription("历史估算实线、预测曲线虚线、独立化验点；可点按查看时点").assertExists()
        compose.onNodeWithText("凝胶参考").assertDoesNotExist()
        compose.onNodeWithText("暂无可纳入 E2 模型的历史用药记录").assertDoesNotExist()
    }

    @Test fun chartAndDetailsExposeNoTestosteroneReferenceOrResiduals() {
        compose.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            HormoneSimulationSummary(data(), "pg/mL", catalog, {}, {})
        } } }
        compose.onNodeWithContentDescription("历史估算实线、预测曲线虚线、独立化验点；可点按查看时点").assertExists()
        compose.onAllNodes(hasText("睾酮", substring = true)).assertCountEquals(0)
        compose.onNodeWithContentDescription("曲线详情").performScrollTo().performClick()
        compose.onAllNodes(hasText("抗雄记录纳入详情", substring = true)).assertCountEquals(0)
        compose.onNodeWithText("模型来源与校准").performClick()
        compose.onAllNodes(hasText("睾酮", substring = true)).assertCountEquals(0)
        compose.onAllNodes(hasText("残留代理", substring = true)).assertCountEquals(0)
    }

    @Test fun modelEditorPreservesExactAnchorTimesWhenSavingExistingParameters() {
        var saved: HormoneModelOptions? = null
        val options = HormoneModelOptions(12.0, 12345L)
        compose.setContent { MaterialTheme { HormoneModelEditor(options, { saved = it }, {}) } }
        compose.onNodeWithText("保存").performClick()
        compose.runOnIdle { assertEquals(options, saved) }
    }

    @Test fun modelEditorReportsInvalidBaselineWithoutSaving() {
        var saved = false
        compose.setContent { MaterialTheme { HormoneModelEditor(HormoneModelOptions(), { saved = true }, {}) } }
        compose.onNodeWithText("个人 E2 基线（pg/mL）").performTextReplacement("-1")
        compose.onNodeWithText("保存").performClick()
        compose.onNodeWithText("E2 基线应为非负数").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertFalse(saved) }
    }

    @Test fun modelEditorOnlyExposesE2SettingsAndSavesEdits() {
        var saved: HormoneModelOptions? = null
        compose.setContent { MaterialTheme { HormoneModelEditor(HormoneModelOptions(), { saved = it }, {}) } }
        compose.onAllNodes(hasText("睾酮", substring = true)).assertCountEquals(0)
        compose.onNodeWithText("查看研究数据与来源").assertDoesNotExist()
        compose.onAllNodes(isToggleable()).assertCountEquals(0)
        compose.onNodeWithText("个人 E2 基线（pg/mL）").performTextReplacement("12")
        compose.onNodeWithText("保存").performClick()
        compose.runOnIdle { assertEquals(HormoneModelOptions(12.0), saved) }
    }
}
