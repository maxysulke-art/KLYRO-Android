package com.example.bulk.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class BulkDownloadConverters {
  @TypeConverter
  fun formatFromStorage(value: String): BulkDownloadFormat = BulkDownloadFormat.valueOf(value)

  @TypeConverter
  fun formatToStorage(value: BulkDownloadFormat): String = value.name

  @TypeConverter
  fun statusFromStorage(value: String): BulkDownloadStatus = BulkDownloadStatus.valueOf(value)

  @TypeConverter
  fun statusToStorage(value: BulkDownloadStatus): String = value.name
}

@Database(
  entities = [BulkDownloadItem::class],
  version = 1,
  exportSchema = false,
)
@TypeConverters(BulkDownloadConverters::class)
abstract class BulkDownloadDatabase : RoomDatabase() {
  abstract fun bulkDownloadDao(): BulkDownloadDao

  companion object {
    @Volatile
    private var INSTANCE: BulkDownloadDatabase? = null

    fun getInstance(context: Context): BulkDownloadDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          BulkDownloadDatabase::class.java,
          DATABASE_NAME,
        ).build().also { INSTANCE = it }
      }

    private const val DATABASE_NAME = "klyro_bulk_downloads.db"
  }
}
