package com.example.myapplication

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.ContentValues.TAG
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.*
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.ui.maps.GetNearbyPlaces
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.model.TypeFilter
import com.google.android.libraries.places.api.net.*
import com.google.android.libraries.places.widget.AutocompleteSupportFragment
import com.google.android.libraries.places.widget.listener.PlaceSelectionListener
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private const val PROX_RAD = 30000

class MapsActivity : AppCompatActivity(), OnMapReadyCallback, GoogleMap.OnMarkerDragListener {

    private lateinit var map: GoogleMap
    private lateinit var placesClient: PlacesClient
    private lateinit var autocompleteFragment: AutocompleteSupportFragment

    private lateinit var btnHospitals: ImageButton
    private lateinit var btnRestaurants: ImageButton
    private lateinit var btnLandmarks: ImageButton
    private lateinit var btnShops: ImageButton

    private var sLatitude = 0.0
    private var sLongitude = 0.0

    private val PERMISSIONS_REQUEST_LOCATION = 123
    private val selectedPlaces = mutableListOf<Place>()
    private var selectedButton: ImageButton? = null
    private val markerList = mutableListOf<Marker>()

    @SuppressLint("MissingPermission")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_maps)
        val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        btnHospitals = findViewById(R.id.btnHospitals)
        btnRestaurants = findViewById(R.id.btnRestaurants)
        btnLandmarks = findViewById(R.id.btnLandmarks)
        btnShops = findViewById(R.id.btnShops)

        // Initialize Places API
        Places.initialize(applicationContext, BuildConfig.MAPS_API_KEY)
        placesClient = Places.createClient(this)

//        getNearbyPlaces = GetNearbyPlaces()

        autocompleteFragment =
            supportFragmentManager.findFragmentById(R.id.autocomplete_fragment) as AutocompleteSupportFragment
        autocompleteFragment.setPlaceFields(
            listOf(
                Place.Field.ID,
                Place.Field.NAME,
                Place.Field.LAT_LNG
            )
        )
        autocompleteFragment.setTypeFilter(TypeFilter.ESTABLISHMENT)
        autocompleteFragment.setHint("Search")

        btnHospitals.setOnClickListener {
            toggleButton(btnHospitals,"hospital", "Searching for nearby hospitals")
        }

        btnRestaurants.setOnClickListener {
            toggleButton(btnRestaurants,"restaurant", "Searching for nearby restaurants")
        }

        btnLandmarks.setOnClickListener {
            toggleButton(btnLandmarks,"tourist_attraction", "Searching for nearby landmarks")
        }

        btnShops.setOnClickListener {
            toggleButton(btnShops,"supermarket", "Searching for nearby shops")
        }

        // Get the user's current location and use it as the center of the search area
        val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val criteria = Criteria()
        val provider = locationManager.getBestProvider(criteria, false)
        if (hasLocationPermission()) {
            val location = locationManager.getLastKnownLocation(provider!!)
            if (location != null) {
                val center = LatLng(location.latitude, location.longitude)

                sLatitude = location.latitude
                sLongitude = location.longitude

                // Calculate the north-east and south-west corners of the rectangular bounds
                val distanceFromCenter = 1000.0 // meters
                val latLngDelta =
                    distanceFromCenter / 111000.0 // 1 degree of latitude = 111 kilometers
                val northEast =
                    LatLng(center.latitude + latLngDelta, center.longitude + latLngDelta)
                val southWest =
                    LatLng(center.latitude - latLngDelta, center.longitude - latLngDelta)

                // Create the rectangular bounds object
                val bounds = RectangularBounds.newInstance(southWest, northEast)

                autocompleteFragment.setLocationBias(bounds)

                // Call findAutocompletePredictions() to get a list of predictions near the user's current location
                val request = FindAutocompletePredictionsRequest.builder()
                    .setLocationRestriction(bounds)
                    .setTypeFilter(TypeFilter.ESTABLISHMENT)
                    .build()
                placesClient.findAutocompletePredictions(request)
                    .addOnSuccessListener { response: FindAutocompletePredictionsResponse ->
                        val predictions = response.autocompletePredictions
                        Log.i(TAG, "Autocomplete predictions: $predictions")
                    }
                    .addOnFailureListener { exception: Exception ->
                        if (exception is ApiException) {
                            Log.e(
                                TAG,
                                "Autocomplete prediction request failed: ${exception.statusCode}"
                            )
                        }
                    }
            }
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION),
                PERMISSIONS_REQUEST_LOCATION
            )
        }

        // Set up a PlaceSelectionListener to handle the response
        autocompleteFragment.setOnPlaceSelectedListener(object : PlaceSelectionListener {
            override fun onPlaceSelected(place: Place) {
                val cameraPosition = CameraPosition.Builder()
                    .target(place.latLng!!)
                    .zoom(15f)
                    .build()
                map.moveCamera(CameraUpdateFactory.newCameraPosition(cameraPosition))
                val marker = map.addMarker(
                    MarkerOptions().position(place.latLng!!).title(place.name).draggable(true)
                )
                markerList.add(marker!!)
                Log.i(TAG, "Place: ${place.name}, ${place.id}")
            }

            override fun onError(status: Status) {
                Log.i(TAG, "An error occurred: $status")
            }
        })
    }

    @SuppressLint("MissingPermission")
    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap

        if (isDarkMode()) {
            map.setMapStyle(MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style_dark))
            setViewDrawable(btnHospitals, R.drawable.ic_hospital_white)
            setViewDrawable(btnRestaurants, R.drawable.ic_restaurant_white)
            setViewDrawable(btnLandmarks, R.drawable.ic_landmark_white)
            setViewDrawable(btnShops, R.drawable.ic_supermarket_white)
        } else {
            map.setMapStyle(MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style_light))
            setViewDrawable(btnHospitals, R.drawable.ic_hospital)
            setViewDrawable(btnRestaurants, R.drawable.ic_restaurant)
            setViewDrawable(btnLandmarks, R.drawable.ic_landmark)
            setViewDrawable(btnShops, R.drawable.ic_supermarket)
        }

        map.setOnMarkerDragListener(this)

        if (hasLocationPermission()) {
            map.isMyLocationEnabled = true
            map.uiSettings.isCompassEnabled = false

            // Change te location of "My Location" button to bottom-left
            val mapView = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
            val locationButton =
                (mapView.view?.findViewById<View>("1".toInt())?.parent as View).findViewById<View>("2".toInt())
            val layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
            )
            layoutParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, RelativeLayout.TRUE)
            layoutParams.addRule(RelativeLayout.ALIGN_PARENT_LEFT, RelativeLayout.TRUE)
            layoutParams.setMargins(20, 0, 0, 80)
            locationButton.layoutParams = layoutParams
            map.uiSettings.isMyLocationButtonEnabled = true

            val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val provider = locationManager.getBestProvider(Criteria(), true)
            val location = provider?.let { locationManager.getLastKnownLocation(it) }

            if (location != null) {
                val latLng = LatLng(location.latitude, location.longitude)
                sLatitude = location.latitude
                sLongitude = location.longitude
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
                Toast.makeText(this, "Showing current location.", Toast.LENGTH_LONG).show()
            } else {
                showDefaultLocation()
                Toast.makeText(this, "No GPS enabled. Showing default location.", Toast.LENGTH_LONG)
                    .show()
            }

            map.setOnMapClickListener { point ->
                map.clear() // remove any existing markers
                markerList.clear()

                // search for a POI near the clicked location
                val radius = 50 // in meters
                val placeFields = listOf(Place.Field.NAME, Place.Field.LAT_LNG)
                val request = FindCurrentPlaceRequest.newInstance(placeFields)
                val placesClient = Places.createClient(this)
                val location = Location("")
                location.latitude = point.latitude
                location.longitude = point.longitude
                val task = placesClient.findCurrentPlace(request)

                task.addOnSuccessListener { response ->
                    val places = response.placeLikelihoods.filter {
                        val poiLocation = Location("")
                        poiLocation.latitude = it.place.latLng?.latitude ?: 0.0
                        poiLocation.longitude = it.place.latLng?.longitude ?: 0.0
                        val distance = location.distanceTo(poiLocation)
                        distance * distance <= radius * radius
                    }
                    if (places.isNotEmpty()) {
                        // add a marker on top of the nearest POI
                        val nearestPlace = places.minByOrNull {
                            val poiLocation = Location("")
                            poiLocation.latitude = it.place.latLng?.latitude ?: 0.0
                            poiLocation.longitude = it.place.latLng?.longitude ?: 0.0
                            location.distanceTo(poiLocation)
                        }?.place
                        val nearestPlaceLatLng = nearestPlace?.latLng
                        val nearestPlaceMarkerOptions = nearestPlaceLatLng?.let {
                            MarkerOptions().position(it).title(nearestPlace.name).draggable(true)
                        }
                        if (nearestPlaceMarkerOptions != null) {
                            val marker = map.addMarker(nearestPlaceMarkerOptions)
                            markerList.add(marker!!)
                        }
                    } else {
                        // add a marker at the clicked location
                        val markerOptions =
                            MarkerOptions().position(point).title("Clicked location")
                                .draggable(true)
                        val marker = map.addMarker(markerOptions)
                        markerList.add(marker!!)
                    }
                }

                task.addOnFailureListener { exception ->
                    exception.printStackTrace()
                }
            }
        } else {
            requestLocationPermission()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSIONS_REQUEST_LOCATION) {
            if (hasLocationPermission()) {
                onMapReady(map)
            } else {
                showDefaultLocation()
                Toast.makeText(
                    this,
                    "Didn't get the user permissions. Showing default location.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        return (ContextCompat.checkSelfPermission(
            this,
            ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(
            this,
            ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED)
    }

    private fun requestLocationPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION),
            PERMISSIONS_REQUEST_LOCATION
        )
    }

    private fun toggleButton(button: ImageButton, placeType: String, toastMessage: String) {
        if (button == selectedButton) {
            // Button is already selected, clear markers and deselect
            clearMarkers()
            selectedButton?.elevation = 0f
            selectedButton?.background = null
            selectedButton = null
        } else {
            clearMarkers()

            selectedButton?.let {
                it.isSelected = false
                applyButtonStyle(it)
            }

            selectedButton = button
            selectedButton?.isSelected = true
            applyButtonStyle(selectedButton)
            searchNearbyPlaces(placeType, toastMessage)
        }
    }
    private fun applyButtonStyle(button: ImageButton?) {
        button?.let {
            if (it.isSelected) {
                it.elevation = 2f
                it.setBackgroundResource(R.drawable.selected_btn)
            } else {
                // Reset elevation and background when the button is not selected
                it.elevation = 0f
                it.background = null
            }
        }
    }

    private fun clearMarkers() {
        map.clear()
    }

    private fun showDefaultLocation() {
        val rzeszow = LatLng(50.04, 21.9992)
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(rzeszow, 15f))
        val marker = map.addMarker(
            MarkerOptions().position(rzeszow).title("Default location: Rzeszów, Poland")
                .draggable(true)
        )
        markerList.add(marker!!)
    }

    override fun onMarkerDragStart(marker: Marker) {
        markerList.remove(marker)
        marker.remove()
    }

    override fun onMarkerDragEnd(marker: Marker) {
        // Handle marker drag end
    }

    override fun onMarkerDrag(marker: Marker) {
        // Handle marker drag
    }

    // Searching for places
    private fun getUrl(latitude: Double, longitude: Double, nearbyPlace: String): String {
        val googleURL = StringBuilder("https://maps.googleapis.com/maps/api/place/nearbysearch/json?")
        googleURL.append("location=$latitude,$longitude")
        googleURL.append("&radius=$PROX_RAD")
        googleURL.append("&type=$nearbyPlace")
        googleURL.append("&sensor=true")
        googleURL.append("&key=${BuildConfig.MAPS_API_KEY}")

        Log.d("GoogleMapsActivity", "url = $googleURL")

        return googleURL.toString()
    }

//    override fun onDestroy() {
//        super.onDestroy()
//        getNearbyPlaces.cancel(true)
//    }

    // Searching for places
    private fun searchNearbyPlaces(placeType: String, toastMessage: String) {
        map.clear()
        val url = getUrl(sLatitude, sLongitude, placeType)

        val getNearbyPlaces = GetNearbyPlaces(placeType)

        val transferData = arrayOf<Any>(map, url)
        getNearbyPlaces.execute(*transferData)

        Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show()
    }

    private fun getSingleNearbyPlace(googlePlaceJSON: JSONObject): HashMap<String, String> {
        val googlePlaceMap = HashMap<String, String>()
        var nameOfPlace = "-NA-"
        var vicinity = "-NA-"
        var latitude = ""
        var longitude = ""
        var reference = ""

        try {
            if (!googlePlaceJSON.isNull("name")) {
                nameOfPlace = googlePlaceJSON.getString("name")
            }
            if (!googlePlaceJSON.isNull("vicinity")) {
                vicinity = googlePlaceJSON.getString("vicinity")
            }
            latitude =
                googlePlaceJSON.getJSONObject("geometry").getJSONObject("location").getString("lat")
            longitude =
                googlePlaceJSON.getJSONObject("geometry").getJSONObject("location").getString("lng")
            reference = googlePlaceJSON.getString("reference")

            googlePlaceMap["place_name"] = nameOfPlace
            googlePlaceMap["vicinity"] = vicinity
            googlePlaceMap["lat"] = latitude
            googlePlaceMap["lng"] = longitude
            googlePlaceMap["reference"] = reference

        } catch (e: JSONException) {
            e.printStackTrace()
        }
        return googlePlaceMap
    }

    fun getAllNearbyPlaces(jsonArray: JSONArray): List<HashMap<String, String>> {
        val counter = jsonArray.length()
        val nearbyPlacesList = ArrayList<HashMap<String, String>>()
        var nearbyPlaceMap: HashMap<String, String>?
        for (i in 0 until counter) {
            try {
                nearbyPlaceMap = getSingleNearbyPlace(jsonArray[i] as JSONObject)
            } catch (e: JSONException) {
                e.printStackTrace()
                continue
            }
            nearbyPlacesList.add(nearbyPlaceMap)
        }
        return nearbyPlacesList
    }

    fun parse(jsonData: String): List<HashMap<String, String>> {
        var jsonArray: JSONArray? = null
        val jsonObject: JSONObject

        try {
            jsonObject = JSONObject(jsonData)
            jsonArray = jsonObject.getJSONArray("results")
        } catch (e: JSONException) {
            e.printStackTrace()
        }
        return getAllNearbyPlaces(jsonArray!!)
    }

    // Themes
    private fun isDarkMode(): Boolean {
        val currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return currentNightMode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun setViewDrawable(view: View, iconResId: Int) {
        when (view) {
            is EditText -> {
                // Ustawienie ikony w przypadku EditText
                view.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    ContextCompat.getDrawable(this, iconResId),
                    null, null, null
                )
            }
            is ImageView -> {
                // Ustawienie ikony w przypadku ImageView
                view.setImageResource(iconResId)
            }
            else -> {
                // Obsługa innych typów widoków (opcjonalnie)
                // Dla innych typów widoków możesz dostosować kod według potrzeb
            }
        }

        // Oznaczenie, że ikona została ustawiona
        view.tag = true
    }
}
