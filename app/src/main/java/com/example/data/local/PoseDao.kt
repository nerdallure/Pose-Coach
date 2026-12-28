package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PoseDao {
  @Query("SELECT * FROM custom_poses ORDER BY createdAt DESC")
  fun observeCustomPoses(): Flow<List<CustomPoseEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCustomPose(pose: CustomPoseEntity)

  @Query("DELETE FROM custom_poses WHERE id = :poseId")
  suspend fun deleteCustomPoseById(poseId: String)

  @Query("SELECT * FROM favorite_poses ORDER BY addedAt DESC")
  fun observeFavorites(): Flow<List<FavoritePoseEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFavorite(favorite: FavoritePoseEntity)

  @Query("DELETE FROM favorite_poses WHERE poseId = :poseId")
  suspend fun deleteFavorite(poseId: String)

  @Query("SELECT EXISTS(SELECT 1 FROM favorite_poses WHERE poseId = :poseId)")
  suspend fun isFavorite(poseId: String): Boolean

  @Query("SELECT * FROM creations ORDER BY createdAt DESC")
  fun observeCreations(): Flow<List<CreationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCreation(creation: CreationEntity)

  @Query("DELETE FROM creations WHERE id = :creationId")
  suspend fun deleteCreationById(creationId: String)
}
