package com.isaakhanimann.journal.ui.tabs.journal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.isaakhanimann.journal.R
import com.isaakhanimann.journal.data.room.experiences.relations.ExperienceWithIngestionsCompanionsAndRatings
import com.isaakhanimann.journal.ui.tabs.journal.search.MultiSubstanceSearchBar
import com.isaakhanimann.journal.ui.tabs.journal.search.MultiSubstanceSearchHelper
import com.isaakhanimann.journal.ui.tabs.journal.components.ExperienceRow
import com.isaakhanimann.journal.ui.tabs.stats.EmptyScreenDisclaimer
import com.isaakhanimann.journal.ui.theme.JournalTheme
import com.isaakhanimann.journal.ui.components.JournalTopAppBar
import com.isaakhanimann.journal.ui.components.journalPress
import com.isaakhanimann.journal.ui.theme.JournalHighlightMillis
import com.isaakhanimann.journal.ui.theme.LocalJournalReducedMotion
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun JournalScreen(
    navigateToExperiencePopNothing: (experienceId: Int) -> Unit,
    navigateToAddIngestion: () -> Unit,
    navigateToCalendar: () -> Unit,
    savedExperienceId: Int? = null,
    onSaveFeedbackShown: (Int) -> Unit = {},
    viewModel: JournalViewModel = hiltViewModel()
) {
    val experiences = viewModel.experiences.collectAsState().value
    val selectedSubstances = viewModel.selectedSubstancesFlow.collectAsState().value
    val allSubstances = remember(experiences) {
        MultiSubstanceSearchHelper.getAllUniqueSubstances(experiences)
    }
    LaunchedEffect(Unit) {
        viewModel.maybeMigrate()
    }
    JournalScreen(
        navigateToExperiencePopNothing = navigateToExperiencePopNothing,
        navigateToAddIngestion = {
            viewModel.resetAddIngestionTimes(navigateToAddIngestion)
        },
        navigateToCalendar = navigateToCalendar,
        isFavoriteEnabled = viewModel.isFavoriteEnabledFlow.collectAsState().value,
        onChangeIsFavorite = viewModel::onChangeFavorite,
        isTimeRelativeToNow = viewModel.isTimeRelativeToNow.value,
        onChangeIsRelative = viewModel::onChangeRelative,
        searchText = viewModel.searchTextFlow.collectAsState().value,
        onChangeSearchText = viewModel::search,
        isSearchEnabled = viewModel.isSearchEnabled.value,
        onChangeIsSearchEnabled = viewModel::onChangeOfIsSearchEnabled,
        experiences = experiences,
        selectedSubstances = selectedSubstances,
        allSubstances = allSubstances,
        onAddSubstance = viewModel::addSubstanceToSearch,
        onRemoveSubstance = viewModel::removeSubstanceFromSearch,
        savedExperienceId = savedExperienceId,
        onSaveFeedbackShown = onSaveFeedbackShown
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    navigateToExperiencePopNothing: (experienceId: Int) -> Unit,
    navigateToAddIngestion: () -> Unit,
    navigateToCalendar: () -> Unit,
    isFavoriteEnabled: Boolean,
    onChangeIsFavorite: (Boolean) -> Unit,
    isTimeRelativeToNow: Boolean,
    onChangeIsRelative: (Boolean) -> Unit,
    searchText: String,
    onChangeSearchText: (String) -> Unit,
    isSearchEnabled: Boolean,
    onChangeIsSearchEnabled: (Boolean) -> Unit,
    experiences: List<ExperienceWithIngestionsCompanionsAndRatings>,
    selectedSubstances: List<String>,
    allSubstances: List<String>,
    onAddSubstance: (String) -> Unit,
    onRemoveSubstance: (String) -> Unit,
    savedExperienceId: Int? = null,
    onSaveFeedbackShown: (Int) -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()
    val reducedMotion = LocalJournalReducedMotion.current
    val highlight = remember { Animatable(0f) }
    var highlightedId by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(savedExperienceId, reducedMotion) {
        highlightedId = null
        val id = savedExperienceId ?: return@LaunchedEffect
        if (!reducedMotion && android.animation.ValueAnimator.areAnimatorsEnabled()) {
            val visibleAtStart = listState.layoutInfo.visibleItemsInfo
            val visible = withTimeoutOrNull(350) {
                snapshotFlow {
                    val layout = listState.layoutInfo
                    layout.visibleItemsInfo.any {
                        it.key == id && it.offset < layout.viewportEndOffset &&
                            it.offset + it.size > layout.viewportStartOffset
                    }
                }.first { it }
            } == true
            if (visible && (visibleAtStart.isEmpty() || visibleAtStart.any { it.key == id } ||
                    listState.firstVisibleItemIndex == 0)) {
                highlightedId = id
                highlight.snapTo(1f)
                highlight.animateTo(0f, tween(JournalHighlightMillis))
                highlightedId = null
            }
        }
        onSaveFeedbackShown(id)
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            JournalTopAppBar(
                title = { Text(stringResource(R.string.journal)) },
                actions = {
                    IconToggleButton(
                        checked = isTimeRelativeToNow,
                        onCheckedChange = onChangeIsRelative
                    ) {
                        if (isTimeRelativeToNow) {
                            Icon(Icons.Filled.Timer, contentDescription = stringResource(R.string.regular_time))
                        } else {
                            Icon(Icons.Outlined.Timer, contentDescription = stringResource(R.string.time_relative_to_now))
                        }
                    }
                    IconToggleButton(
                        checked = isFavoriteEnabled,
                        onCheckedChange = onChangeIsFavorite
                    ) {
                        if (isFavoriteEnabled) {
                            Icon(Icons.Filled.Star, contentDescription = stringResource(R.string.is_favorite))
                        } else {
                            Icon(Icons.Outlined.StarOutline, contentDescription = stringResource(R.string.is_not_favorite))
                        }
                    }
                    IconToggleButton(
                        checked = isSearchEnabled,
                        onCheckedChange = onChangeIsSearchEnabled
                    ) {
                        if (isSearchEnabled) {
                            Icon(Icons.Outlined.SearchOff, contentDescription = stringResource(R.string.search_off))
                        } else {
                            Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search))
                        }
                    }
                    IconButton(onClick = navigateToCalendar) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = stringResource(R.string.navigate_to_calendar)
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            if (!isSearchEnabled) {
                val interaction = remember { MutableInteractionSource() }
                val label = stringResource(R.string.add_ingestion)
                ExtendedFloatingActionButton(
                    onClick = navigateToAddIngestion,
                    modifier = Modifier.journalPress(interaction).semantics { contentDescription = label },
                    interactionSource = interaction,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.ingestion)) },
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AnimatedVisibility(visible = isSearchEnabled) {
                Column {
                    val focusManager = LocalFocusManager.current
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = onChangeSearchText,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = CircleShape,
                        placeholder = { Text(text = stringResource(R.string.search_experiences)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search)) },
                        trailingIcon = {
                            if (searchText.isNotEmpty()) {
                                IconButton(onClick = { onChangeSearchText("") }) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                                }
                            }
                        },
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        singleLine = true
                    )
                    
                    // Multi-substance search
                    MultiSubstanceSearchBar(
                        selectedSubstances = selectedSubstances,
                        availableSubstances = allSubstances,
                        onAddSubstance = onAddSubstance,
                        onRemoveSubstance = onRemoveSubstance
                    )
                }
            }

            if (experiences.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                ) {
                    when {
                        isSearchEnabled && searchText.isNotEmpty() -> {
                            val title = stringResource(R.string.no_results)
                            val description = if(isFavoriteEnabled) stringResource(R.string.no_favorite_experience_titles_match_your_search)
                            else stringResource(R.string.no_experience_titles_match_your_search)
                            EmptyScreenDisclaimer(title = title, description = description)
                        }
                        !isSearchEnabled && isFavoriteEnabled -> {
                            EmptyScreenDisclaimer(
                                title = stringResource(R.string.no_favorites),
                                description = stringResource(R.string.no_favorites_description)
                            )
                        }
                        !isSearchEnabled && !isFavoriteEnabled -> {
                            EmptyScreenDisclaimer(
                                title = stringResource(R.string.no_experiences_yet),
                                description = stringResource(R.string.add_your_first_ingestion)
                            )
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
                    ) {
                        items(experiences, key = { it.experience.id }) { experienceWithIngestions ->
                            ExperienceRow(
                                experienceWithIngestions,
                                navigateToExperienceScreen = {
                                    navigateToExperiencePopNothing(experienceWithIngestions.experience.id)
                                },
                                isTimeRelativeToNow = isTimeRelativeToNow,
                                highlight = if (highlightedId == experienceWithIngestions.experience.id) {
                                    { highlight.value }
                                } else null
                            )
                        }
                    }

                    val isScrollUpButtonShown by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
                    this@Column.AnimatedVisibility(
                        visible = isScrollUpButtonShown,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        val scope = rememberCoroutineScope()
                        SmallFloatingActionButton(
                            modifier = Modifier.padding(16.dp),
                            onClick = { scope.launch { listState.animateScrollToItem(index = 0) } }
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.scroll_to_top))
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun ExperiencesScreenPreview(
    @PreviewParameter(
        JournalScreenPreviewProvider::class,
    ) experiences: List<ExperienceWithIngestionsCompanionsAndRatings>,
) {
    JournalTheme {
        JournalScreen(
            navigateToExperiencePopNothing = {},
            navigateToAddIngestion = {},
            navigateToCalendar = {},
            isFavoriteEnabled = false,
            onChangeIsFavorite = {},
            isTimeRelativeToNow = true,
            onChangeIsRelative = {},
            searchText = "",
            onChangeSearchText = {},
            isSearchEnabled = true,
            onChangeIsSearchEnabled = {},
            experiences = experiences,
            selectedSubstances = emptyList(),
            allSubstances = emptyList(),
            onAddSubstance = {},
            onRemoveSubstance = {},
        )
    }
}
