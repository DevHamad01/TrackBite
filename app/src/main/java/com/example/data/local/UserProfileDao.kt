package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

@Dao
abstract class UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    abstract fun getUserProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    abstract suspend fun getOnce(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertIfMissing(profile: UserProfile)

    @Update
    abstract suspend fun updateProfile(profile: UserProfile)

    /** Reads and writes in one transaction, so two quick changes cannot undo each other. */
    @Transaction
    open suspend fun modify(change: (UserProfile) -> UserProfile) {
        insertIfMissing(UserProfile())
        updateProfile(change(getOnce()!!))
    }

    @Query("DELETE FROM user_profile")
    abstract suspend fun deleteProfile()
}
