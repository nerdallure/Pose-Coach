package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [CustomPoseEntity::class, FavoritePoseEntity::class, CreationEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class PoseFrameDatabase : RoomDatabase() {
  abstract fun poseDao(): PoseDao

  companion object {
    @Volatile
    private var INSTANCE: PoseFrameDatabase? = null

    fun getInstance(context: Context): PoseFrameDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          PoseFrameDatabase::class.java,
          "poseframe_local.db",
        )
          .fallbackToDestructiveMigration(true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
