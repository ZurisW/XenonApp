package com.example.myapplication.ui.hotels

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import android.widget.Button
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.ui.database.AppDatabase
import com.example.myapplication.ui.database.HistoryDao
import com.example.myapplication.ui.database.HotelHistory
import com.example.myapplication.ui.database.UserRepository
import com.google.android.material.navigation.NavigationView
import com.squareup.picasso.Picasso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HotelDetailsFragment : Fragment() {

    private lateinit var userRepository: UserRepository

    private lateinit var tvhCompanyLogo: ImageView
    private lateinit var tvhCompanyNameTextView: TextView
    private lateinit var tvhPrice: TextView
    private lateinit var tvhCheckin: TextView
    private lateinit var tvhOrigin: TextView
    private lateinit var tvhStars: TextView
    private lateinit var tvhCheckout: TextView
    private lateinit var tvhDistance: TextView
    private lateinit var tvhRating: TextView
    private lateinit var btnGoToWebsite: Button
    private lateinit var tvhUrl: String

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_hotel_details, container, false)

        userRepository = UserRepository(AppDatabase.getInstance(requireContext()).userDao())

        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                requireActivity().supportFragmentManager.popBackStack("hotelsFragmentBackStack", FragmentManager.POP_BACK_STACK_INCLUSIVE)
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)

        tvhCompanyLogo = view.findViewById(R.id.tvhCompanyLogo)
        tvhCompanyNameTextView = view.findViewById(R.id.tvhCompanyName)
        tvhPrice = view.findViewById(R.id.tvhPrice)
        tvhCheckin = view.findViewById(R.id.tvhCheckin)
        tvhCheckout = view.findViewById(R.id.tvhCheckout)
        tvhStars = view.findViewById(R.id.tvhStars)
        tvhOrigin = view.findViewById(R.id.tvhOrigin)
        tvhDistance = view.findViewById(R.id.tvhIDistance)
        tvhRating = view.findViewById(R.id.tvhRating)
        btnGoToWebsite = view.findViewById(R.id.tvhBtnGoToWebsite)

        val hotelData = arguments?.getParcelable("hotelItem") as? HotelItem
        hotelData?.let {
            fillHotelDetails(it)
        }

        val bookAll = arguments?.getBoolean("bookAll")
        val arrDate = arguments?.getString("arrDate")
        val returnDate = arguments?.getString("retDate")
        val destCity = arguments?.getString("destCity")

        btnGoToWebsite.setOnClickListener {
            if(isLogged()) {
                val hotelData = arguments?.getParcelable("hotelItem") as? HotelItem
                hotelData?.let {
                    insertHotelToHistory(it)
                }
            }

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tvhUrl))
            startActivity(intent)

            if(bookAll == true){
                val bundle = Bundle()
                bundle.putBoolean("bookAll", bookAll)
                bundle.putString("arrDate", arrDate)
                bundle.putString("destCity", destCity)
                findNavController().navigate(R.id.nav_cars, bundle)
            }
        }

        if(!isDarkMode()){
            val relativeLayout = view?.findViewById<RelativeLayout>(R.id.hotel_details_container)
            relativeLayout?.setBackgroundColor(ContextCompat.getColor(requireContext(), android.R.color.white))
        }

        return view
    }

    private fun fillHotelDetails(hotelItem: HotelItem) {
        // Uzupełnij widok danymi o hotelu
        Picasso.get().load(hotelItem.image).into(tvhCompanyLogo)
        tvhCompanyNameTextView.text = hotelItem.name
        tvhPrice.text = "Price: ${hotelItem.price}"
        tvhOrigin.text = "Origin: ${hotelItem.name}"
        tvhCheckin.text = "Checkout: ${hotelItem.checkin}"
        tvhCheckout.text = "Checkout: ${hotelItem.checkout}"
        tvhStars.text = "${hotelItem.stars} stars"
        tvhRating.text = "Rating: ${hotelItem.ratingWord}, ${hotelItem.rating}/5.0 by TripAdvisor.com"
        tvhDistance.text = "Distance: ${hotelItem.distance}"
        tvhUrl = hotelItem.url
    }

    private fun insertHotelToHistory(hotelItem: HotelItem) {
        val navView = (activity as MainActivity).findViewById<NavigationView>(R.id.nav_view)
        val headerView = navView.getHeaderView(0)
        val email = headerView.findViewById<TextView>(R.id.subtitleTextView).text.toString()

        lifecycleScope.launch(Dispatchers.Main) {
            val appDatabase: AppDatabase = AppDatabase.getInstance(requireContext())

            val historyDao: HistoryDao = appDatabase.historyDao()
            val userId = userRepository.getUserByEmail(email)!!.id

            withContext(Dispatchers.IO) {
                // Check if a hotel with the same name already exists
                val existingHotel = historyDao.getHotelByName(userId, hotelItem.name)

                if (existingHotel != null) {
                    // Update existing hotel entry
                    existingHotel.apply {
                        price = hotelItem.price
                        ratingWord = hotelItem.ratingWord
                        rating = hotelItem.rating
                        stars = hotelItem.stars
                        image = hotelItem.image
                        url = hotelItem.url
                        distance = hotelItem.distance
                        checkin = hotelItem.checkin
                        checkout = hotelItem.checkout
                        timestamp = System.currentTimeMillis()
                    }

                    CoroutineScope(Dispatchers.IO).launch {
                        historyDao.updateHotel(existingHotel)
                    }
                } else {
                    // Insert a new hotel entry
                    val newHotelHistory = HotelHistory(
                        userId = userId,
                        name = hotelItem.name,
                        price = hotelItem.price,
                        ratingWord = hotelItem.ratingWord,
                        rating = hotelItem.rating,
                        stars = hotelItem.stars,
                        image = hotelItem.image,
                        url = hotelItem.url,
                        distance = hotelItem.distance,
                        checkin = hotelItem.checkin,
                        checkout = hotelItem.checkout,
                        timestamp = System.currentTimeMillis()
                    )

                    CoroutineScope(Dispatchers.IO).launch {
                        historyDao.insertHotel(newHotelHistory)
                    }
                }
            }
            Log.e("HotelDetails", "Dodano itemka!")
        }
    }


    private fun isLogged(): Boolean{
        val navView = (activity as MainActivity).findViewById<NavigationView>(R.id.nav_view)
        val headerView = navView.getHeaderView(0)
        val navHeaderSubtitle = headerView.findViewById<TextView>(R.id.subtitleTextView)

        return navHeaderSubtitle.text != "android.studio@android.com"
    }

    private fun isDarkMode(): Boolean {
        val currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return currentNightMode == Configuration.UI_MODE_NIGHT_YES
    }
}
