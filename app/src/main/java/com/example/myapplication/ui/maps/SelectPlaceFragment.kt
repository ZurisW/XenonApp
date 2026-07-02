package com.example.myapplication.ui.maps

import com.example.myapplication.BuildConfig
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.Geocoder
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.myapplication.R
import com.example.myapplication.ui.cars.CarsFragment
import com.example.myapplication.ui.flights.FlightsFragment
import com.example.myapplication.ui.hotels.HotelsFragment
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.TypeFilter
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.widget.AutocompleteSupportFragment
import com.google.android.libraries.places.widget.listener.PlaceSelectionListener
import java.io.IOException
import java.text.Normalizer
import java.util.*

class SelectPlaceFragment : Fragment(), OnMapReadyCallback, GoogleMap.OnMapClickListener {

    private lateinit var googleMap: GoogleMap
    private lateinit var placesClient: PlacesClient
    private lateinit var autocompleteFragment: AutocompleteSupportFragment
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var mapFragment: SupportMapFragment

    private val LOCATION_PERMISSION_REQUEST_CODE = 1

    interface OnPlaceSelectedListener {
        fun onPlaceSelected(city: String, country: String, isToCity: Boolean, fragmentString: String)
    }

    private var onPlaceSelectedListener: OnPlaceSelectedListener? = null

    fun setOnPlaceSelectedListener(listener: OnPlaceSelectedListener) {
        onPlaceSelectedListener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_select_place, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mapFragment = childFragmentManager.findFragmentById(R.id.place_map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        Places.initialize(requireContext(), BuildConfig.MAPS_API_KEY)
        placesClient = Places.createClient(requireContext())
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext())

        autocompleteFragment =
            childFragmentManager.findFragmentById(R.id.place_autocomplete_fragment) as AutocompleteSupportFragment
        autocompleteFragment.setPlaceFields(listOf(Place.Field.ID, Place.Field.NAME, Place.Field.LAT_LNG))
        autocompleteFragment.setTypeFilter(TypeFilter.CITIES)
        autocompleteFragment.setHint("Search")

        autocompleteFragment.setOnPlaceSelectedListener(object : PlaceSelectionListener {
            override fun onPlaceSelected(place: Place) {
                handlePlaceSelection(place)
            }

            override fun onError(status: com.google.android.gms.common.api.Status) {
                Log.i("SelectPlaceFragment", "An error occurred: $status")
            }
        })

        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    isBackStackAvailable("flightsFragmentBackStack") -> {
                        requireActivity().supportFragmentManager.popBackStack("flightsFragmentBackStack", FragmentManager.POP_BACK_STACK_INCLUSIVE)
                    }
                    isBackStackAvailable("hotelsFragmentBackStack") -> {
                        requireActivity().supportFragmentManager.popBackStack("hotelsFragmentBackStack", FragmentManager.POP_BACK_STACK_INCLUSIVE)
                    }
                    isBackStackAvailable("carsFragmentBackStack") -> {
                        requireActivity().supportFragmentManager.popBackStack("carsFragmentBackStack", FragmentManager.POP_BACK_STACK_INCLUSIVE)
                    }
                }
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)

        checkLocationPermissionAndInitializeMap()
    }

    private fun handlePlaceSelection(place: Place) {

        // Pobranie szerokości i długości geograficznej
        val latitude = place.latLng?.latitude
        val longitude = place.latLng?.longitude

        if (latitude != null && longitude != null) {
            // Pobranie informacji geograficznych z Geocoder
            val geocoder = Geocoder(requireContext(), Locale.US)

            try {
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                Log.d("SelectPlaceFragment", "latitude: $latitude, longitude: $longitude")

                if (addresses != null) {
                    if (addresses.isNotEmpty()) {
                        val city = addresses[0].locality
                        val country = addresses[0].countryName

                        // Logowanie informacji o mieście i państwie
                        Log.d("SelectPlaceFragment", "City: $city, Country: $country")

//                        val targetAutoCompleteTextViewId = arguments?.getInt("targetAutoCompleteTextView", 0)
                        val isToCity = arguments?.getBoolean("isToCity", false) ?: false

                        val flightsFragment = requireActivity().supportFragmentManager.findFragmentByTag(FlightsFragment::class.java.simpleName) as? FlightsFragment

                        if (flightsFragment != null) {
                            if (isToCity) {
                                flightsFragment.setToCityText("$city, $country")
                            } else {
                                flightsFragment.setFromCityText("$city, $country")
                            }
                        }
                    }
                }
            } catch (e: IOException) {
                Log.e("SelectPlaceFragment", "Geocoder exception: ${e.message}")
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun onMapReady(googleMap: GoogleMap) {
        this.googleMap = googleMap

        if (isDarkMode()) {
            googleMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style_dark))
        } else {
            googleMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(requireContext(), R.raw.map_style_light))
        }

        googleMap.uiSettings.isMyLocationButtonEnabled = true
        googleMap.isMyLocationEnabled = true

        val locationButton =
            (mapFragment.view?.findViewById<View>("1".toInt())?.parent as View).findViewById<View>("2".toInt())
        val layoutParams = RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT
        )
        layoutParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, RelativeLayout.TRUE)
        layoutParams.addRule(RelativeLayout.ALIGN_PARENT_LEFT, RelativeLayout.TRUE)
        layoutParams.setMargins(20, 0, 0, 80)
        locationButton.layoutParams = layoutParams

        // Dodanie listenera do obsługi kliknięć na mapie
        googleMap.setOnMapClickListener(this)
    }


    override fun onMapClick(latLng: LatLng) {
        // Pobranie informacji geograficznych z Geocoder
        val geocoder = Geocoder(requireContext(), Locale.US)
        try {
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)

            if (addresses != null) {
                if (addresses.isNotEmpty()) {
                    Log.d("ŚWIRUJ ŚWINO TAŃCZ", "TO TEQUILA SUNRISE: $addresses")
                    val city = addresses[0].locality
                    val country = addresses[0].countryName

                    // Logowanie informacji o mieście i państwie
                    Log.d("SelectPlaceFragment", "City: $city, Country: $country")

                    val isToCity = arguments?.getBoolean("isToCity", false) ?: false
                    val fragmentString = arguments?.getString("fragmentString", "flights") ?: "flights"

                    // Przekazanie danych poprzez interfejs do nasłuchującego
                    if (isAdded) {
                        onPlaceSelectedListener?.onPlaceSelected(removeDiacritics(city) , removeDiacritics(country), isToCity, fragmentString)
                    }

                    if(fragmentString == "flights") {

                        // Otwarcie FlightsFragment z przekazanymi danymi
                        val flightsFragment = FlightsFragment()
                        val args = Bundle()
                        args.putString("selectedCity", city)
                        args.putString("selectedCountry", country)
                        args.putBoolean("isToCity", isToCity)
                        flightsFragment.arguments = args

                        requireActivity().supportFragmentManager.popBackStack("flightsFragmentBackStack", FragmentManager.POP_BACK_STACK_INCLUSIVE)
                    } else if (fragmentString == "cars"){
                        // Otwarcie CarsFragment z przekazanymi danymi
                        val carsFragment = CarsFragment()
                        val args = Bundle()
                        args.putString("selectedCity", city)
                        args.putString("selectedCountry", country)
                        args.putBoolean("isToCity", isToCity)
                        carsFragment.arguments = args

                        requireActivity().supportFragmentManager.popBackStack("carsFragmentBackStack", FragmentManager.POP_BACK_STACK_INCLUSIVE)
                    } else if (fragmentString == "hotels") {
                        // Otwarcie HotelsFragment z przekazanymi danymi
                        val hotelsFragment = HotelsFragment()
                        val args = Bundle()
                        args.putString("selectedCity", city)
                        args.putString("selectedCountry", country)
                        args.putBoolean("isToCity", isToCity)
                        hotelsFragment.arguments = args

                        requireActivity().supportFragmentManager.popBackStack("hotelsFragmentBackStack", FragmentManager.POP_BACK_STACK_INCLUSIVE)
                    }
                }
            }
        } catch (e: IOException) {
            Log.e("SelectPlaceFragment", "Geocoder exception: ${e.message}")
        }
    }


    private fun checkLocationPermissionAndInitializeMap() {
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            initializeMap()
        } else {
            requestLocationPermission()
        }
    }

    @SuppressLint("MissingPermission")
    private fun initializeMap() {
        // Initialize map if permission is granted
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val userLatLng = LatLng(location.latitude, location.longitude)
                val cameraPosition = CameraPosition.Builder()
                    .target(userLatLng)
                    .zoom(10f)
                    .build()
                googleMap.moveCamera(CameraUpdateFactory.newCameraPosition(cameraPosition))
            }
        }
    }

    private fun requestLocationPermission() {
        requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initializeMap()
            } else {
                // Handle the case when permission is denied
                Toast.makeText(requireContext(), "Location permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun removeDiacritics(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        return normalized.replace("\\p{Mn}+".toRegex(), "")
            .replace("Æ", "AE")
            .replace("Ð", "D")
            .replace("Ø", "O")
            .replace("Ĳ", "IJ")
            .replace("ĳ", "ij")
            .replace("ĸ", "k")
            .replace("Ŀ", "L")
            .replace("ŀ", "l")
            .replace("Ł", "L")
            .replace("ł", "l")
            .replace("Ŋ", "N")
            .replace("ŋ", "n")
            .replace("Œ", "OE")
            .replace("œ", "oe")
            .replace("Ŧ", "T")
            .replace("ŧ", "t")
    }

    private fun isBackStackAvailable(backStackName: String): Boolean {
        val backStackCount = requireActivity().supportFragmentManager.backStackEntryCount
        for (i in 0 until backStackCount) {
            if (backStackName == requireActivity().supportFragmentManager.getBackStackEntryAt(i).name) {
                return true
            }
        }
        return false
    }

    // Themes
    private fun isDarkMode(): Boolean {
        val currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return currentNightMode == Configuration.UI_MODE_NIGHT_YES
    }
}
