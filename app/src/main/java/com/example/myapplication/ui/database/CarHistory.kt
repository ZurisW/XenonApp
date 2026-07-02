package com.example.myapplication.ui.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "car_history")
data class CarHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,
    var carName: String,
    var seatNumber: String,
    var carImg: String,
    var price: String,
    var origin: String,
    var destination: String,
    var companyName: String,
    var dplnk: String,
    var stars: String,
    var timestamp: Long
)