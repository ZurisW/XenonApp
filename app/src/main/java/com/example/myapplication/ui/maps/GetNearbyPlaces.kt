package com.example.myapplication.ui.maps

import android.os.AsyncTask
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.example.myapplication.MapsActivity
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.MalformedURLException
import java.net.URL
import java.util.HashMap

class GetNearbyPlaces(private val placeType: String) : AsyncTask<Any, String, String>() {

    private var googleplaceData: String? = null
    private var url: String? = null
    private lateinit var map: GoogleMap

    override fun doInBackground(vararg objects: Any): String? {
        map = objects[0] as GoogleMap
        url = objects[1] as String

        try {
            googleplaceData = readTheUrl(url!!)
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return googleplaceData
    }

    override fun onPostExecute(s: String?) {
        var nearByPlacesList: List<HashMap<String, String>>? = null

        val dataParser = MapsActivity()
        nearByPlacesList = s?.let { dataParser.parse(it) }

        displayNearbyPlaces(nearByPlacesList, placeType)
    }

    private fun displayNearbyPlaces(nearByPlacesList: List<HashMap<String, String>>?, placeType: String) {
        for (i in nearByPlacesList!!.indices) {
            val markerOptions = MarkerOptions()
            val googleNearbyPlace = nearByPlacesList[i]

            val nameOfPlace = googleNearbyPlace["place_name"]
            val vicinity = googleNearbyPlace["vicinity"]
            val lat = java.lang.Double.parseDouble(googleNearbyPlace["lat"])
            val lng = java.lang.Double.parseDouble(googleNearbyPlace["lng"])

            val latLng = LatLng(lat, lng)
            markerOptions.position(latLng)
            markerOptions.title("$nameOfPlace: $vicinity")
            when (placeType) {
                "hospital" -> markerOptions.icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                "restaurant" -> markerOptions.icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_CYAN))
                "tourist_attraction" -> markerOptions.icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                "supermarket" -> markerOptions.icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE))
                else -> markerOptions.icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
            }
            map.addMarker(markerOptions)
            map.animateCamera(CameraUpdateFactory.zoomTo(10f))
        }
    }

    @Throws(IOException::class)
    fun readTheUrl(placeUrl: String): String {
        var data = ""
        var inputStream: InputStream? = null
        var httpURLConnection: HttpURLConnection? = null

        var url: URL? = null
        try {
            url = URL(placeUrl)
            httpURLConnection = url.openConnection() as HttpURLConnection
            httpURLConnection.connect()
            inputStream = httpURLConnection.inputStream
            val bufferedReader = BufferedReader(InputStreamReader(inputStream))
            val stringBuffer = StringBuffer()

            var line: String?

            while (bufferedReader.readLine().also { line = it } != null) {
                stringBuffer.append(line)
            }

            data = stringBuffer.toString()
            bufferedReader.close()

        } catch (e: MalformedURLException) {
            e.printStackTrace()
        } catch (e: IOException) {
            e.printStackTrace()
        } finally {
            inputStream?.close()
            httpURLConnection?.disconnect()
        }
        return data
    }
}