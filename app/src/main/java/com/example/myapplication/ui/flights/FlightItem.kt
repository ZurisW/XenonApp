package com.example.myapplication.ui.flights

import android.os.Parcel
import android.os.Parcelable

data class FlightItem(
    val price: String,
    val origin: String,
    val destination: String,
    val companyName: String,
    val departure: String,
    val arrival: String,
    val url: String,
    val logo: String,
    val info: String,
    val duration: String,
    val timestamp: Long
) : Parcelable {
    // Metoda do zapisywania danych do Parcel
    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(price)
        parcel.writeString(origin)
        parcel.writeString(destination)
        parcel.writeString(companyName)
        parcel.writeString(departure)
        parcel.writeString(arrival)
        parcel.writeString(url)
        parcel.writeString(logo)
        parcel.writeString(info)
        parcel.writeString(duration)
        parcel.writeLong(timestamp)
    }

    // Metoda do odczytywania danych z Parcel
    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<FlightItem> {
        override fun createFromParcel(parcel: Parcel): FlightItem {
            return FlightItem(parcel)
        }

        override fun newArray(size: Int): Array<FlightItem?> {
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
        parcel.readString() ?: "",
        parcel.readLong() ?: 0
    )
}