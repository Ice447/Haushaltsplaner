package de.haushaltsplaner.app.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import de.haushaltsplaner.app.data.model.CustomIntervalUnit
import de.haushaltsplaner.app.data.model.FuelType
import de.haushaltsplaner.app.data.model.RecurrenceFrequency
import de.haushaltsplaner.app.data.model.TransactionType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorArgb: Long,
    val monthlyBudgetCents: Long? = null,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val isFuelCategory: Boolean = false
)

@Entity(
    tableName = "recurring_rules",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("categoryId")]
)
data class RecurringRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountCents: Long,
    val type: TransactionType,
    val categoryId: Long,
    val frequency: RecurrenceFrequency,
    val dayOfMonth: Int,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long? = null,
    val isActive: Boolean = true,
    val note: String = "",
    val customIntervalCount: Int = 1,
    val customIntervalUnit: CustomIntervalUnit = CustomIntervalUnit.MONTHS
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = RecurringRuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["recurringRuleId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("yearMonth"),
        Index("categoryId"),
        Index("recurringRuleId"),
        Index(value = ["recurringRuleId", "occurrenceKey"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountCents: Long,
    val type: TransactionType,
    val categoryId: Long,
    val dateEpochDay: Long,
    val yearMonth: String,
    val note: String = "",
    val recurringRuleId: Long? = null,
    val occurrenceKey: String? = null,
    val isSkipped: Boolean = false,
    val isManuallyEdited: Boolean = false,
    val fuelType: FuelType? = null,
    val fuelQuantityHundredths: Long? = null,
    val odometerKm: Int? = null,
    val isFullTank: Boolean = true,
    val tripDistanceTenthsKm: Int? = null,
    val missedPreviousRefuel: Boolean = false
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val monthlyOverallBudgetCents: Long? = null
)

data class TransactionWithCategory(
    @Embedded val transaction: TransactionEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity
)

data class RecurringRuleWithCategory(
    @Embedded val rule: RecurringRuleEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity
)
