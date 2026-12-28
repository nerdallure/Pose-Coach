package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_poses")
data class CustomPoseEntity(
  @PrimaryKey val id: String,
  val title: String,
  val filePath: String,
  val sourceUrl: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorite_poses")
data class FavoritePoseEntity(
  @PrimaryKey val poseId: String,
  val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "creations")
data class CreationEntity(
  @PrimaryKey val id: String,
  val title: String,
  val type: String,
  val filePath: String,
  val createdAt: Long = System.currentTimeMillis(),
)
