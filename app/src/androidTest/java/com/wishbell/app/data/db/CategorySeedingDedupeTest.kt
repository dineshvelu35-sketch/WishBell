package com.wishbell.app.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wishbell.app.data.repo.EventRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * Regression tests for "Family"/"Others" (etc) appearing multiple times in
 * the Events and Add/Edit screens' category chips.
 *
 * Root cause: two independent seeding paths - AppDatabase's Room onCreate
 * callback and WishBellApp.onCreate's defensive ensureDefaultCategories -
 * both guarded only by a non-atomic `categoryDao.count() == 0` check, with
 * no uniqueness constraint on the category name. On first launch both could
 * observe an empty table before either committed its insert, so both
 * inserted a full default set, leaving two rows named "Family", two named
 * "Friends", etc. These tests reproduce that exact race against the real,
 * current (v2) schema and confirm it can no longer duplicate rows.
 */
@RunWith(AndroidJUnit4::class)
class CategorySeedingDedupeTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val dbName = "seeding-test-${UUID.randomUUID()}.db"
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.databaseBuilder(context, AppDatabase::class.java, dbName).build()
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun insertAll_calledTwiceWithSameSeedList_doesNotDuplicateRows() = runBlocking {
        val seed = DefaultCategories.seed(context)

        // This reproduces exactly what the race condition used to do: both
        // historical call sites ultimately called insertAll with the same
        // default-category list.
        db.categoryDao().insertAll(seed)
        db.categoryDao().insertAll(seed)

        val all = db.categoryDao().getAllOnce()
        assertEquals("seeding twice must not duplicate rows", seed.size, all.size)
        val names = all.map { it.name }
        assertEquals("every category name must appear exactly once", names.distinct().size, names.size)
    }

    @Test
    fun ensureDefaultCategories_safeWhenCalledConcurrentlyFromTwoPaths() = runBlocking {
        val repository = EventRepository(db.eventDao(), db.categoryDao())

        // Fire both of the app's historical seeding call sites concurrently
        // (the Room onCreate callback and WishBellApp.onCreate's defensive
        // re-seed both ultimately call repository.ensureDefaultCategories),
        // to directly reproduce the race window rather than just its result.
        val jobs = listOf(
            async { repository.ensureDefaultCategories { DefaultCategories.seed(context) } },
            async { repository.ensureDefaultCategories { DefaultCategories.seed(context) } }
        )
        jobs.awaitAll()

        val all = db.categoryDao().getAllOnce()
        val expectedCount = DefaultCategories.seed(context).size
        assertEquals("concurrent seeding attempts must not duplicate categories", expectedCount, all.size)
    }

    @Test
    fun duplicateCategoryNameCanNeverExistAfterSeeding() = runBlocking {
        val repository = EventRepository(db.eventDao(), db.categoryDao())
        repository.ensureDefaultCategories { DefaultCategories.seed(context) }
        val existingName = db.categoryDao().getAllOnce().first().name

        // A later attempt to create a new category with a name that
        // collides with an existing one must never result in two rows
        // sharing that name (it may replace, since `upsert` uses REPLACE
        // conflict resolution - what matters is it can't duplicate, and it
        // must not crash).
        runCatching {
            repository.addCategory(CategoryEntity(name = existingName, colorHex = "#000000"))
        }

        val rowsWithThatName = db.categoryDao().getAllOnce().count { it.name == existingName }
        assertTrue("must never end up with two rows sharing the same category name", rowsWithThatName == 1)
    }
}
