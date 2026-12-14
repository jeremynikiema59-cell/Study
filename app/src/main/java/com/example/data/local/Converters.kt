package com.example.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromCardType(type: CardType): String = type.name

    @TypeConverter
    fun toCardType(value: String): CardType =
        runCatching { CardType.valueOf(value) }.getOrDefault(CardType.SUMMARY)

    @TypeConverter
    fun fromMasteryStatus(status: MasteryStatus): String = status.name

    @TypeConverter
    fun toMasteryStatus(value: String): MasteryStatus =
        runCatching { MasteryStatus.valueOf(value) }.getOrDefault(MasteryStatus.NEW)
}
