package com.example.myapplication.ui.database

import androidx.room.*

@Dao
interface HistoryDao {
    @Insert
    fun insertHotel(history: HotelHistory)

    @Insert
    fun insertFlight(flight: FlightHistory)

    @Insert
    fun insertCar(car: CarHistory)

    @Query("SELECT * FROM hotel_history WHERE userId = :userId ORDER BY timestamp DESC")
    fun getHotelsForUser(userId: Long): List<HotelHistory>

    @Query("SELECT * FROM car_history WHERE userId = :userId ORDER BY timestamp DESC")
    fun getCarsForUser(userId: Long): List<CarHistory>

    @Query("SELECT * FROM flight_history WHERE userId = :userId ORDER BY timestamp DESC")
    fun getFlightsForUser(userId: Long): List<FlightHistory>

    @Query("SELECT * FROM hotel_history WHERE userId = :userId AND name = :hotelName LIMIT 1")
    fun getHotelByName(userId: Long, hotelName: String): HotelHistory?

    @Query("SELECT * FROM car_history WHERE userId = :userId AND carName = :carName " +
            "AND companyName = :companyName AND origin = :origin LIMIT 1")
    fun getCarByName(userId: Long, carName: String, companyName: String, origin: String): CarHistory?

    @Query("SELECT * FROM flight_history WHERE userId = :userId AND origin = :flightNameOrigin " +
            "AND destination = :flightNameDestination AND companyName = :companyName LIMIT 1")
    fun getFlightByName(userId: Long, flightNameOrigin: String, flightNameDestination: String, companyName: String): FlightHistory?


    @Update
    fun updateHotel(hotel: HotelHistory)

    @Update
    fun updateCar(car: CarHistory)

    @Update
    fun updateFlight(flight: FlightHistory)

    @Query("DELETE FROM hotel_history WHERE userId = :userId")
    fun deleteAllHotelHistoryForUser(userId: Long)

    @Query("DELETE FROM flight_history WHERE userId = :userId")
    fun deleteAllFlightHistoryForUser(userId: Long)

    @Query("DELETE FROM car_history WHERE userId = :userId")
    fun deleteAllCarHistoryForUser(userId: Long)

    @Transaction
    fun deleteAllHistoryForUser(userId: Long) {
        deleteAllHotelHistoryForUser(userId)
        deleteAllFlightHistoryForUser(userId)
        deleteAllCarHistoryForUser(userId)
    }
}