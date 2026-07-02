package com.example.myapplication.ui.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hotel_history")
data class HotelHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,
    var name: String,
    var price: String,
    var ratingWord: String?,
    var rating: String?,
    var stars: Int,
    var image: String,
    var url: String,
    var distance: String,
    var checkin: String,
    var checkout: String,
    var timestamp: Long
)