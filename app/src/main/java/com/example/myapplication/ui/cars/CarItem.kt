package com.example.myapplication.ui.cars

import android.os.Parcel
import android.os.Parcelable

data class CarItem(
    val carName: String,
    val seatNumber: String,
    val carImg: String,
    val price: String,
    val origin: String,
    val destination: String,
    val companyName: String,
    val dplnk: String,
    val stars: String,
    val timestamp: Long
) : Parcelable {
    // Metoda do zapisywania danych do Parcel
    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(carName)
        parcel.writeString(seatNumber)
        parcel.writeString(carImg)
        parcel.writeString(price)
        parcel.writeString(origin)
        parcel.writeString(destination)
        parcel.writeString(companyName)
        parcel.writeString(dplnk)
        parcel.writeString(stars)
        parcel.writeLong(timestamp)
    }

    // Metoda do odczytywania danych z Parcel
    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<CarItem> {
        override fun createFromParcel(parcel: Parcel): CarItem {
            return CarItem(parcel)
        }

        override fun newArray(size: Int): Array<CarItem?> {
            return arrayOfNulls(size)
        }
    }

    // Konstruktor potrzebny dla Parcelable
    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readLong() ?: 0
    )
}
