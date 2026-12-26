package de.haushaltsplaner.app.data.db

import androidx.room.TypeConverter
import de.haushaltsplaner.app.data.model.CustomIntervalUnit
import de.haushaltsplaner.app.data.model.FuelType
import de.haushaltsplaner.app.data.model.RecurrenceFrequency
import de.haushaltsplaner.app.data.model.TransactionType

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromRecurrenceFrequency(value: RecurrenceFrequency): String = value.name

    @TypeConverter
    fun toRecurrenceFrequency(value: String): RecurrenceFrequency =
        RecurrenceFrequency.valueOf(value)

    @TypeConverter
    fun fromCustomIntervalUnit(value: CustomIntervalUnit): String = value.name

    @TypeConverter
    fun toCustomIntervalUnit(value: String): CustomIntervalUnit =
        CustomIntervalUnit.entries.firstOrNull { it.name == value } ?: CustomIntervalUnit.MONTHS

    @TypeConverter
    fun fromFuelType(value: FuelType?): String? = value?.name

    @TypeConverter
    fun toFuelType(value: String?): FuelType? =
        value?.let { raw -> FuelType.entries.firstOrNull { it.name == raw } }
}
