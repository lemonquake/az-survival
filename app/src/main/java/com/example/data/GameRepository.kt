package com.example.data

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepository @Inject constructor(private val gameDao: GameDao) {
    fun getSaveState(id: Int): Flow<SaveState?> = gameDao.getSaveState(id)

    suspend fun getSaveStateSingle(id: Int): SaveState? = gameDao.getSaveStateSingle(id)

    suspend fun save(state: SaveState) {
        gameDao.insertSaveState(state)
    }
}
