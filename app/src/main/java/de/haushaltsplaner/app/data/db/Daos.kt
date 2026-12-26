package de.haushaltsplaner.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import de.haushaltsplaner.app.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE isArchived = 0 AND type = :type ORDER BY sortOrder ASC, name ASC")
    fun observeActiveByType(type: TransactionType): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM categories WHERE isFuelCategory = 1")
    suspend fun countFuelCategories(): Int

    @Query("UPDATE categories SET isFuelCategory = :isFuel WHERE id = :id")
    suspend fun setFuelCategory(id: Long, isFuel: Boolean)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("UPDATE categories SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface RecurringRuleDao {
    @Transaction
    @Query("SELECT * FROM recurring_rules ORDER BY type ASC, isActive DESC, title ASC")
    fun observeAllWithCategory(): Flow<List<RecurringRuleWithCategory>>

    @Query("SELECT * FROM recurring_rules ORDER BY id ASC")
    suspend fun getAll(): List<RecurringRuleEntity>

    @Query("SELECT * FROM recurring_rules WHERE isActive = 1")
    suspend fun getActive(): List<RecurringRuleEntity>

    @Query("SELECT * FROM recurring_rules WHERE id = :id")
    suspend fun getById(id: Long): RecurringRuleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(rule: RecurringRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<RecurringRuleEntity>)

    @Update
    suspend fun update(rule: RecurringRuleEntity)

    @Query("UPDATE recurring_rules SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recurring_rules")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE yearMonth = :yearMonth AND isSkipped = 0
        ORDER BY dateEpochDay DESC, id DESC
        """
    )
    fun observeMonthWithCategory(yearMonth: String): Flow<List<TransactionWithCategory>>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE yearMonth IN (:yearMonths) AND isSkipped = 0
        ORDER BY dateEpochDay DESC, id DESC
        """
    )
    fun observeMonthsWithCategory(yearMonths: List<String>): Flow<List<TransactionWithCategory>>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE yearMonth LIKE :yearPrefix AND isSkipped = 0
        ORDER BY dateEpochDay DESC, id DESC
        """
    )
    fun observeYearWithCategory(yearPrefix: String): Flow<List<TransactionWithCategory>>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE yearMonth = :yearMonth AND isSkipped = 0
        ORDER BY dateEpochDay DESC, id DESC
        """
    )
    suspend fun getMonthWithCategory(yearMonth: String): List<TransactionWithCategory>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE yearMonth LIKE :yearPrefix AND isSkipped = 0
        ORDER BY dateEpochDay DESC, id DESC
        """
    )
    suspend fun getYearWithCategory(yearPrefix: String): List<TransactionWithCategory>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAll(): List<TransactionEntity>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE isSkipped = 0
          AND (
              fuelQuantityHundredths IS NOT NULL
              OR odometerKm IS NOT NULL
              OR fuelType IS NOT NULL
              OR tripDistanceTenthsKm IS NOT NULL
          )
        ORDER BY dateEpochDay ASC, odometerKm ASC, id ASC
        """
    )
    fun observeFuelTransactions(): Flow<List<TransactionWithCategory>>

    @Query("SELECT MAX(odometerKm) FROM transactions WHERE isSkipped = 0 AND odometerKm IS NOT NULL")
    suspend fun getLatestOdometerKm(): Int?

    @Query("SELECT occurrenceKey FROM transactions WHERE yearMonth = :yearMonth AND occurrenceKey IS NOT NULL")
    suspend fun getOccurrenceKeysForMonth(yearMonth: String): List<String>

    @Query("SELECT DISTINCT yearMonth FROM transactions WHERE recurringRuleId = :ruleId")
    suspend fun getDistinctYearMonthsForRule(ruleId: Long): List<String>

    @Query("SELECT DISTINCT yearMonth FROM transactions WHERE recurringRuleId = :ruleId AND isManuallyEdited = 1 AND isSkipped = 0")
    suspend fun getManuallyEditedYearMonthsForRule(ruleId: Long): List<String>

    @Query("DELETE FROM transactions WHERE recurringRuleId = :ruleId AND isManuallyEdited = 0 AND isSkipped = 0")
    suspend fun deleteUntouchedOccurrencesForRule(ruleId: Long)

    @Query("DELETE FROM transactions WHERE recurringRuleId = :ruleId AND isManuallyEdited = 0 AND isSkipped = 0 AND yearMonth >= :fromYearMonth")
    suspend fun deleteUntouchedOccurrencesForRuleFromMonth(ruleId: Long, fromYearMonth: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(transactions: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE transactions SET isSkipped = :skipped WHERE id = :id")
    suspend fun setSkipped(id: Long, skipped: Boolean)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observe(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun get(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)

    @Query("DELETE FROM app_settings")
    suspend fun deleteAll()
}
