package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val durationMinutes: Int,
    val distanceKm: Float,
    val routeData: String, // Mock JSON of route points
    val fuelConsumedLiters: Float,
    val ecoScore: Int
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val type: String, // "Fuel", "Toll", "Other"
    val subtype: String? = null, // "Magna", "Premium" if Fuel
    val amount: Float,
    val category: String, // Auto-categorized by AI
    val receiptPhotoPath: String? = null
)

@Entity(tableName = "maintenance")
data class MaintenanceRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val type: String, // "Oil Change", "Tires", "Brakes"
    val isTuning: Boolean = false, // specific for oil change per prompt
    val mileage: Int,
    val nextDueMileage: Int,
    val notes: String,
    val receiptPhotoPath: String? = null
)

@Entity(tableName = "parking")
data class ParkingSpot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val latitude: Double,
    val longitude: Double,
    val photoPath: String? = null,
    val notePath: String? = null
)

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY timestamp DESC")
    fun getAllTrips(): Flow<List<Trip>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trip: Trip)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<Expense>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: Expense)
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance ORDER BY timestamp DESC")
    fun getAllMaintenance(): Flow<List<MaintenanceRecord>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: MaintenanceRecord)
}

@Dao
interface ParkingDao {
    @Query("SELECT * FROM parking ORDER BY timestamp DESC LIMIT 1")
    fun getLastParking(): Flow<ParkingSpot?>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(spot: ParkingSpot)
}

@Database(entities = [Trip::class, Expense::class, MaintenanceRecord::class, ParkingSpot::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun parkingDao(): ParkingDao
}

class AppRepository(
    private val tripDao: TripDao,
    private val expenseDao: ExpenseDao,
    private val maintenanceDao: MaintenanceDao,
    private val parkingDao: ParkingDao
) {
    val allTrips = tripDao.getAllTrips()
    val allExpenses = expenseDao.getAllExpenses()
    val allMaintenance = maintenanceDao.getAllMaintenance()
    val lastParking = parkingDao.getLastParking()

    suspend fun insertTrip(trip: Trip) = tripDao.insert(trip)
    suspend fun insertExpense(expense: Expense) = expenseDao.insert(expense)
    suspend fun insertMaintenance(maintenance: MaintenanceRecord) = maintenanceDao.insert(maintenance)
    suspend fun insertParking(spot: ParkingSpot) = parkingDao.insert(spot)
}
