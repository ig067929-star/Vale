package com.example.data

import kotlinx.coroutines.flow.Flow

class HighScoreRepository(private val highScoreDao: HighScoreDao) {
    val topScores: Flow<List<HighScore>> = highScoreDao.getTopScores()
    val maxHighScore: Flow<HighScore?> = highScoreDao.getHighScore()

    suspend fun insertScore(score: HighScore) {
        highScoreDao.insertScore(score)
    }

    suspend fun clearAll() {
        highScoreDao.clearAllScores()
    }
}
