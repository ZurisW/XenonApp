package com.example.myapplication.ui.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flight_history")
data class FlightHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,
    var price: String,
    var origin: String,
    var destination: String,
    var companyName: String,
    var departure: String,
    var arrival: String,
    var url: String,
    var logo: String,
    var info: String,
    var duration: String,
    var timestamp: Long
)