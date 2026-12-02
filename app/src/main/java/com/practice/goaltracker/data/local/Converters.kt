package com.practice.goaltracker.data.local

import androidx.room.TypeConverter
import java.time.LocalDate

/** Dates are stored as epoch days (days since 1970-01-01). */
class Converters {
    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)
}
