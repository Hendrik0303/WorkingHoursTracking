package com.example.keysightworkinghours

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.keysightworkinghours.data.local.AppDatabase
import com.example.keysightworkinghours.data.local.dao.WorkDayDao
import com.example.keysightworkinghours.data.repository.WorkDayRepository
import com.example.keysightworkinghours.data.repository.WorkDayRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class WorkDayRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: WorkDayDao
    private lateinit var repository: WorkDayRepository

    private val testDate = LocalDate.of(2025, 3, 10)
    private val t1 = Instant.parse("2025-03-10T08:00:00Z")
    private val t2 = Instant.parse("2025-03-10T12:00:00Z")
    private val t3 = Instant.parse("2025-03-10T17:00:00Z")

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = db.workDayDao()
        repository = WorkDayRepositoryImpl(dao)
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    fun startCreatesNewWorkDayIfNotExists() = runBlocking {
        val started = repository.start(date = testDate, now = t1)

        assertEquals(testDate, started.date)
        assertEquals(t1, started.startTime)
        assertNull(started.endTime)

        val flowVal = repository.getWorkDayFlow(testDate).first()
        assertNotNull(flowVal)
        assertEquals(t1, flowVal?.startTime)
    }

    @Test
    fun startPressedTwiceIgnoresOriginalStartTime() = runBlocking {
        repository.start(date = testDate, now = t1)
        val secondStart = repository.start(date = testDate, now = t2)

        assertEquals(t1, secondStart.startTime) // Keeps original t1 start
        assertNull(secondStart.endTime)
    }

    @Test
    fun stopWithNoStartReturnsNull() = runBlocking {
        val stopped = repository.stop(date = testDate, now = t2)
        assertNull(stopped)
    }

    @Test
    fun stopAfterStartSetsEndTime() = runBlocking {
        repository.start(date = testDate, now = t1)
        val stopped = repository.stop(date = testDate, now = t3)

        assertNotNull(stopped)
        assertEquals(t1, stopped?.startTime)
        assertEquals(t3, stopped?.endTime)
    }

    @Test
    fun startAfterStopResumesDayByClearingEndTime() = runBlocking {
        // 1. Start
        repository.start(date = testDate, now = t1)
        // 2. Stop (accidental)
        repository.stop(date = testDate, now = t2)

        // 3. Start again -> resumes day
        val resumed = repository.start(date = testDate, now = t3)
        assertEquals(t1, resumed.startTime)
        assertNull(resumed.endTime)

        val current = repository.getWorkDayFlow(testDate).first()
        assertNull(current?.endTime)
    }

    @Test
    fun updateBreakAndTargetMinutes() = runBlocking {
        repository.start(date = testDate, now = t1)

        repository.updateBreakMinutes(testDate, 45)
        repository.updateTargetMinutes(testDate, 420)

        val updated = repository.getWorkDayFlow(testDate).first()
        assertEquals(45, updated?.breakMinutes)
        assertEquals(420, updated?.targetMinutes)
    }

    @Test
    fun getAllWorkDaysFlowReturnsNewestFirst() = runBlocking {
        val date1 = LocalDate.of(2025, 3, 10)
        val date2 = LocalDate.of(2025, 3, 11)

        repository.start(date = date1, now = t1)
        repository.start(date = date2, now = t1)

        val all = repository.getAllWorkDaysFlow().first()
        assertEquals(2, all.size)
        assertEquals(date2, all[0].date)
        assertEquals(date1, all[1].date)
    }
}
