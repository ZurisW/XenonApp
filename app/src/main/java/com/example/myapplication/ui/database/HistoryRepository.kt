package com.example.myapplication.ui.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HistoryRepository(private val historyDao: HistoryDao) {

    suspend fun getHotelByName(userId: Long, hotelName: String): HotelHistory? {
        return withContext(Dispatchers.IO) {
            historyDao.getHotelByName(userId, hotelName)
        }
    }

    suspend fun getHotelHistoryForUser(userId: Long): List<HotelHistory> {
        return withContext(Dispatchers.IO) {
            historyDao.getHotelsForUser(userId)
        }
    }


    suspend fun getFlightHistoryForUser(userId: Long): List<FlightHistory> {
        return withContext(Dispatchers.IO) {
            historyDao.getFlightsForUser(userId)
        }
    }


    suspend fun getCarHistoryForUser(userId: Long): List<CarHistory> {
        return withContext(Dispatchers.IO) {
            historyDao.getCarsForUser(userId)
        }
    }

    suspend fun deleteAllHistoryForUser(userId: Long) {
        return withContext(Dispatchers.IO) {
            historyDao.deleteAllHistoryForUser(userId)
        }
    }
}