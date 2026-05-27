package com.example.data

import kotlinx.coroutines.flow.Flow

class GameRepository(private val gameDao: GameDao) {
    fun getSaveState(id: Int): Flow<SaveState?> = gameDao.getSaveState(id)

    suspend fun getSaveStateSingle(id: Int): SaveState? = gameDao.getSaveStateSingle(id)

    suspend fun save(state: SaveState) {
        gameDao.insertSaveState(state)
    }
}
