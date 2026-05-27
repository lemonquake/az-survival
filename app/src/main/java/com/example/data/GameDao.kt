package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM save_state WHERE id = :id LIMIT 1")
    fun getSaveState(id: Int): Flow<SaveState?>

    @Query("SELECT * FROM save_state WHERE id = :id LIMIT 1")
    suspend fun getSaveStateSingle(id: Int): SaveState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaveState(saveState: SaveState)

    @Update
    suspend fun updateSaveState(saveState: SaveState)
}
