package com.isaakhanimann.journal.ui.tabs.journal.addingestion.time

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.isaakhanimann.journal.data.room.experiences.ExperienceRepository
import com.isaakhanimann.journal.data.room.experiences.entities.AdaptiveColor
import com.isaakhanimann.journal.data.room.experiences.entities.Experience
import com.isaakhanimann.journal.data.room.experiences.entities.Ingestion
import com.isaakhanimann.journal.data.room.experiences.entities.SubstanceColor
import com.isaakhanimann.journal.data.room.experiences.entities.SubstanceCompanion
import com.isaakhanimann.journal.data.room.experiences.entities.getSubstanceColor
import com.isaakhanimann.journal.data.room.experiences.relations.ExperienceWithIngestions
import com.isaakhanimann.journal.data.substances.AdministrationRoute
import com.isaakhanimann.journal.ui.main.navigation.graphs.FinishIngestionRoute
import com.isaakhanimann.journal.ui.tabs.settings.combinations.UserPreferences
import com.isaakhanimann.journal.ui.utils.getInstant
import com.isaakhanimann.journal.ui.utils.getLocalDateTime
import com.isaakhanimann.journal.ui.utils.getStringOfPattern
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject

const val hourLimitToSeparateIngestions: Long = 12

enum class IngestionTimePickerOption {
    POINT_IN_TIME, TIME_RANGE
}

@HiltViewModel
class FinishIngestionScreenViewModel @Inject constructor(
    private val experienceRepo: ExperienceRepository,
    userPreferences: UserPreferences,
    state: SavedStateHandle
) : ViewModel() {
    var substanceName by mutableStateOf("")
    val localDateTimeStartFlow = MutableStateFlow(LocalDateTime.now())
    val localDateTimeEndFlow = MutableStateFlow(LocalDateTime.now().plusMinutes(30))
    val ingestionTimePickerOptionFlow = MutableStateFlow(IngestionTimePickerOption.POINT_IN_TIME)
    val experiencesInRangeFlow = MutableStateFlow<List<ExperienceWithIngestions>>(emptyList())
    val selectedExperienceFlow = MutableStateFlow<ExperienceWithIngestions?>(null)
    var isResolvingExperience by mutableStateOf(true)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var saveFailed by mutableStateOf(false)
        private set
    private var experienceLookup: Job? = null
    private var manualExperienceChoice = false
    var enteredTitle by mutableStateOf(LocalDateTime.now().getStringOfPattern("dd MMMM yyyy"))
    val isEnteredTitleOk get() = enteredTitle.isNotEmpty()
    var consumerName by mutableStateOf("")

    fun onChangeTimePickerOption(ingestionTimePickerOption: IngestionTimePickerOption) =
        viewModelScope.launch {
            ingestionTimePickerOptionFlow.emit(ingestionTimePickerOption)
        }

    val sortedConsumerNamesFlow =
        experienceRepo.getSortedIngestions(limit = 200).map { ingestions ->
            return@map ingestions.mapNotNull { it.consumerName }.distinct()
        }.stateIn(
            initialValue = emptyList(),
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000)
        )

    var isLoadingColor by mutableStateOf(true)
    var selectedColor by mutableStateOf<SubstanceColor>(SubstanceColor.Predefined(AdaptiveColor.BLUE))
    var note by mutableStateOf("")
    private var hasTitleBeenChanged = false

    fun changeTitle(newTitle: String) {
        enteredTitle = newTitle
        hasTitleBeenChanged = true
    }

    fun changeConsumerName(newName: String) {
        consumerName = newName
    }

    val previousNotesFlow: StateFlow<List<String>> =
        experienceRepo.getSortedIngestionsFlow(substanceName, limit = 10).map { list ->
            list.mapNotNull { it.notes }.filter { it.isNotBlank() }.distinct()
        }.stateIn(
            initialValue = emptyList(),
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000)
        )

    private val route: FinishIngestionRoute = state.toRoute()

    private val companionFlow = experienceRepo.getAllSubstanceCompanionsFlow()

    val alreadyUsedColorsFlow: StateFlow<List<AdaptiveColor>> =
        companionFlow.map { companions ->
            companions.mapNotNull { it.color }.distinct()
        }.stateIn(
            initialValue = emptyList(),
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000)
        )

    val otherColorsFlow: StateFlow<List<AdaptiveColor>> =
        alreadyUsedColorsFlow.map { alreadyUsedColors ->
            AdaptiveColor.entries.filter {
                !alreadyUsedColors.contains(it)
            }
        }.stateIn(
            initialValue = emptyList(),
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000)
        )

    init {
        note = route.ingestionNotes ?: ""

        viewModelScope.launch {
            val nameToUse = if (route.customRecipeId != null) {
                experienceRepo.getCustomRecipe(route.customRecipeId)?.name ?: "Recipe"
            } else {
                route.substanceName ?: "Substance"
            }
            substanceName = nameToUse

            val lastIngestionTimeOfExperience =
                userPreferences.lastIngestionTimeOfExperienceFlow.first()
            val clonedIngestionTime = userPreferences.clonedIngestionTimeFlow.first()
            if (clonedIngestionTime != null) {
                localDateTimeStartFlow.emit(clonedIngestionTime.getLocalDateTime())
                localDateTimeEndFlow.emit(clonedIngestionTime.plus(30, ChronoUnit.MINUTES).getLocalDateTime())
                updateTitleBasedOnTime(clonedIngestionTime)
            } else if (lastIngestionTimeOfExperience != null) {
                val wasLastIngestionOfExperienceMoreThan20HoursAgo =
                    lastIngestionTimeOfExperience < Instant.now().minus(20, ChronoUnit.HOURS)
                if (wasLastIngestionOfExperienceMoreThan20HoursAgo) {
                    localDateTimeStartFlow.emit(lastIngestionTimeOfExperience.getLocalDateTime())
                    localDateTimeEndFlow.emit(lastIngestionTimeOfExperience.plus(30, ChronoUnit.MINUTES).getLocalDateTime())
                    updateTitleBasedOnTime(lastIngestionTimeOfExperience)
                }
            }
            refreshExperiences()
            val allCompanions = experienceRepo.getAllSubstanceCompanionsFlow().first()
            val thisCompanion = allCompanions.firstOrNull { it.substanceName == nameToUse }
            selectedColor = thisCompanion?.getSubstanceColor() ?: run {
                val alreadyUsedColors = allCompanions.mapNotNull { it.color }
                val otherColors = AdaptiveColor.entries.filter { !alreadyUsedColors.contains(it) }
                val randomColor = otherColors.filter { it.isPreferred }.randomOrNull()
                    ?: otherColors.randomOrNull() ?: AdaptiveColor.entries.random()
                SubstanceColor.Predefined(randomColor)
            }
            isLoadingColor = false
        }
    }

    fun onChangeOfSelectedExperience(experienceWithIngestions: ExperienceWithIngestions?) {
        if (isResolvingExperience || isSaving) return
        manualExperienceChoice = true
        selectedExperienceFlow.value = experienceWithIngestions
    }

    fun onChangeStartDateOrTime(newLocalDateTime: LocalDateTime) {
        if (isSaving) return
        updateStart(newLocalDateTime)
        val startTime = newLocalDateTime.getInstant()
        val endTime = localDateTimeEndFlow.value.getInstant()
        if (startTime > endTime || Duration.between(startTime, endTime).toHours() > 24) {
            val newEndTime = startTime.plus(30, ChronoUnit.MINUTES)
            localDateTimeEndFlow.value = newEndTime.getLocalDateTime()
        }
    }

    fun onChangeEndDateOrTime(newLocalDateTime: LocalDateTime) {
        if (isSaving) return
        localDateTimeEndFlow.value = newLocalDateTime
        val endTime = newLocalDateTime.getInstant()
        val startTime = localDateTimeStartFlow.value.getInstant()
        if (startTime > endTime) {
            val newStartTime = endTime.minus(30, ChronoUnit.MINUTES)
            updateStart(newStartTime.getLocalDateTime())
        }
    }

    private fun updateStart(newDateTime: LocalDateTime) {
        val dayChanged = localDateTimeStartFlow.value.toLocalDate() != newDateTime.toLocalDate()
        localDateTimeStartFlow.value = newDateTime
        if (!hasTitleBeenChanged) updateTitleBasedOnTime(newDateTime.getInstant())
        if (dayChanged) refreshExperiences()
    }

    private fun updateTitleBasedOnTime(time: Instant) {
        enteredTitle = time.getStringOfPattern("dd MMMM yyyy")
    }

    private fun refreshExperiences() {
        experienceLookup?.cancel()
        isResolvingExperience = true
        manualExperienceChoice = false
        val date = localDateTimeStartFlow.value.toLocalDate()
        experienceLookup = viewModelScope.launch {
            val (candidates, suggested) =
                experienceRepo.getExperiencesForIngestion(date, ZoneId.systemDefault())
            experiencesInRangeFlow.value = candidates
            selectedExperienceFlow.value = suggested
            isResolvingExperience = false
        }
    }

    fun createSaveAndDismissAfter(dismiss: (Int) -> Unit) {
        if (isResolvingExperience || isSaving) return
        isSaving = true
        saveFailed = false
        val selectedId = selectedExperienceFlow.value?.experience?.id
        val reuseSameDay = !manualExperienceChoice && !hasTitleBeenChanged
        val zone = ZoneId.systemDefault()
        val time = localDateTimeStartFlow.value.atZone(zone).toInstant()
        viewModelScope.launch {
            val experienceId = try {
                createAndSaveIngestion(selectedId, reuseSameDay, time, zone)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                saveFailed = true
                if (selectedId != null) refreshExperiences()
                return@launch
            } finally {
                isSaving = false
            }
            dismiss(experienceId)
        }
    }

    private suspend fun createAndSaveIngestion(
        selectedExperienceId: Int?,
        reuseSameDay: Boolean,
        time: Instant,
        zone: ZoneId
    ): Int {
        val fallbackExperience = Experience(
            id = 0,
            title = enteredTitle,
            text = "",
            sortDate = time,
            location = null
        )
        val companions = experienceRepo.getAllSubstanceCompanions().associateBy { it.substanceName }

        return if (route.customRecipeId != null && route.recipeDose != null) {
            val recipe = checkNotNull(experienceRepo.getCustomRecipeWithSubcomponents(route.customRecipeId))
            val recipeGroupId = UUID.randomUUID().toString()
            val ingestions = recipe.subcomponents.map { subcomponent ->
                val ingestion = createIngestionFromSubcomponent(
                    recipe.recipe.administrationRoute, subcomponent, time, recipeGroupId
                )
                ingestion to (companions[ingestion.substanceName]
                    ?: SubstanceCompanion(ingestion.substanceName, null, null))
            }
            val recipeCompanion = when(val color = selectedColor) {
                is SubstanceColor.Predefined -> SubstanceCompanion(substanceName = substanceName, color = color.color, customColor = null)
                is SubstanceColor.Custom -> SubstanceCompanion(substanceName = substanceName, color = null, customColor = color.value)
            }
            experienceRepo.saveJournalIngestions(
                ingestions, selectedExperienceId, fallbackExperience, reuseSameDay, zone, recipeCompanion
            )

        } else {
            checkNotNull(route.substanceName)
            val ingestion = createNewIngestion(time, zone)
            val companion = companions[ingestion.substanceName]
                ?: SubstanceCompanion(ingestion.substanceName, null, null)
            experienceRepo.saveJournalIngestions(
                listOf(ingestion to companion), selectedExperienceId, fallbackExperience, reuseSameDay, zone
            )
        }
    }

    private suspend fun createIngestionFromSubcomponent(
        route: AdministrationRoute,
        subcomponent: com.isaakhanimann.journal.data.room.experiences.entities.RecipeSubcomponent,
        time: Instant,
        recipeGroupId: String
    ): Ingestion {
        val recipeDose = this.route.recipeDose ?: 1.0

        val customUnit = subcomponent.customUnitId?.let { experienceRepo.getCustomUnit(it) }

        val finalDose: Double?
        val finalDeviation: Double?
        val units: String
        val substanceName: String

        if (customUnit != null) {
            finalDose = subcomponent.customUnitDose?.let { it * recipeDose }
            finalDeviation = this.route.estimatedDoseStandardDeviation?.let {
                subcomponent.customUnitDose?.let { subDose -> it * subDose }
            }
            units = subcomponent.originalUnit
            substanceName = customUnit.substanceName
        } else {
            finalDose = subcomponent.dose?.let { it * recipeDose }
            finalDeviation = this.route.estimatedDoseStandardDeviation?.let {
                subcomponent.dose?.let { subDose -> it * subDose }
            }
            units = subcomponent.originalUnit
            substanceName = subcomponent.substanceName ?: "Unknown"
        }

        return Ingestion(
            substanceName = substanceName,
            time = time,
            endTime = null,
            administrationRoute = route,
            dose = finalDose,
            isDoseAnEstimate = this.route.isEstimate,
            estimatedDoseStandardDeviation = finalDeviation,
            units = units,
            experienceId = 0,
            notes = note,
            stomachFullness = null,
            consumerName = consumerName.ifBlank { null },
            customUnitId = subcomponent.customUnitId,
            customRecipeId = this.route.customRecipeId,
            recipeGroupId = recipeGroupId
        )
    }

    private fun createNewIngestion(time: Instant, zone: ZoneId): Ingestion {
        val endTime = when (ingestionTimePickerOptionFlow.value) {
            IngestionTimePickerOption.POINT_IN_TIME -> null
            IngestionTimePickerOption.TIME_RANGE -> localDateTimeEndFlow.value.atZone(zone).toInstant()
        }
        return Ingestion(
            substanceName = route.substanceName ?: "Unknown",
            time = time,
            endTime = endTime,
            administrationRoute = route.administrationRoute ?: AdministrationRoute.ORAL,
            dose = route.dose,
            isDoseAnEstimate = route.isEstimate,
            estimatedDoseStandardDeviation = route.estimatedDoseStandardDeviation,
            units = route.units,
            experienceId = 0,
            notes = note,
            stomachFullness = null,
            consumerName = consumerName.ifBlank { null },
            customUnitId = route.customUnitId,
            customRecipeId = route.customRecipeId,
            recipeGroupId = null
        )
    }
}
