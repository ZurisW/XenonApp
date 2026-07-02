package com.example.myapplication.ui.hotels

import android.os.Parcel
import android.os.Parcelable

data class HotelItem(
    val name: String,
    val price: String,
    val ratingWord: String?,
    val rating: String?,
    val stars: Int,
    val image: String,
    val url: String,
    val distance: String,
    val checkin: String,
    val checkout: String,
    val timestamp: Long
) : Parcelable {
    // Metoda do zapisywania danych do Parcel
    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(name)
        parcel.writeString(price)
        parcel.writeString(ratingWord)
        parcel.writeString(rating)
        parcel.writeInt(stars)
        parcel.writeString(image)
        parcel.writeString(url)
        parcel.writeString(distance)
        parcel.writeString(checkin)
        parcel.writeString(checkout)
        parcel.writeLong(timestamp)
    }

    // Metoda do odczytywania danych z Parcel
    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<HotelItem> {
        override fun createFromParcel(parcel: Parcel): HotelItem {
            return HotelItem(parcel)
        }

        override fun newArray(size: Int): Array<HotelItem?> {
            return arrayOfNulls(size)
        }
    }

    // Konstruktor potrzebny dla Parcelable
    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString(),
        parcel.readString(),
        parcel.readInt(),
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readLong() ?: 0
    )
}
