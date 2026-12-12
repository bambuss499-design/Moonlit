package com.moonlit.dreams.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.moonlit.dreams.data.model.ChatMessageEntity
import com.moonlit.dreams.data.model.ConversationEntity
import com.moonlit.dreams.data.model.DreamEntity
import com.moonlit.dreams.data.model.IntentionEntity
import com.moonlit.dreams.data.model.ReminderEntity
import com.moonlit.dreams.data.model.TrainingProgressEntity

@Database(
    entities = [
        DreamEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        ReminderEntity::class,
        TrainingProgressEntity::class,
        IntentionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(MoonlitConverters::class)
abstract class MoonlitDatabase : RoomDatabase() {
    abstract fun dreamDao(): DreamDao
    abstract fun chatDao(): ChatDao
    abstract fun reminderDao(): ReminderDao
    abstract fun trainingDao(): TrainingDao
}

class MoonlitConverters {
    @TypeConverter
    fun fromStringList(value: List<String>?): String = value?.joinToString("\u001F").orEmpty()

    @TypeConverter
    fun toStringList(value: String?): List<String> =
        if (value.isNullOrBlank()) emptyList() else value.split("\u001F")

    @TypeConverter
    fun fromIntList(value: List<Int>?): String =
        value?.joinToString(",").orEmpty()

    @TypeConverter
    fun toIntList(value: String?): List<Int> =
        if (value.isNullOrBlank()) emptyList() else value.split(",").mapNotNull { it.toIntOrNull() }
}

internal fun Context.legacyNoop() = Unit
