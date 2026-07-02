package com.example.myapplication.ui.cars

import com.example.myapplication.BuildConfig
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.ui.maps.SelectPlaceFragment
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.TypeFilter
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsResponse
import kotlinx.coroutines.*
import okhttp3.*
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlin.math.roundToInt

private var pickUpDate: String = ""
private var pickUpTime: String = ""

private const val MAX_CARS = 5

class CarsFragment : Fragment(), SelectPlaceFragment.OnPlaceSelectedListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var carListAdapter: CarListAdapter
    private lateinit var carsList: MutableList<CarItem>
    private lateinit var fromLocationEditText: AutoCompleteTextView
    private lateinit var toLocationEditText: AutoCompleteTextView
    private lateinit var loadingContainer: RelativeLayout
    private lateinit var searchCarsButton: Button
    private lateinit var pickUpDateEditText: EditText

    private var bookAll = false
    private var destCity: String? = ""
    private var arrDate: String? = ""

    private var pickUpLocation: String = ""
    private var dropOffLocation: String = ""
    private var pickUpEntityId: String = ""
    private var dropOffEntityId: String = ""
    private var retryCount = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_cars, container, false)

        fromLocationEditText = view.findViewById(R.id.fromLocationEditText)
        toLocationEditText = view.findViewById(R.id.toLocationEditText)
        val pickUpTimeEditText: EditText = view.findViewById(R.id.pickUpTimeEditText)
        pickUpDateEditText = view.findViewById(R.id.pickUpDateEditText)
        loadingContainer = view.findViewById(R.id.loadingContainerCar)
        val gpsTo = view.findViewById<ImageView>(R.id.gpsTo)
        val gpsFrom = view.findViewById<ImageView>(R.id.gpsFrom)

        val calendarDrawableResId = if (isDarkMode()) R.drawable.ic_calendar_white else R.drawable.ic_calendar
        val clockDrawableResId = if (isDarkMode()) R.drawable.ic_clock_white else R.drawable.ic_clock
        val gpsDrawableResId = if (isDarkMode()) R.drawable.ic_gps_white else R.drawable.ic_gps


        setViewDrawable(pickUpDateEditText, calendarDrawableResId)
        setViewDrawable(pickUpTimeEditText, clockDrawableResId)
        setViewDrawable(gpsFrom, gpsDrawableResId)
        setViewDrawable(gpsTo, gpsDrawableResId)

        // Initialize Places API
        Places.initialize(requireContext(), BuildConfig.MAPS_API_KEY, Locale.US)

//        checkServer()

        updateData()

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            mutableListOf<String>()
        )

        fromLocationEditText.setAdapter(adapter)
        toLocationEditText.setAdapter(adapter)

        fromLocationEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                getCitySuggestions(s.toString(), adapter)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        toLocationEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                getCitySuggestions(s.toString(), adapter)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        view.findViewById<ImageView>(R.id.gpsTo).setOnClickListener {
            openPlacePicker(toLocationEditText, true, "cars")
        }

        // Kliknięcie na ikonę GPS dla fromCityEditText
        view.findViewById<ImageView>(R.id.gpsFrom).setOnClickListener {
            openPlacePicker(fromLocationEditText, false, "cars")
        }

        // DatePicker
        pickUpDateEditText.setOnClickListener {
            showDatePickerDialog(pickUpDateEditText)
        }

        pickUpTimeEditText.setOnClickListener {
            showTimePickerDialog(pickUpTimeEditText)
        }

        carsList = mutableListOf()
        carListAdapter = CarListAdapter(carsList,
            carItemClickListener = object : CarListAdapter.CarItemClickListener {
                override fun onCarItemClick(carItem: CarItem) {
                    val fragment = CarDetailsFragment()
                    val bundle = Bundle()
                    bundle.putParcelable("carItem", carItem)
                    bundle.putBoolean("bookAll", bookAll)
                    fragment.arguments = bundle

                    val transaction = requireActivity().supportFragmentManager.beginTransaction()
                    transaction.add(R.id.cars_container, fragment)
                    transaction.addToBackStack("carsFragmentBackStack")
                    transaction.commit()
                }
            }
        )

        recyclerView = view.findViewById(R.id.carRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = carListAdapter

        searchCarsButton = view.findViewById<Button>(R.id.searchCars)

        searchCarsButton.setOnClickListener {
            carsList.clear()
            retryCount = 0
            setCitiesIATA()
        }

        return view
    }

    private fun openPlacePicker(autoCompleteTextView: AutoCompleteTextView, isToCity: Boolean, fragmentString: String) {
        val selectPlaceFragment = SelectPlaceFragment()
        selectPlaceFragment.setOnPlaceSelectedListener(this)  // Ustawienie obiektu nasłuchującego
        val bundle = Bundle()
        bundle.putInt("targetAutoCompleteTextView", autoCompleteTextView.id)
        bundle.putBoolean("isToCity", isToCity)
        bundle.putString("fragmentString", fragmentString)
        selectPlaceFragment.arguments = bundle

        val transaction = requireActivity().supportFragmentManager.beginTransaction()
        transaction.replace(R.id.select_place_container, selectPlaceFragment)
        transaction.addToBackStack("carsFragmentBackStack")
        transaction.commit()
    }

    private suspend fun fetchDataWithRetry(request: Request, retryCount: Int = 0) {
        try {
            val client = OkHttpClient().newBuilder()
                .readTimeout(35, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()

            withContext(Dispatchers.IO) {
                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    val responseData = response.body?.string()
                    if (responseData != null) {
                        Log.d("FlightsFragment", "Response: $responseData")
                        val jsonResponse = JSONObject(responseData)
                        val status = jsonResponse.getBoolean("status")
                        if (status) {
                            parseCarData(jsonResponse)
                        } else {
                            if (retryCount < 2) {
                                Log.e("INCOMPLETE:", "")
                                delay(5000) // Wait for 5 seconds before retrying
                                fetchDataWithRetry(
                                    request,
                                    retryCount + 1
                                ) // Retry with the same request
                            } else {
                                Log.e("INCOMPLETE:", "Retry count exceeded")
                                showToastOnUIThread("Couldn't fetch data, please try again later")
                                showLoadingIndicatorOnUIThread(false)
                                return@withContext
                            }
                        }
                    } else {
                        Log.e("EMPTY:", " ")
                        showToastOnUIThread("Couldn't fetch data, please try again later")
                        showLoadingIndicatorOnUIThread(false)
                        return@withContext
                    }
                    response.body?.close()
                } else {
                    if (retryCount < 2) {
                        Log.e("UNSUCCESSFUL:", " ")
                        delay(5000) // Wait for 5 seconds before retrying
                        fetchDataWithRetry(request, retryCount + 1) // Retry with the same request
                    } else {
                        Log.e("UNSUCCESSFUL:", "Retry count exceeded")
                        showToastOnUIThread("Couldn't fetch data, please try again later")
                        showLoadingIndicatorOnUIThread(false)
                        return@withContext
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("ERROR:", "${e.message}")
            showToastOnUIThread("Couldn't fetch data, please try again later")
            showLoadingIndicatorOnUIThread(false)
            return
        }
    }

    private fun fetchData() {
        var url = ""

        val stringBuilder: StringBuilder

        if (dropOffEntityId.isNotEmpty()) {
            stringBuilder =
                StringBuilder("https://sky-scrapper.p.rapidapi.com/api/v1/cars/searchCars?pickUpEntityId=$pickUpEntityId&pickUpDate=$pickUpDate&pickUpTime=$pickUpTime&dropOffEntityId=$dropOffEntityId")
        } else {
            stringBuilder =
                StringBuilder("https://sky-scrapper.p.rapidapi.com/api/v1/cars/searchCars?pickUpEntityId=$pickUpEntityId&pickUpDate=$pickUpDate&pickUpTime=$pickUpTime")
        }

        stringBuilder.append("&currency=EUR")
        url = stringBuilder.toString()

        Log.d("Request:", "$url")

        val request = Request.Builder()
            .url(url)
            .get()
//            .addHeader("X-RapidAPI-Key", "ab18a84582mshfb4ef6c2946c54ap1141b4jsn8d0149ab58a1")
            .addHeader("X-RapidAPI-Key", "ab18a84582mshfb4ef6c2946c54ap1141b4jsn8d0149ab58a1")
            .addHeader("X-RapidAPI-Host", "sky-scrapper.p.rapidapi.com")
            .build()

        GlobalScope.launch {
            fetchDataWithRetry(request)
        }
    }

    private fun parseCarData(response: JSONObject) {
        try {
            val status = response.getBoolean("status")

            if (!status) {
                println("Search is still in progress.")
                return
            }

            val data = response.getJSONObject("data")
            val quotesArray = data.getJSONArray("quotes")

            if (quotesArray.length() == 0) {
                println("No cars found.")
                showLoadingIndicatorOnUIThread(false)
                showToastOnUIThread("No car rentals found!")
                return
            }

            val counter = min(quotesArray.length(), MAX_CARS)

            for (i in 0 until counter) {
                val quoteObject = quotesArray.getJSONObject(i)

                // quotes
                val carName = quoteObject.getString("car_name")

                val group = quoteObject.getString("group")
                val price = quoteObject.getDouble("price").roundToInt().toString()
                val dplnk = "http://skyscanner.com"+quoteObject.getString("dplnk")
                val stars =
                    quoteObject.getJSONObject("vndr_rating").getString("overall_rating")
                val companyName = quoteObject.getString("vndr") ?: "No data"
                val timestamp = 0L

                val origin = pickUpLocation
                val destination = dropOffLocation

                // groups
                val groupObject = data.getJSONObject("groups").optJSONObject(group)

                val carImgString = groupObject?.optString("img", "no data") ?: "no data"
                val carImg =
                    "https://logos.skyscnr.com/images/carhire/sippmaps/$carImgString"
                val seatNumber = groupObject?.optString("max_seats", "no data") ?: "no data"

                val carItem = CarItem(
                    carName,
                    seatNumber,
                    carImg,
                    price,
                    origin,
                    destination,
                    companyName,
                    dplnk,
                    stars,
                    timestamp
                )
                Log.e("CarsItem", "Item: $carItem\n")
                carsList.add(carItem)

                showLoadingIndicatorOnUIThread(false)
                activity?.runOnUiThread {
                    carListAdapter.notifyDataSetChanged()
                }
            }
        } catch (e: JSONException) {
            Log.e("FlightsFragment", "Error parsing JSON: ${e.message}")
            showToastOnUIThread("Couldn't fetch data, please try again later")
            showLoadingIndicatorOnUIThread(false)
            return
        }
    }

    private fun showDatePickerDialog(editText: EditText) {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog =
            DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
                val formattedDate = formatDate(selectedYear, selectedMonth, selectedDay)
                editText.setText(formattedDate)

                if (editText.id == R.id.pickUpDateEditText) {
                    pickUpDate = formattedDate
                }
            }, year, month, day)

        datePickerDialog.show()
    }

    private fun formatDate(year: Int, month: Int, day: Int): String {
        val calendar = Calendar.getInstance()
        calendar.set(year, month, day)
        val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return simpleDateFormat.format(calendar.time)
    }

    private fun showTimePickerDialog(editText: EditText) {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val timePickerDialog =
            TimePickerDialog(requireContext(), { _, selectedHour, selectedMinute ->
                val formattedTime = String.format("%02d:%02d", selectedHour, selectedMinute)
                editText.setText(formattedTime)

                if (editText.id == R.id.pickUpTimeEditText) {
                    pickUpTime = formatTime(selectedHour, selectedMinute)
                }
            }, hour, minute, true)

        timePickerDialog.show()
    }

    private fun formatTime(hour: Int, minute: Int): String {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)

        val simpleDateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val formattedTime = simpleDateFormat.format(calendar.time)

        // Zamień ':' na '%3A'
        return formattedTime.replace(":", "%3A")
    }

    // do wyświetlania Toasta i indykatora na głównym wątku
    private fun showToastOnUIThread(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showLoadingIndicatorOnUIThread(show: Boolean) {
        Handler(Looper.getMainLooper()).post {
            loadingContainer.visibility = if (show) View.VISIBLE else View.GONE
            searchCarsButton.isEnabled = !show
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

    private fun getCitySuggestions(cityName: String, adapter: ArrayAdapter<String>) {
        val sanitizedCityName = removeDiacritics(cityName)

        val request = FindAutocompletePredictionsRequest.builder()
            .setTypeFilter(TypeFilter.CITIES)
            .setQuery(sanitizedCityName)
            .setSessionToken(AutocompleteSessionToken.newInstance())
            .build()

        val placesClient = Places.createClient(requireContext())

        placesClient.findAutocompletePredictions(request)
            .addOnSuccessListener { response: FindAutocompletePredictionsResponse ->
                val suggestions = mutableListOf<String>()
                for (prediction in response.autocompletePredictions) {
                    val city = removeDiacritics(prediction.getPrimaryText(null).toString())
                    val country = removeDiacritics(prediction.getSecondaryText(null).toString())
                    val suggestion = if (country.isNotEmpty()) "$city, $country" else city
                    suggestions.add(suggestion)
                }
                activity?.runOnUiThread {
                    adapter.clear()
                    adapter.addAll(suggestions)
                    adapter.notifyDataSetChanged()
                }
            }
            .addOnFailureListener { exception: Exception ->
                Log.e("HotelFragment", "Error fetching city suggestions: ${exception.message}")
            }
    }

    private fun getIATACode(cityName: String, callback: (String) -> Unit) {
        val client = OkHttpClient().newBuilder()
            .readTimeout(35, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()


        val validCityName = if (cityName.contains(",")) {
            cityName.split(",")[0].trim().replace(" ", "%20").lowercase(Locale.getDefault())
        } else {
            cityName.replace(" ", "%20").lowercase(Locale.getDefault())
        }

        val url =
            "https://sky-scrapper.p.rapidapi.com/api/v1/cars/searchLocation?query=${
                URLEncoder.encode(
                    validCityName,
                    "UTF-8"
                ).replace("%2520", "%20")
            }"
        Log.d("URLLOCATION:", "$url")

        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("X-RapidAPI-Key", "ab18a84582mshfb4ef6c2946c54ap1141b4jsn8d0149ab58a1")
            .addHeader("X-RapidAPI-Host", "sky-scrapper.p.rapidapi.com")
            .build()

        client.newCall(request).enqueue(object : Callback {

            override fun onFailure(call: Call, e: IOException) {
                Log.e("CarsFragment", "Error fetching IATA code: ${e.message}")
                showToastOnUIThread("Couldn't find data for city: $cityName")
                showLoadingIndicatorOnUIThread(false)
                return
            }

            override fun onResponse(call: Call, response: Response) {
                val responseData = response.body?.string()
                if (responseData != null) {
                    print(responseData)

                    try {
                        val objectJS = JSONObject(responseData)
                        val status = objectJS.getBoolean("status")

                        if (status) {
                            val jsonArray = objectJS.getJSONArray("data")
                            if (jsonArray.length() > 0) {
                                val jsonObject = jsonArray.getJSONObject(0)

                                val iataCode = jsonObject.getString("entity_name")
                                val entityId = jsonObject.getString("entity_id")

                                val data = iataCode.plus(",").plus(entityId)

                                println(data)
                                callback(data)
                            } else {
                                Log.e("CarsFragment", "No IATA codes found for the city: $cityName")
                                showToastOnUIThread("Couldn't find data for city: $cityName")
                                showLoadingIndicatorOnUIThread(false)
                                return
                            }
                        } else if (retryCount < 2) {
                            Log.e("CarsFragment", "Status is not true in the response. Retrying in 2 seconds.")
                            Handler(Looper.getMainLooper()).postDelayed({
                                getIATACode(cityName, callback)
                            }, 2000)
                            retryCount++
                        } else {
                            Log.e("CarsFragment", "Retry count exceeded.")
                            showToastOnUIThread("Couldn't find data for city: $cityName")
                            showLoadingIndicatorOnUIThread(false)
                        }
                    } catch (e: JSONException) {
                        Log.e("CarsFragment", "Error parsing JSON: ${e.message}")
                        showToastOnUIThread("Couldn't find data for city: $cityName")
                        showLoadingIndicatorOnUIThread(false)
                        return
                    }
                } else {
                    Log.e("CarsFragment", "No response data received.")
                    showToastOnUIThread("Couldn't find data for city: $cityName")
                    showLoadingIndicatorOnUIThread(false)
                    return
                }
                response.body?.close()
            }
        })
    }


    private fun setCitiesIATA() {
        val fromLocationName = removeDiacritics(fromLocationEditText.text.toString())
        val toLocationName = removeDiacritics(toLocationEditText.text.toString())

        Log.e("CARSFRAGMENTE", "[$fromLocationName], [$pickUpDate], [$pickUpTime]")

        if (fromLocationName.isNotEmpty() && pickUpDate.isNotEmpty() && pickUpTime.isNotEmpty()) {
            getIATACode(fromLocationName) { originIataCode ->
                GlobalScope.launch {
                    showLoadingIndicatorOnUIThread(true)
                    carsList.removeAll(carsList)
                    delay(2000) // Opóźnienie o 2 sekundy
                    // Sprawdź, czy dropOffLocation nie jest puste
                    if (toLocationName.isNotEmpty()) {
                        getIATACode(toLocationName) { destinationIataCode ->
                            val originCityData: List<String> = originIataCode.split(",")
                            val destinationCityData: List<String> = destinationIataCode.split(",")

                            Log.e("IATA", "$originCityData, $destinationCityData")

                            pickUpLocation = originCityData[0]
                            dropOffLocation = destinationCityData[0]

                            pickUpEntityId = originCityData[1]
                            dropOffEntityId = destinationCityData[1]

                            fetchData()
                        }
                    } else {
                        // Jeśli dropOffLocation jest puste, przypisz tylko dane pickUp
                        val originCityData: List<String> = originIataCode.split(",")
                        pickUpLocation = originCityData[0]
                        pickUpEntityId = originCityData[1]

                        fetchData()
                    }
                }
            }
        } else {
            Toast.makeText(
                context,
                "Please fill all required fields correctly (pick up location, pick up date, pick up time)",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
    }

    fun updateData() {
        val selectedCity = arguments?.getString("selectedCity")
        val selectedCountry = arguments?.getString("selectedCountry")
        val isToCity = arguments?.getBoolean("isToCity", false) ?: false

        bookAll = arguments?.getBoolean("bookAll", false) ?: false
        Log.e("bookAllCars", "$bookAll")

        destCity = arguments?.getString("destCity")
        arrDate = arguments?.getString("arrDate")

        if(bookAll) {
            setFromCityText(destCity.toString())
            pickUpDateEditText.setText(arrDate.toString())
            pickUpDate = arrDate.toString()
        }

        if (!selectedCity.isNullOrBlank() || !selectedCountry.isNullOrBlank()) {
            if (isToCity) {
                setToCityText("$selectedCity, $selectedCountry")
            } else {
                setFromCityText("$selectedCity, $selectedCountry")
            }
        }
    }

    fun setFromCityText(text: String) {
        Log.e("CarsFragment", "Setting text in fromLocationEditText: $text")
        fromLocationEditText.setText(text)
    }

    fun setToCityText(text: String) {
        Log.e("CarsFragment", "Setting text in toLocationEditText: $text")
        toLocationEditText.setText(text)
    }

    // Implementacja metody z interfejsu
    override fun onPlaceSelected(
        city: String,
        country: String,
        isToCity: Boolean,
        fragmentString: String
    ) {
        if (isToCity) {
            setToCityText("$city, $country")
        } else {
            setFromCityText("$city, $country")
        }
    }

    private fun isDarkMode(): Boolean {
        val currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return currentNightMode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun setViewDrawable(view: View, iconResId: Int) {
        when (view) {
            is EditText -> {
                // Ustawienie ikony w przypadku EditText
                view.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    ContextCompat.getDrawable(requireContext(), iconResId),
                    null, null, null
                )
            }
            is ImageView -> {
                // Ustawienie ikony w przypadku ImageView
                view.setImageResource(iconResId)
            }
            else -> {
            }
        }

        // Oznaczenie, że ikona została ustawiona
        view.tag = true
    }

}

