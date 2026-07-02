package com.example.myapplication.ui.flights

import android.app.DatePickerDialog
import android.content.res.Configuration
import com.example.myapplication.BuildConfig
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
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.text.Normalizer
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.min


private var arrivalDate: String = ""
private var departureDate: String = ""

private const val MAX_FLIGHTS = 5

class FlightsFragment : Fragment(), SelectPlaceFragment.OnPlaceSelectedListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var flightListAdapter: FlightListAdapter
    private lateinit var flightList: MutableList<FlightItem>
    private lateinit var fromCityEditText: AutoCompleteTextView
    private lateinit var toCityEditText: AutoCompleteTextView
    private lateinit var loadingContainer: RelativeLayout
    private lateinit var searchFlightsButton: Button

    private var bookAll = false

    private var originCity: String = ""
    private var destinationCity: String = ""
    private var originId: String = ""
    private var destinationId: String = ""
    private var adultsCount: Int = 0
    private var childrenCount: Int = 0
    private var travelClass: String = ""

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

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_flight, container, false)

        fromCityEditText = view.findViewById(R.id.fromCityEditText)
        toCityEditText = view.findViewById(R.id.toCityEditText)
        val adultsEditText: EditText = view.findViewById(R.id.adultsEditText)
        val childrenEditText: EditText = view.findViewById(R.id.childrenEditText)
        val classSpinner: Spinner = view.findViewById(R.id.classSpinner)
        val departureDateEditText: EditText = view.findViewById(R.id.departureDateEditText)
        val arrivalDateEditText: EditText = view.findViewById(R.id.arrivalDateEditText)
        loadingContainer = view.findViewById(R.id.loadingContainer)
        val gpsTo = view.findViewById<ImageView>(R.id.gpsTo)
        val gpsFrom = view.findViewById<ImageView>(R.id.gpsFrom)

        val calendarDrawableResId = if (isDarkMode()) R.drawable.ic_calendar_white else R.drawable.ic_calendar
        val gpsDrawableResId = if (isDarkMode()) R.drawable.ic_gps_white else R.drawable.ic_gps


        setViewDrawable(departureDateEditText, calendarDrawableResId)
        setViewDrawable(arrivalDateEditText, calendarDrawableResId)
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

        fromCityEditText.setAdapter(adapter)
        toCityEditText.setAdapter(adapter)

        fromCityEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                getCitySuggestions(s.toString(), adapter)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        toCityEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                getCitySuggestions(s.toString(), adapter)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        gpsTo.setOnClickListener {
            openPlacePicker(toCityEditText, true)
        }

        gpsFrom.setOnClickListener {
            openPlacePicker(fromCityEditText, false)
        }

        adultsEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adultsCount = s.toString().toIntOrNull() ?: 0
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        childrenEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                childrenCount = s.toString().toIntOrNull() ?: 0
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        classSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                val selectedOption = parent?.getItemAtPosition(position).toString()
                travelClass = selectedOption.toLowerCase().replace(" ", "_")
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // DatePickers for arrival and departure
        departureDateEditText.setOnClickListener {
            showDatePickerDialog(departureDateEditText)
        }

        arrivalDateEditText.setOnClickListener {
            showDatePickerDialog(arrivalDateEditText)
        }

        flightList = mutableListOf()
        flightListAdapter = FlightListAdapter(flightList,
            flightItemClickListener = object : FlightListAdapter.FlightItemClickListener {
                override fun onFlightItemClick(flightItem: FlightItem) {
                    val fragment = FlightDetailsFragment()
                    val bundle = Bundle()
                    bundle.putParcelable("flightItem", flightItem)
                    bundle.putBoolean("bookAll", bookAll)
                    bundle.putString("retDate", arrivalDate)
                    bundle.putString("destCity", toCityEditText.text.toString())
                    fragment.arguments = bundle

                    val transaction = requireActivity().supportFragmentManager.beginTransaction()
                    transaction.add(R.id.flights_container, fragment)
                    transaction.addToBackStack("flightsFragmentBackStack")
                    transaction.commit()
                }
            }
        )

        activity?.runOnUiThread {
            flightListAdapter.notifyDataSetChanged()
        }

        recyclerView = view.findViewById(R.id.flightRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = flightListAdapter

        searchFlightsButton = view.findViewById<Button>(R.id.searchFlights)

        searchFlightsButton.setOnClickListener {
            flightList.clear()
            setCitiesIATA()
        }

        return view
    }

    private fun openPlacePicker(autoCompleteTextView: AutoCompleteTextView, isToCity: Boolean) {
        val selectPlaceFragment = SelectPlaceFragment()
        selectPlaceFragment.setOnPlaceSelectedListener(this)  // Ustawienie obiektu nasłuchującego
        val bundle = Bundle()
        bundle.putInt("targetAutoCompleteTextView", autoCompleteTextView.id)
        bundle.putBoolean("isToCity", isToCity)
        selectPlaceFragment.arguments = bundle

        val transaction = requireActivity().supportFragmentManager.beginTransaction()
        transaction.replace(R.id.select_place_container, selectPlaceFragment)
        transaction.addToBackStack("flightsFragmentBackStack")
        transaction.commit()
    }

    private suspend fun fetchDataWithRetry(request: Request, retryCount: Int = 0) {
        try {
            val client = OkHttpClient().newBuilder()
                .readTimeout(35, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()

            withContext(Dispatchers.IO) {
                try {
                    val response = client.newCall(request).execute()
                    if (response.isSuccessful) {
                        val responseData = response.body?.string()
                        if (responseData != null) {
                            Log.d("FlightsFragment", "Response: $responseData")
                            val jsonResponse = JSONObject(responseData)
                            val status = jsonResponse.getBoolean("status")
                            if (status) {
                                withContext(Dispatchers.Main) {
                                    parseFlightData(jsonResponse)
                                }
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
                            showToastOnUIThread("Exceeded retry amount for fetching data, please try again later")
                            showLoadingIndicatorOnUIThread(false)
                            return@withContext
                        }
                    }
                } catch (e: Exception) {
                    Log.e("ERROR:", "${e.message}")
                    showToastOnUIThread("Exceeded retry amount for fetching data, please try again later")
                    showLoadingIndicatorOnUIThread(false)
                    return@withContext
                }
            }
        } catch (e: Exception) {
            Log.e("ERROR:", "${e.message}")
            showToastOnUIThread("Exceeded retry amount for fetching data, please try again later")
            showLoadingIndicatorOnUIThread(false)
            return
        }
    }

    private fun fetchData() {
        var url = ""

        val stringBuilder =
            StringBuilder("https://sky-scrapper.p.rapidapi.com/api/v1/flights/searchFlights?originSkyId=$originCity&destinationSkyId=$destinationCity&originEntityId=$originId&destinationEntityId=$destinationId&date=$departureDate&adults=$adultsCount")

        if (arrivalDate.isNotEmpty()) {
            stringBuilder.append("&returnDate=$arrivalDate")
        }

        if (travelClass.isNotEmpty()) {
            stringBuilder.append("&cabinClass=$travelClass")
        }

//        stringBuilder.append("&currency=EUR&market=en-GB&countryCode=GB")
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

    private suspend fun parseFlightData(response: JSONObject) {
        try {
            val status = response.getBoolean("status")

            if (!status) {
                println("Search is still in progress.")
                return
            }

            val sessionId = response.getString("sessionId")

            val data = response.getJSONObject("data")
            val itinerariesArray = data.getJSONArray("itineraries")

            val legsStringBuilder = StringBuilder()
            legsStringBuilder.append("[{\"origin\":\"$originCity\",\"originEntityId\":\"$originId\",\"destination\":\"$destinationCity\",\"destinationEntityId\":\"$destinationId\",\"date\":\"$departureDate\"}]")
            val formattedLegs = legsStringBuilder.toString()

//            Log.d("Wojtas", formattedLegs)

            if (itinerariesArray.length() == 0) {
                println("No flights found.")
                showLoadingIndicatorOnUIThread(false)
                showToastOnUIThread("No flights found!")
                return
            }

            val counter = min(itinerariesArray.length(), MAX_FLIGHTS)

            for (i in 0 until counter) {
                val itineraryObject = itinerariesArray.getJSONObject(i)

                val itineraryId = itineraryObject.getString("id")

                val legsArray = itineraryObject.getJSONArray("legs")
                if (legsArray.length() > 0) {
                    val legObject = legsArray.getJSONObject(0)

//                    val itineraryId = legObject.getString("id")

                    val (price, url) = fetchFlightDetails(itineraryId, formattedLegs, sessionId)

                    val originObject = legObject.getJSONObject("origin")
                    val destinationObject = legObject.getJSONObject("destination")
                    val carriersObject = legObject.getJSONObject("carriers")
                    val marketingArray = carriersObject.getJSONArray("marketing")
                    val marketingObject = marketingArray.getJSONObject(0)

                    val logo = marketingObject.getString("logoUrl")
                    val companyName = marketingObject.getString("name")

                    val originFull = originObject.getString("name")
                    val destinationFull = destinationObject.getString("name")
                    val info = "$originFull -> $destinationFull"
                    val duration = legObject.getString("durationInMinutes")
                    val timestamp = 0L

                    val origin = originObject.getString("id")
                    val destination = destinationObject.getString("id")

                    val departure = legObject.getString("departure").replace("T", " ")
                        .substringBeforeLast(":00")
                    val arrival =
                        legObject.getString("arrival").replace("T", " ").substringBeforeLast(":00")

                    delay(1000)

                    val flightItem = FlightItem(
                        price,
                        origin,
                        destination,
                        companyName,
                        departure,
                        arrival,
                        url,
                        logo,
                        info,
                        duration,
                        timestamp
                    )
                    Log.e("FlightsItem", "Item: $flightItem\n")
                    flightList.add(flightItem)

                    // lazy loading
                    showLoadingIndicatorOnUIThread(false)
                    activity?.runOnUiThread {
                        flightListAdapter.notifyDataSetChanged()
                    }
                }
            }
            // final one
            showLoadingIndicatorOnUIThread(false)
            activity?.runOnUiThread {
                flightListAdapter.notifyDataSetChanged()
            }
        } catch (e: JSONException) {
            Log.e("FlightsFragment", "Error parsing JSON: ${e.message}")
            showToastOnUIThread("Couldn't parse JSON")
            showLoadingIndicatorOnUIThread(false)
            return
        }
    }

    private suspend fun fetchFlightDetails(itineraryId: String, formattedLegs: String, sessionId: String): Pair<String, String> {
        try {
            val client = OkHttpClient().newBuilder()
                .connectTimeout(55, TimeUnit.SECONDS)
                .readTimeout(55, TimeUnit.SECONDS)
                .writeTimeout(55, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()

            val request = Request.Builder()
                .url("https://sky-scrapper.p.rapidapi.com/api/v1/flights/getFlightDetails?itineraryId=$itineraryId&legs=$formattedLegs&sessionId=$sessionId&adults=$adultsCount&currency=EUR")
                .get()
                .addHeader("X-RapidAPI-Key", "ab18a84582mshfb4ef6c2946c54ap1141b4jsn8d0149ab58a1")
                .addHeader("X-RapidAPI-Host", "sky-scrapper.p.rapidapi.com")
                .build()

            val response = withContext(Dispatchers.IO) {
                client.newCall(request).execute()
            }

            if (response.isSuccessful) {
                val responseData = response.body?.string()
                if (responseData != null) {
                    val jsonResponse = JSONObject(responseData)
                    Log.d("FlightsFragment", "Flight details response: $jsonResponse")

                    val price = parsePriceFromItinerary(jsonResponse)
                    val url = parseUrlFromItinerary(jsonResponse)

                    response.body?.close()
                    return Pair(price, url)
                }
            } else {
                Log.e("FlightsFragment", "Failed to fetch flight details")
            }

            response.body?.close()
        } catch (e: Exception) {
            Log.e("FlightsFragment", "Error fetching flight details: ${e.message}")
        }
        return Pair("No data", "No data")
    }

    private fun parsePriceFromItinerary(itineraryObject: JSONObject): String {
        val dataObject = itineraryObject.getJSONObject("data")
        val itineraryItem = dataObject.getJSONObject("itinerary")

        val pricingOptionsArray = itineraryItem.getJSONArray("pricingOptions")

        if (pricingOptionsArray.length() > 0) {
            val pricingObject = pricingOptionsArray.getJSONObject(0)

            return pricingObject.getDouble("totalPrice").toString()
        }

        return "No data"
    }

    private fun parseUrlFromItinerary(itineraryObject: JSONObject): String {
        val dataObject = itineraryObject.getJSONObject("data")
        val itineraryItem = dataObject.getJSONObject("itinerary")

        val pricingOptionsArray = itineraryItem.getJSONArray("pricingOptions")

        if (pricingOptionsArray.length() > 0) {
            val pricingObject = pricingOptionsArray.getJSONObject(0)

            val agentsArray = pricingObject.getJSONArray("agents")

            if (agentsArray.length() > 0) {
                val agentObject = agentsArray.getJSONObject(0)

                return agentObject.getString("url")
            }
        }

        return "No data"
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

                if (editText.id == R.id.departureDateEditText) {
                    departureDate = formattedDate
                } else if (editText.id == R.id.arrivalDateEditText) {
                    arrivalDate = formattedDate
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

    private fun isArrivalDateValid(departmentDate: String, arrivalDate: String?): Boolean {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        try {
            val departmentDateObj = sdf.parse(departmentDate)
            val arrivalDateObj = arrivalDate?.takeIf { it.isNotEmpty() }?.let { sdf.parse(it) }

            // Sprawdzenie, czy arrivalDateObj jest null
            return departmentDateObj != null && (arrivalDateObj?.after(departmentDateObj) ?: true)
        } catch (e: ParseException) {
            e.printStackTrace()
            showToastOnUIThread("Eror parsing date.")
        }

        return false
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
                Log.e("FlightFragment", "Error fetching city suggestions: ${exception.message}")
            }
    }

    private fun getIATACode(cityName: String, callback: (String) -> Unit) {
        val client = OkHttpClient().newBuilder()
            .connectTimeout(35, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(35, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        val validCityName = if (cityName.contains(",")) {
            cityName.split(",")[0].trim().replace(" ", "%20").lowercase(Locale.getDefault())
        } else {
            cityName.replace(" ", "%20").lowercase(Locale.getDefault())
        }

        val url =
            "https://sky-scrapper.p.rapidapi.com/api/v1/flights/searchAirport?query=${URLEncoder.encode(
                validCityName,
                "UTF-8"
            ).replace("%2520", "%20")}"
        Log.d("URLAIRPORT:", "$url")

        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("X-RapidAPI-Key", "ab18a84582mshfb4ef6c2946c54ap1141b4jsn8d0149ab58a1")
            .addHeader("X-RapidAPI-Host", "sky-scrapper.p.rapidapi.com")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("FlightsFragment", "Error fetching IATA code: ${e.message}")
                showToastOnUIThread("Couldn't find a city: $cityName")
                showLoadingIndicatorOnUIThread(false)
            }

            override fun onResponse(call: Call, response: Response) {
                val responseData = response.body?.string()
                if (responseData != null) {
                    print(responseData)
                    try {
                        var objectJS = JSONObject(responseData)
                        val jsonArray = objectJS.getJSONArray("data")
                        if (jsonArray.length() > 0) {
                            val jsonObject = jsonArray.getJSONObject(0)

                            val iataCode = jsonObject.getString("skyId")
                            val entityId = jsonObject.getString("entityId")

                            val data = iataCode.plus(",").plus(entityId)

                            println(data)
                            callback(data)
                        } else {
                            Log.e("FlightsFragment", "No IATA codes found for the city: $cityName")
                            showToastOnUIThread("Couldn't find a city: $cityName")
                            showLoadingIndicatorOnUIThread(false)
                            return
                        }
                    } catch (e: JSONException) {
                        Log.e("FlightsFragment", "Error parsing JSON: ${e.message}")
                        showToastOnUIThread("Couldn't find a city: $cityName")
                        showLoadingIndicatorOnUIThread(false)
                        return
                    }
                } else {
                    Log.e("FlightsFragment", "No response data received.")
                    showToastOnUIThread("No response data received for the city: $cityName")
                    showLoadingIndicatorOnUIThread(false)
                    return
                }
                response.body?.close()
            }
        })
    }

    private fun setCitiesIATA() {
        val fromCityName = removeDiacritics(fromCityEditText.text.toString())
        val toCityName = removeDiacritics(toCityEditText.text.toString())

        if (fromCityName.isNotEmpty() && toCityName.isNotEmpty() && departureDate.isNotEmpty() && adultsCount > 0 && adultsCount < 9 && isArrivalDateValid(departureDate, arrivalDate) && fromCityName != toCityName) {
            getIATACode(fromCityName) { originIataCode ->
                GlobalScope.launch {
                    showLoadingIndicatorOnUIThread(true)
                    flightList.removeAll(flightList)
                    delay(2000) // Opóźnienie o 2 sekundy
                    getIATACode(toCityName) { destinationIataCode ->
                        val originCityData: List<String> = originIataCode.split(",")
                        val destinationCityData: List<String> = destinationIataCode.split(",")

                        Log.e("kuta", "$originCityData, $destinationCityData")

                        originCity = originCityData[0]
                        destinationCity = destinationCityData[0]

                        originId = originCityData[1]
                        destinationId = destinationCityData[1]

                        fetchData()
                    }
                }
            }
        } else {
            Toast.makeText(
                context,
                "Please fill all required fields correctly (origin city, destination city, departure date, adults count)",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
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
            searchFlightsButton.isEnabled = !show
        }
    }

    fun updateData() {
        val selectedCity = arguments?.getString("selectedCity")
        val selectedCountry = arguments?.getString("selectedCountry")
        val isToCity = arguments?.getBoolean("isToCity", false) ?: false

        bookAll = arguments?.getBoolean("bookAll", false) ?: false
        Log.e("bookAllFlights", "$bookAll")

        if(!selectedCity.isNullOrBlank() || !selectedCountry.isNullOrBlank()){
            if (isToCity) {
                setToCityText("$selectedCity, $selectedCountry")
            } else {
                setFromCityText("$selectedCity, $selectedCountry")
            }
        }

    }

    fun setFromCityText(text: String) {
        Log.e("FlightsFragment", "Setting text in fromCityEditText: $text")
        fromCityEditText.setText(text)
    }

    fun setToCityText(text: String) {
        Log.e("FlightsFragment", "Setting text in toCityEditText: $text")
        toCityEditText.setText(text)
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

//    fun checkServer() {
//        GlobalScope.launch(Dispatchers.IO) {
//            val client = OkHttpClient()
//
//            val request = Request.Builder()
//                .url("https://sky-scrapper.p.rapidapi.com/api/v1/checkServer")
//                .get()
//                .addHeader("X-RapidAPI-Key", "ab18a84582mshfb4ef6c2946c54ap1141b4jsn8d0149ab58a1")
//                .addHeader("X-RapidAPI-Host", "sky-scrapper.p.rapidapi.com")
//                .build()
//
//            val response = client.newCall(request).execute()
//
//            // Check if the request was successful (HTTP 2xx status code)
//            if (response.isSuccessful) {
//                val responseBody = response.body?.string()
//                println("Server response: $responseBody")
//            } else {
//                println("Server returned an error: ${response.code}")
//            }
//        }
//    }
}

