package gr.apolytikia.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "hymn", primaryKeys = ["year", "month", "day", "position"])
data class HymnEntity(
    val year: Int,
    val month: Int,
    val day: Int,
    val position: Int,
    val name: String,
    val toneLine: String,
    val text: String,
)

/** A great feast of a given year (fixed or movable), from saint.gr's feast calendars. */
@Entity(tableName = "feast", primaryKeys = ["year", "month", "day"])
data class FeastEntity(
    val year: Int,
    val month: Int,
    val day: Int,
    val name: String,
)

/** One bundled year file; [checksum] tells whether the asset changed since it was imported. */
@Entity(tableName = "dataset")
data class DatasetEntity(
    @PrimaryKey val year: Int,
    val checksum: Long,
    val hymnCount: Int,
    val provisional: Boolean = false,
)

@Dao
abstract class HymnDao {
    @Query("SELECT * FROM hymn WHERE year = :year AND month = :month AND day = :day ORDER BY position")
    abstract fun hymnsOn(year: Int, month: Int, day: Int): Flow<List<HymnEntity>>

    @Query("SELECT name FROM feast WHERE year = :year AND month = :month AND day = :day")
    abstract fun feastNameOn(year: Int, month: Int, day: Int): Flow<String?>

    @Query("SELECT * FROM feast WHERE year = :year AND month = :month")
    abstract fun feastsIn(year: Int, month: Int): Flow<List<FeastEntity>>

    @Query("SELECT year FROM dataset ORDER BY year")
    abstract fun years(): Flow<List<Int>>

    @Query("SELECT year FROM dataset WHERE provisional")
    abstract fun provisionalYears(): Flow<List<Int>>

    @Query("SELECT * FROM dataset")
    abstract suspend fun datasets(): List<DatasetEntity>

    @Insert
    protected abstract suspend fun insertHymns(hymns: List<HymnEntity>)

    @Insert
    protected abstract suspend fun insertFeasts(feasts: List<FeastEntity>)

    @Query("DELETE FROM feast WHERE year = :year")
    protected abstract suspend fun deleteFeastsOf(year: Int)

    @Query("DELETE FROM feast WHERE year NOT IN (:years)")
    protected abstract suspend fun deleteFeastsNotIn(years: List<Int>)

    @Upsert
    protected abstract suspend fun upsertDataset(dataset: DatasetEntity)

    @Query("DELETE FROM hymn WHERE year = :year")
    protected abstract suspend fun deleteHymnsOf(year: Int)

    @Query("DELETE FROM hymn WHERE year NOT IN (:years)")
    protected abstract suspend fun deleteHymnsNotIn(years: List<Int>)

    @Query("DELETE FROM dataset WHERE year NOT IN (:years)")
    protected abstract suspend fun deleteDatasetsNotIn(years: List<Int>)

    @Transaction
    open suspend fun replaceYear(dataset: DatasetEntity, hymns: List<HymnEntity>, feasts: List<FeastEntity>) {
        deleteHymnsOf(dataset.year)
        deleteFeastsOf(dataset.year)
        insertHymns(hymns)
        insertFeasts(feasts)
        upsertDataset(dataset)
    }

    @Transaction
    open suspend fun keepOnlyYears(years: List<Int>) {
        deleteHymnsNotIn(years)
        deleteFeastsNotIn(years)
        deleteDatasetsNotIn(years)
    }
}

@Database(entities = [HymnEntity::class, DatasetEntity::class, FeastEntity::class], version = 3, exportSchema = false)
abstract class HymnDatabase : RoomDatabase() {
    abstract fun hymnDao(): HymnDao
}
