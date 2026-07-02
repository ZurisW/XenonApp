package com.example.myapplication.ui.hotels

import com.example.myapplication.BuildConfig
import android.app.DatePickerDialog
import android.content.res.Configuration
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
import okio.IOException
import org.json.JSONException
import org.json.JSONObject
import java.net.URLEncoder
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.min

private var checkinDate: String = ""
private var checkoutDate: String = ""

private const val MAX_HOTELS = 5

class HotelsFragment : Fragment(), SelectPlaceFragment.OnPlaceSelectedListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var hotelListAdapter: HotelListAdapter
    private lateinit var hotelList: MutableList<HotelItem>
    private lateinit var cityEditText: AutoCompleteTextView
    private lateinit var searchHotelsButton: Button
    private lateinit var loadingContainer: RelativeLayout

    private lateinit var checkinDateEditText: EditText
    private lateinit var checkoutDateEditText: EditText

    private var bookAll = false
    private var destCity: String? = ""
    private var arrDate: String? = ""
    private var returnDate: String? = ""

    private var cityId: String = ""
    private var adultsCount: Int = 0
    private var childrenCount: Int = 0
    private var roomsCount: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_hotel, container, false)

        cityEditText = view.findViewById(R.id.cityEditText)
        val adultsEditText: EditText = view.findViewById(R.id.adultsHotelEditText)
        val childrenEditText: EditText = view.findViewById(R.id.childrenHotelEditText)
        val roomsEditText: EditText = view.findViewById(R.id.roomsEditText)
        checkinDateEditText = view.findViewById(R.id.checkinDateEditText)
        checkoutDateEditText = view.findViewById(R.id.checkoutDateEditText)
        loadingContainer = view.findViewById(R.id.loadingContainerHotel)
        val gpsFrom = view.findViewById<ImageView>(R.id.gpsFrom)

        val calendarDrawableResId = if (isDarkMode()) R.drawable.ic_calendar_white else R.drawable.ic_calendar
        val gpsDrawableResId = if (isDarkMode()) R.drawable.ic_gps_white else R.drawable.ic_gps

        setViewDrawable(checkinDateEditText, calendarDrawableResId)
        setViewDrawable(checkoutDateEditText, calendarDrawableResId)
        setViewDrawable(gpsFrom, gpsDrawableResId)

        // Initialize Places API
        Places.initialize(requireContext(), BuildConfig.MAPS_API_KEY, Locale.US)

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            mutableListOf<String>()
        )
        cityEditText.setAdapter(adapter)

        cityEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                getCitySuggestions(s.toString(), adapter)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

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

        roomsEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                roomsCount = s.toString().toIntOrNull() ?: 0
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        gpsFrom.setOnClickListener {
            openPlacePicker(cityEditText, false, "hotels")
        }

        // DatePickers for checkin and checkout
        checkoutDateEditText.setOnClickListener {
            showDatePickerDialog(checkoutDateEditText)
        }

        checkinDateEditText.setOnClickListener {
            showDatePickerDialog(checkinDateEditText)
        }

        hotelList = mutableListOf()
        hotelListAdapter = HotelListAdapter(hotelList,
            hotelItemClickListener = object : HotelListAdapter.HotelItemClickListener {
                override fun onHotelItemClick(hotelItem: HotelItem) {
                    val fragment = HotelDetailsFragment()
                    val bundle = Bundle()
                    bundle.putParcelable("hotelItem", hotelItem)
                    bundle.putBoolean("bookAll", bookAll)
                    bundle.putString("arrDate", arrDate)
                    if(returnDate?.isEmpty() == false) bundle.putString("retDate", returnDate)
                    bundle.putString("destCity", destCity)
                    fragment.arguments = bundle

                    val transaction = requireActivity().supportFragmentManager.beginTransaction()
                    transaction.add(R.id.hotels_container, fragment)
                    transaction.addToBackStack("hotelsFragmentBackStack")
                    transaction.commit()
                }
            }
        )

        recyclerView = view.findViewById(R.id.hotelRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = hotelListAdapter

        updateData()

        searchHotelsButton = view.findViewById(R.id.searchHotels)

        searchHotelsButton.setOnClickListener {
            hotelList.clear()
            setLocationId()
        }

        return view
    }

    private fun fetchData() {
        var url = ""

        Log.e("CITY", "$cityId")
        Log.e("CHECKIN:", "$checkinDate")
        Log.e("CHECKOUT:", "$checkoutDate")
        Log.e("ADULT:", "$adultsCount")
        Log.e("ROOMS:", "$roomsCount")

        val stringBuilder =
            StringBuilder("https://sky-scrapper.p.rapidapi.com/api/v1/hotels/searchHotels?entityId=$cityId&checkin=$checkinDate&checkout=$checkoutDate&adults=$adultsCount&rooms=$roomsCount")
//            StringBuilder("https://sky-scrapper.p.rapidapi.com/api/v1/hotels/searchHotels?entityId=95673383&checkin=$checkinDate&checkout=$checkoutDate&adults=$adultsCount&rooms=$roomsCount")
        stringBuilder.append("&limit=30&currency=EUR")

        url = stringBuilder.toString()

        Log.d("Request:", "$url")

        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("X-RapidAPI-Key", "ab18a84582mshfb4ef6c2946c54ap1141b4jsn8d0149ab58a1")
            .addHeader("X-RapidAPI-Host", "sky-scrapper.p.rapidapi.com")
            .build()

        GlobalScope.launch {
            fetchDataWithRetry(request)
        }
    }

    private suspend fun fetchDataWithRetry(request: Request, retryCount: Int = 0) {
        try {
            val client = OkHttpClient().newBuilder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
                .callTimeout(25, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()

            val response = withContext(Dispatchers.IO) {
                client.newCall(request).execute()
            }

            if (response.isSuccessful) {
                val responseData = response.body?.string()
                if (responseData != null) {
                    Log.d("HotelsFragment", "Response: $responseData")
                    val jsonResponse = JSONObject(responseData)
                    val status = jsonResponse.getBoolean("status")
                    if (status) {
                        parseHotelData(jsonResponse)
                    } else if (retryCount < 2) {
                        Log.e("INCOMPLETE:", "")
                        delay(15000)
                        fetchDataWithRetry(request, retryCount + 1)
                    }
                } else {
                    Log.e("EMPTY:", " ")
                }
                response.body?.close()
            } else if (retryCount < 2) {
                Log.e("UNSUCCESSFUL:", " ")
                delay(15000)
                fetchDataWithRetry(request, retryCount + 1)
            }
        } catch (e: Exception) {
            Log.e("ERROR:", "${e.message}")
        }
    }

    private suspend fun parseHotelData(response: JSONObject) {
        try {
            val status = response.getBoolean("status")

            if (!status) {
                println("Search is still in progress.")
                return
            }

            val data = response.getJSONObject("data")

            val hotelsArray = data.getJSONArray("hotels")

            if (hotelsArray.length() == 0) {
                println("No hotels found in the response.")
                showLoadingIndicatorOnUIThread(false)
                showToastOnUIThread("No hotels found!")
                return
            }

            val counter = min(hotelsArray.length(), MAX_HOTELS)

            for (i in 0 until counter) {
                val hotelObject = hotelsArray.getJSONObject(i)

                val id = hotelObject.getString("hotelId")
                val name = hotelObject.getString("name")
                val relevantPoiDistance = hotelObject.getString("relevantPoiDistance")

                val ratingObject = hotelObject.optJSONObject("reviewSummary")

                val ratingWord = ratingObject?.getString("description") ?: "N/A"
                val count = ratingObject?.getInt("count") ?: "N/A"
                val rating = ratingObject?.getString("value") ?: "N/A"

                val stars = hotelObject.getInt("stars")
                val image = hotelObject.getString("heroImage")

                val (price, url) = fetchHotelDetails(id)
                val timestamp = 0L

                val hotelItem = HotelItem(name, price, ratingWord, rating, stars, image, url, relevantPoiDistance, checkinDate, checkoutDate, timestamp)
                hotelList.add(hotelItem)

                showLoadingIndicatorOnUIThread(false)
                activity?.runOnUiThread {
                    hotelListAdapter.notifyDataSetChanged()
                }
            }
            showLoadingIndicatorOnUIThread(false)
            activity?.runOnUiThread {
                hotelListAdapter.notifyDataSetChanged()
            }
        } catch (e: JSONException) {
            println("Error parsing JSON: ${e.message}")
        }
    }

    private fun openPlacePicker(
        autoCompleteTextView: AutoCompleteTextView,
        isToCity: Boolean,
        fragmentString: String
    ) {
        val selectPlaceFragment = SelectPlaceFragment()
        selectPlaceFragment.setOnPlaceSelectedListener(this)
        val bundle = Bundle()
        bundle.putInt("targetAutoCompleteTextView", autoCompleteTextView.id)
        bundle.putBoolean("isToCity", isToCity)
        bundle.putString("fragmentString", fragmentString)
        selectPlaceFragment.arguments = bundle

        val transaction = requireActivity().supportFragmentManager.beginTransaction()
        transaction.replace(R.id.select_place_container, selectPlaceFragment)
        transaction.addToBackStack("hotelsFragmentBackStack")
        transaction.commit()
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

                if (editText.id == R.id.checkoutDateEditText) {
                    checkoutDate = formattedDate
                } else if (editText.id == R.id.checkinDateEditText) {
                    checkinDate = formattedDate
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

    private fun setLocationId() {
        val cityName = cityEditText.text.toString()

        if (cityName.isNotEmpty() && checkinDate.isNotEmpty() && checkoutDate.isNotEmpty() && roomsCount > 0 && roomsCount < 6
            && adultsCount > 0 && adultsCount < 9 && isCheckoutDateValid(checkinDate, checkoutDate)) {
            showLoadingIndicatorOnUIThread(true)
            hotelList.removeAll(hotelList)
            getLocationId(cityName) { locationId ->
                if (locationId != null) {
                    cityId = locationId
                }

                GlobalScope.launch {
                    delay(2000)
                    fetchData()
                }
            }
        } else {
            Toast.makeText(
                context,
                "Please fill all required fields correctly (city, checkin date, checkout date, rooms count, adults number)",
                Toast.LENGTH_SHORT
            ).show()
            return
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

    // do wyświetlania Toasta i indykatora na głównym wątku
    private fun showToastOnUIThread(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showLoadingIndicatorOnUIThread(show: Boolean) {
        Handler(Looper.getMainLooper()).post {
            loadingContainer.visibility = if (show) View.VISIBLE else View.GONE
            searchHotelsButton.isEnabled = !show
        }
    }

    private fun isCheckoutDateValid(checkinDate: String, checkoutDate: String): Boolean {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        try {
            val checkinDateObj = sdf.parse(checkinDate)
            val checkoutDateObj = sdf.parse(checkoutDate)

            return checkinDateObj != null && checkoutDateObj != null && checkoutDateObj.after(checkinDateObj)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return false
    }

    private fun getLocationId(cityName: String, onResult: (String?) -> Unit) {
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

        val url = "https://sky-scrapper.p.rapidapi.com/api/v1/hotels/searchDestinationOrHotel?query=${
            URLEncoder.encode(
                validCityName,
                "UTF-8"
            ).replace("%2520", "%20")
        }"

        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("X-RapidAPI-Key", "ab18a84582mshfb4ef6c2946c54ap1141b4jsn8d0149ab58a1")
            .addHeader("X-RapidAPI-Host", "sky-scrapper.p.rapidapi.com")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("HotelsFragment", "Error: ${e.message}")
                showToastOnUIThread("Couldn't find data for city: $cityName")
                showLoadingIndicatorOnUIThread(false)
                return
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val responseData = response.body?.string()
                    if (responseData != null) {
                        val responseObject = JSONObject(responseData)
                        if (responseObject.getBoolean("status")) {
                            val dataArray = responseObject.getJSONArray("data")
                            for (i in 0 until dataArray.length()) {
                                val jsonObject = dataArray.getJSONObject(i)
                                if (jsonObject.getString("entityType") == "city") {
                                    val entityId = jsonObject.getString("entityId")
                                    Log.d("getLocationId", "entityId: $entityId")
                                    onResult(entityId)
                                    return
                                }
                            }
                            Log.e("HotelsFragment", "No city entity found in the response")
                            showToastOnUIThread("Couldn't find data for city: $cityName")
                            showLoadingIndicatorOnUIThread(false)
                            return
                        } else {
                            Log.e("HotelsFragment", "Error: ${responseObject.getString("message")}")
                            showToastOnUIThread("Couldn't find data for city: $cityName")
                            showLoadingIndicatorOnUIThread(false)
                            return
                        }
                    } else {
                        onResult(null)
                    }
                    response.body?.close()
                } catch (e: JSONException) {
                    Log.e("HotelsFragment", "Error parsing JSON: ${e.message}")
                    showToastOnUIThread("Couldn't find data for city: $cityName")
                    showLoadingIndicatorOnUIThread(false)
                    return
                }
            }
        })
    }


//    private fun parseLocationId(response: String): String? {
//        try {
//            val jsonArray = JSONArray(response)
//            if (jsonArray.length() > 0) {
//                val jsonObject = jsonArray.getJSONObject(0)
//                return jsonObject.getString("entityId")
//            }
//        } catch (e: JSONException) {
//            Log.e("FlightsFragment", "Error parsing JSON: ${e.message}")
//        }
//        return null
//    }

    private fun parsePriceFromHotel(jsonObject: JSONObject): String {
        val dataObject = jsonObject.optJSONObject("data")
        val ratesArray = dataObject?.optJSONArray("mostPopularRates")
        val hotelData = ratesArray?.optJSONObject(0)
        return hotelData?.optString("price", "No data") ?: "No data"
    }

    private fun parseUrlFromHotel(jsonObject: JSONObject): String {
        val dataObject = jsonObject.optJSONObject("data")

        // Sprawdź klucz "mostPopularRates"
        val ratesArray = dataObject?.optJSONArray("mostPopularRates")
        if (ratesArray != null && ratesArray.length() > 0) {
            val hotelData = ratesArray.optJSONObject(0)
            val deeplink = hotelData?.optString("deeplink")?.trim()
            if (!deeplink.isNullOrBlank()) {
                return deeplink
            }
        }

        // Jeśli klucz "mostPopularRates" nie był dostępny, spróbuj inne struktury JSON
        val metaInfo = dataObject?.optJSONObject("metaInfo")
        val rates = metaInfo?.optJSONArray("rates")
        if (rates != null && rates.length() > 0) {
            val hotelData = rates.optJSONObject(0)
            val deeplink = hotelData?.optString("deeplink")?.trim()
            if (!deeplink.isNullOrBlank()) {
                return deeplink
            }
        }

        // Jeśli nie znaleziono żadnego deeplinku, zwróć "No data"
        return "No data"
    }

    private suspend fun fetchHotelDetails(hotelId: String): Pair<String, String>{
        try {
            val client = OkHttpClient().newBuilder()
                .connectTimeout(35, TimeUnit.SECONDS)
                .readTimeout(35, TimeUnit.SECONDS)
                .writeTimeout(35, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()

            val request = Request.Builder()
                .url("https://sky-scrapper.p.rapidapi.com/api/v1/hotels/getHotelPrices?hotelId=$hotelId&entityId=$cityId&checkin=$checkinDate&checkout=$checkoutDate&adults=$adultsCount&rooms=$roomsCount&currency=EUR")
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
                    Log.d("HotelFragment", "Hotel details response: $jsonResponse")

                    val price = parsePriceFromHotel(jsonResponse)+" per night"
                    val url = "http://"+parseUrlFromHotel(jsonResponse)

                    Log.e("PRICE URL","$price, $url")

                    return Pair(price, url)
                }
            } else {
                Log.e("HotelFragment", "Failed to fetch hotel details")
            }

            response.body?.close()
        } catch (e: Exception) {
            Log.e("HotelFragment", "Error fetching hotel details: ${e.message}")
        }
        return Pair("No data", "No data")
    }

    // Implementacja metody z interfejsu
    override fun onPlaceSelected(
        city: String,
        country: String,
        isToCity: Boolean,
        fragmentString: String
    ) {
        if (!isToCity) {
            setCityEditText("$city, $country")
        }
    }

    fun setCityEditText(text: String) {
        Log.e("HotelsFragment", "Setting text in fromLocationEditText: $text")
        cityEditText.setText(text)
    }

    fun updateData() {
        val selectedCity = arguments?.getString("selectedCity")
        val selectedCountry = arguments?.getString("selectedCountry")
        val isToCity = arguments?.getBoolean("isToCity", false) ?: false

        destCity = arguments?.getString("destCity")
        arrDate = arguments?.getString("arrDate")
        returnDate = arguments?.getString("retDate")


        bookAll = arguments?.getBoolean("bookAll", false) ?: false
        Log.e("bookAllHotels", "$bookAll, destCity: $destCity, arrDate: $arrDate, retDate: $returnDate")

        if(bookAll) {
            setCityEditText(destCity.toString())
            checkinDateEditText.setText(arrDate.toString())
            checkinDate = arrDate.toString()
            if (!returnDate.isNullOrEmpty()){
                checkoutDateEditText.setText(returnDate.toString())
                checkoutDate = returnDate.toString()
            }
        }

        if (!selectedCity.isNullOrBlank() || !selectedCountry.isNullOrBlank()) {
            if (!isToCity) {
                setCityEditText("$selectedCity, $selectedCountry")
            }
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