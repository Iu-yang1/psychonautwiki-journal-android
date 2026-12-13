package com.isaakhanimann.journal.data.room.experiences

import android.app.Application
import androidx.room.Room
import com.isaakhanimann.journal.data.hrt.HrtRepository
import com.isaakhanimann.journal.data.room.AppDatabase
import com.isaakhanimann.journal.data.room.experiences.entities.Experience
import com.isaakhanimann.journal.data.room.experiences.entities.Ingestion
import com.isaakhanimann.journal.data.room.experiences.entities.SubstanceCompanion
import com.isaakhanimann.journal.data.substances.AdministrationRoute
import com.isaakhanimann.journal.data.substances.parse.SubstanceParser
import com.isaakhanimann.journal.data.substances.repositories.SubstanceRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class JournalIngestionGroupingTest {
    private val zone = ZoneId.of("Asia/Singapore")
    private val date = LocalDate.of(2026, 12, 13)
    private lateinit var database: AppDatabase
    private lateinit var repository: ExperienceRepository

    @Before
    fun open() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = ExperienceRepository(
            database.experienceDao(), HrtRepository(database, SubstanceRepository(context, SubstanceParser()))
        )
    }

    @After
    fun close() = database.close()

    @Test
    fun lateIngestionStaysInSelectedJournalAfterManyEarlierRecords() = runBlocking {
        val firstTime = time(1)
        val oldSortDate = firstTime.minus(7, ChronoUnit.DAYS)
        val entries = (0..230).map { ingestion(firstTime.plusSeconds(it.toLong())) }
        val id = repository.saveJournalIngestions(entries.reversed(), null, journal(oldSortDate), false, zone)

        val (_, suggested) = repository.getExperiencesForIngestion(date, zone)
        assertEquals(id, suggested?.experience?.id)
        val lateTime = time(23)
        val added = listOf(ingestion(lateTime, "First component"), ingestion(lateTime, "Second component"))
        assertEquals(id, repository.saveJournalIngestions(added, id, journal(lateTime), false, zone))

        val stored = database.experienceDao().getExperienceWithIngestionsCompanionsAndRatings(id)!!
        assertEquals(233, stored.ingestionsWithCompanions.size)
        assertEquals(firstTime, stored.sortInstant)
        assertEquals(oldSortDate, stored.experience.sortDate)
        assertEquals(1, database.experienceDao().getAllExperiencesWithIngestionsTimedNotesAndRatingsSorted().size)
    }

    @Test
    fun midnightStartsNewJournalButManualTargetsAreRespected() = runBlocking {
        val previousTime = time(0).minusSeconds(1)
        val previousId = save(previousTime)
        assertNull(repository.getExperiencesForIngestion(date, zone).second)

        val midnight = time(0)
        val todayId = save(midnight)
        assertNotEquals(previousId, todayId)
        assertEquals(todayId, repository.getExperiencesForIngestion(date, zone).second?.experience?.id)
        assertEquals(previousId, save(time(1), selectedId = previousId))
        assertEquals(todayId, repository.getExperiencesForIngestion(date, zone).second?.experience?.id)
        assertNotEquals(todayId, save(time(2), reuseSameDay = false))
    }

    @Test
    fun concurrentAutomaticSavesReuseOneJournal() = runBlocking {
        val first = async { save(time(8)) }
        val second = async { save(time(9)) }
        val ids = awaitAll(first, second)
        assertEquals(ids.first(), ids.last())
        val journal = database.experienceDao().getAllExperiencesWithIngestionsTimedNotesAndRatingsSorted().single()
        assertEquals(setOf(time(8), time(9)), journal.ingestions.map { it.time }.toSet())
    }

    private fun time(hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant()

    private fun journal(time: Instant) = Experience(0, "Journal", "", sortDate = time, location = null)

    private fun ingestion(time: Instant, substanceName: String = "Test medication") =
        Ingestion(substanceName = substanceName, time = time, administrationRoute = AdministrationRoute.ORAL,
            dose = 1.0, isDoseAnEstimate = false, estimatedDoseStandardDeviation = null, units = "mg",
            experienceId = 0, notes = null, stomachFullness = null, consumerName = null, customUnitId = null) to
            SubstanceCompanion(substanceName, null, null)

    private suspend fun save(time: Instant, selectedId: Int? = null, reuseSameDay: Boolean = true) =
        repository.saveJournalIngestions(listOf(ingestion(time)), selectedId, journal(time), reuseSameDay, zone)
}
