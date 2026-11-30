package ir.aut.foodnotifier.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CafeteriaSummary
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.DeadlineSource
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.ManualEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "cafeterias")
data class CafeteriaEntity(
    @PrimaryKey val compositeKey: String,
    val id: Int,
    val name: String,
    val personGroupId: Int,
    val facilityType: String = FacilityType.FOOD.name,
    val hasNextWeekMenu: Boolean = false,
    val nextWeekStartJalali: String = "",
    val lastError: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): Cafeteria = Cafeteria(
        id = id,
        name = name,
        personGroupId = personGroupId,
        facilityType = runCatching { FacilityType.valueOf(facilityType) }.getOrDefault(FacilityType.FOOD)
    )

    fun toSummary(): CafeteriaSummary = CafeteriaSummary(
        compositeKey = compositeKey,
        id = id,
        name = name,
        personGroupId = personGroupId,
        facilityType = facilityType,
        hasNextWeekMenu = hasNextWeekMenu,
        nextWeekStartJalali = nextWeekStartJalali,
        lastError = lastError,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromSummary(s: CafeteriaSummary): CafeteriaEntity = CafeteriaEntity(
            compositeKey = s.compositeKey,
            id = s.id,
            name = s.name,
            personGroupId = s.personGroupId,
            facilityType = s.facilityType,
            hasNextWeekMenu = s.hasNextWeekMenu,
            nextWeekStartJalali = s.nextWeekStartJalali,
            lastError = s.lastError,
            updatedAtMillis = s.updatedAtMillis
        )
    }
}

@Entity(tableName = "food_items")
data class FoodItemEntity(
    @PrimaryKey val uniqueKey: String,
    val jalaliDate: String,
    val dayOfWeekFa: String,
    val gregorianDate: String,
    val mealName: String,
    val categoryName: String,
    val cafeteriaId: Int,
    val cafeteriaName: String,
    val personGroupId: Int = Cafeteria.DEFAULT_PERSON_GROUP_ID,
    val facilityType: String = FacilityType.FOOD.name,
    val foodId: Int,
    val foodProgramId: Int,
    val reserveRecordId: Long,
    val name: String,
    val priceRial: Long,
    val priceFormatted: String,
    val subsidizedPriceRial: Long?,
    val freePriceRial: Long?,
    val isReserved: Boolean,
    val isEnabled: Boolean,
    val reservedCount: Int
) {
    fun toDomain(): FoodItem = FoodItem(
        uniqueKey = uniqueKey,
        jalaliDate = jalaliDate,
        dayOfWeekFa = dayOfWeekFa,
        gregorianDate = gregorianDate,
        mealName = mealName,
        categoryName = categoryName,
        cafeteriaId = cafeteriaId,
        cafeteriaName = cafeteriaName,
        personGroupId = personGroupId,
        facilityType = runCatching { FacilityType.valueOf(facilityType) }.getOrDefault(FacilityType.FOOD),
        foodId = foodId,
        foodProgramId = foodProgramId,
        reserveRecordId = reserveRecordId,
        name = name,
        priceRial = priceRial,
        priceFormatted = priceFormatted,
        subsidizedPriceRial = subsidizedPriceRial,
        freePriceRial = freePriceRial,
        isReserved = isReserved,
        isEnabled = isEnabled,
        reservedCount = reservedCount
    )

    companion object {
        fun fromDomain(item: FoodItem): FoodItemEntity = FoodItemEntity(
            uniqueKey = item.uniqueKey,
            jalaliDate = item.jalaliDate,
            dayOfWeekFa = item.dayOfWeekFa,
            gregorianDate = item.gregorianDate,
            mealName = item.mealName,
            categoryName = item.categoryName,
            cafeteriaId = item.cafeteriaId,
            cafeteriaName = item.cafeteriaName,
            personGroupId = item.personGroupId,
            facilityType = item.facilityType.name,
            foodId = item.foodId,
            foodProgramId = item.foodProgramId,
            reserveRecordId = item.reserveRecordId,
            name = item.name,
            priceRial = item.priceRial,
            priceFormatted = item.priceFormatted,
            subsidizedPriceRial = item.subsidizedPriceRial,
            freePriceRial = item.freePriceRial,
            isReserved = item.isReserved,
            isEnabled = item.isEnabled,
            reservedCount = item.reservedCount
        )
    }
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM cafeterias ORDER BY facilityType ASC, personGroupId ASC, name ASC")
    fun observeCafeterias(): Flow<List<CafeteriaEntity>>

    @Query("SELECT * FROM cafeterias ORDER BY facilityType ASC, personGroupId ASC, name ASC")
    suspend fun getCafeterias(): List<CafeteriaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCafeterias(items: List<CafeteriaEntity>)

    @Query("DELETE FROM cafeterias")
    suspend fun clearCafeterias()

    @Transaction
    suspend fun replaceAllCafeterias(items: List<CafeteriaEntity>) {
        clearCafeterias()
        if (items.isNotEmpty()) upsertCafeterias(items)
    }

    @Query("SELECT * FROM food_items ORDER BY jalaliDate ASC, cafeteriaName ASC, mealName ASC, name ASC")
    fun observeAllFoods(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items ORDER BY jalaliDate ASC, cafeteriaName ASC, mealName ASC, name ASC")
    suspend fun getAllFoods(): List<FoodItemEntity>

    @Query("SELECT * FROM food_items WHERE uniqueKey IN (:keys)")
    suspend fun getFoodsByUniqueKeys(keys: List<String>): List<FoodItemEntity>

    @Query("SELECT * FROM food_items WHERE jalaliDate = :jalaliDate ORDER BY cafeteriaName ASC, mealName ASC, name ASC")
    suspend fun getFoodsForDate(jalaliDate: String): List<FoodItemEntity>

    @Query("SELECT * FROM food_items WHERE jalaliDate = :jalaliDate AND isReserved = 1 ORDER BY mealName ASC, cafeteriaName ASC")
    suspend fun getReservedFoodsForDate(jalaliDate: String): List<FoodItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFoods(items: List<FoodItemEntity>)

    @Query("DELETE FROM food_items WHERE jalaliDate IN (:dates)")
    suspend fun deleteFoodsForDates(dates: List<String>)

    @Query("DELETE FROM food_items WHERE jalaliDate IN (:dates) AND facilityType = :facilityType")
    suspend fun deleteFoodsForDatesByType(facilityType: String, dates: List<String>)

    @Query("DELETE FROM food_items WHERE cafeteriaId = :cafeteriaId AND personGroupId = :personGroupId AND jalaliDate IN (:dates)")
    suspend fun deleteFoodsForCafeteriaDates(cafeteriaId: Int, personGroupId: Int, dates: List<String>)

    @Query("DELETE FROM food_items")
    suspend fun clearAllFoods()

    @Transaction
    suspend fun replaceDatesFoodsByType(facilityType: String, dates: List<String>, items: List<FoodItemEntity>) {
        if (dates.isNotEmpty()) {
            deleteFoodsForDatesByType(facilityType, dates)
        }
        if (items.isNotEmpty()) {
            upsertFoods(items)
        }
    }

    @Transaction
    suspend fun replaceDatesFoods(dates: List<String>, items: List<FoodItemEntity>) {
        if (dates.isNotEmpty()) {
            deleteFoodsForDates(dates)
        }
        if (items.isNotEmpty()) {
            upsertFoods(items)
        }
    }

    @Transaction
    suspend fun replaceCafeteriaDatesFoods(
        cafeteriaId: Int,
        personGroupId: Int,
        dates: List<String>,
        items: List<FoodItemEntity>
    ) {
        if (dates.isNotEmpty()) {
            deleteFoodsForCafeteriaDates(cafeteriaId, personGroupId, dates)
        }
        if (items.isNotEmpty()) {
            upsertFoods(items)
        }
    }
}

@Entity(tableName = "course_deadlines")
data class CourseDeadlineEntity(
    @PrimaryKey val uniqueKey: String,
    val courseId: Int,
    val courseName: String,
    val title: String,
    val jalaliDate: String,
    val timeText: String,
    val snippet: String,
    val source: String,
    val isSubmitted: Boolean?,
    val url: String
) {
    fun toDomain(): CourseDeadline = CourseDeadline(
        uniqueKey = uniqueKey,
        courseId = courseId,
        courseName = courseName,
        title = title,
        jalaliDate = jalaliDate,
        timeText = timeText,
        snippet = snippet,
        source = runCatching { DeadlineSource.valueOf(source) }.getOrDefault(DeadlineSource.CALENDAR),
        isSubmitted = isSubmitted,
        url = url
    )

    companion object {
        fun fromDomain(d: CourseDeadline): CourseDeadlineEntity = CourseDeadlineEntity(
            uniqueKey = d.uniqueKey,
            courseId = d.courseId,
            courseName = d.courseName,
            title = d.title,
            jalaliDate = d.jalaliDate,
            timeText = d.timeText,
            snippet = d.snippet,
            source = d.source.name,
            isSubmitted = d.isSubmitted,
            url = d.url
        )
    }
}

@Entity(tableName = "parsed_resources")
data class ParsedResourceCacheEntity(
    @PrimaryKey val resourceKey: String,
    val courseId: Int,
    val title: String,
    val scannedAtMillis: Long
)

@Dao
interface CourseDeadlineDao {
    @Query("SELECT * FROM course_deadlines ORDER BY jalaliDate ASC, timeText ASC, courseName ASC")
    fun observeAllDeadlines(): Flow<List<CourseDeadlineEntity>>

    @Query("SELECT * FROM course_deadlines WHERE jalaliDate = :jalaliDate ORDER BY timeText ASC, courseName ASC")
    suspend fun getDeadlinesForDate(jalaliDate: String): List<CourseDeadlineEntity>

    @Query("SELECT * FROM course_deadlines WHERE uniqueKey LIKE :prefix || '%'")
    suspend fun getDeadlinesByPrefix(prefix: String): List<CourseDeadlineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeadlines(items: List<CourseDeadlineEntity>)

    @Query("DELETE FROM course_deadlines")
    suspend fun clearAllDeadlines()

    @Transaction
    suspend fun replaceAllDeadlines(items: List<CourseDeadlineEntity>) {
        clearAllDeadlines()
        if (items.isNotEmpty()) {
            upsertDeadlines(items)
        }
    }

    @Query("SELECT * FROM parsed_resources WHERE resourceKey = :key LIMIT 1")
    suspend fun getParsedResource(key: String): ParsedResourceCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParsedResource(item: ParsedResourceCacheEntity)

    @Query("DELETE FROM parsed_resources")
    suspend fun clearParsedResources()
}

@Entity(tableName = "manual_events")
data class ManualEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val jalaliDate: String,
    val timeText: String,
    val description: String,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): ManualEvent = ManualEvent(
        id = id,
        title = title,
        jalaliDate = jalaliDate,
        timeText = timeText,
        description = description
    )
}

@Dao
interface ManualEventDao {
    @Query("SELECT * FROM manual_events ORDER BY jalaliDate ASC, timeText ASC, id DESC")
    fun observeAllManualEvents(): Flow<List<ManualEventEntity>>

    @Query("SELECT * FROM manual_events WHERE jalaliDate = :jalaliDate ORDER BY timeText ASC, id DESC")
    suspend fun getManualEventsForDate(jalaliDate: String): List<ManualEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(item: ManualEventEntity): Long

    @Query("UPDATE manual_events SET title = :title, jalaliDate = :jalaliDate, timeText = :timeText, description = :description WHERE id = :id")
    suspend fun updateEvent(
        id: Long,
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    )

    @Query("DELETE FROM manual_events WHERE id = :id")
    suspend fun deleteEvent(id: Long)

    @Query("DELETE FROM manual_events")
    suspend fun clearAll()
}

@Database(
    entities = [
        CafeteriaEntity::class,
        FoodItemEntity::class,
        CourseDeadlineEntity::class,
        ParsedResourceCacheEntity::class,
        ManualEventEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
    abstract fun courseDeadlineDao(): CourseDeadlineDao
    abstract fun manualEventDao(): ManualEventDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                // Force clean re-extraction of PDF deadlines with improved snippet formatting while keeping manual events.
                db.execSQL("DELETE FROM parsed_resources")
                db.execSQL("DELETE FROM course_deadlines")
            }
        }

        private val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cafeterias ADD COLUMN facilityType TEXT NOT NULL DEFAULT 'FOOD'")
                db.execSQL("ALTER TABLE food_items ADD COLUMN facilityType TEXT NOT NULL DEFAULT 'FOOD'")
                db.execSQL("ALTER TABLE food_items ADD COLUMN personGroupId INTEGER NOT NULL DEFAULT 27")
            }
        }

        private val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS cafeterias")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cafeterias (
                        compositeKey TEXT NOT NULL PRIMARY KEY,
                        id INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        personGroupId INTEGER NOT NULL,
                        facilityType TEXT NOT NULL DEFAULT 'FOOD',
                        hasNextWeekMenu INTEGER NOT NULL DEFAULT 0,
                        nextWeekStartJalali TEXT NOT NULL DEFAULT '',
                        lastError TEXT,
                        updatedAtMillis INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aut_food_db"
                ).addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class AndroidFoodStorage(private val dao: FoodDao) : FoodStorage {
    override fun observeCafeterias(): Flow<List<CafeteriaSummary>> =
        dao.observeCafeterias().map { list -> list.map { it.toSummary() } }

    override suspend fun getCafeterias(): List<CafeteriaSummary> =
        dao.getCafeterias().map { it.toSummary() }

    override suspend fun upsertCafeterias(items: List<CafeteriaSummary>) {
        dao.upsertCafeterias(items.map(CafeteriaEntity::fromSummary))
    }

    override suspend fun replaceCafeterias(items: List<CafeteriaSummary>) {
        dao.replaceAllCafeterias(items.map(CafeteriaEntity::fromSummary))
    }

    override fun observeAllFoods(): Flow<List<FoodItem>> =
        dao.observeAllFoods().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllFoods(): List<FoodItem> =
        dao.getAllFoods().map { it.toDomain() }

    override suspend fun getFoodsByUniqueKeys(keys: List<String>): List<FoodItem> =
        dao.getFoodsByUniqueKeys(keys).map { it.toDomain() }

    override suspend fun getReservedFoodsForDate(jalaliDate: String): List<FoodItem> =
        dao.getReservedFoodsForDate(jalaliDate).map { it.toDomain() }

    override suspend fun replaceDatesFoods(dates: List<String>, items: List<FoodItem>) {
        dao.replaceDatesFoods(dates, items.map(FoodItemEntity::fromDomain))
    }

    override suspend fun replaceCafeteriaDatesFoods(
        cafeteriaId: Int,
        personGroupId: Int,
        dates: List<String>,
        items: List<FoodItem>
    ) {
        dao.replaceCafeteriaDatesFoods(
            cafeteriaId = cafeteriaId,
            personGroupId = personGroupId,
            dates = dates,
            items = items.map(FoodItemEntity::fromDomain)
        )
    }

    override suspend fun clearAllFoods() {
        dao.clearAllFoods()
        dao.clearCafeterias()
    }
}

class AndroidCoursesStorage(
    private val deadlineDao: CourseDeadlineDao,
    private val manualDao: ManualEventDao
) : CoursesStorage {
    override fun observeAllDeadlines(): Flow<List<CourseDeadline>> =
        deadlineDao.observeAllDeadlines().map { list -> list.map { it.toDomain() } }

    override suspend fun getDeadlinesForDate(jalaliDate: String): List<CourseDeadline> =
        deadlineDao.getDeadlinesForDate(jalaliDate).map { it.toDomain() }

    override suspend fun getDeadlinesByPrefix(prefix: String): List<CourseDeadline> =
        deadlineDao.getDeadlinesByPrefix(prefix).map { it.toDomain() }

    override suspend fun replaceAllDeadlines(items: List<CourseDeadline>) {
        deadlineDao.replaceAllDeadlines(items.map(CourseDeadlineEntity::fromDomain))
    }

    override suspend fun hasParsedResource(resourceKey: String): Boolean =
        deadlineDao.getParsedResource(resourceKey) != null

    override suspend fun markResourceParsed(resourceKey: String, courseId: Int, title: String) {
        deadlineDao.upsertParsedResource(
            ParsedResourceCacheEntity(
                resourceKey = resourceKey,
                courseId = courseId,
                title = title,
                scannedAtMillis = System.currentTimeMillis()
            )
        )
    }

    override fun observeAllManualEvents(): Flow<List<ManualEvent>> =
        manualDao.observeAllManualEvents().map { list -> list.map { it.toDomain() } }

    override suspend fun getManualEventsForDate(jalaliDate: String): List<ManualEvent> =
        manualDao.getManualEventsForDate(jalaliDate).map { it.toDomain() }

    override suspend fun insertManualEvent(
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ): Long = manualDao.insertEvent(
        ManualEventEntity(
            title = title,
            jalaliDate = jalaliDate,
            timeText = timeText,
            description = description
        )
    )

    override suspend fun updateManualEvent(
        id: Long,
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ) {
        manualDao.updateEvent(
            id = id,
            title = title,
            jalaliDate = jalaliDate,
            timeText = timeText,
            description = description
        )
    }

    override suspend fun deleteManualEvent(id: Long) {
        manualDao.deleteEvent(id)
    }

    override suspend fun clearAllCoursesData() {
        deadlineDao.clearAllDeadlines()
        deadlineDao.clearParsedResources()
        manualDao.clearAll()
    }
}
