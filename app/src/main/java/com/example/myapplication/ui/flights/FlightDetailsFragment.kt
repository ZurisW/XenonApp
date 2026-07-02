package com.example.myapplication.ui.flights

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
import com.example.myapplication.ui.database.*
import com.google.android.material.navigation.NavigationView
import com.squareup.picasso.Picasso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FlightDetailsFragment : Fragment() {

    private lateinit var userRepository: UserRepository

    private lateinit var tvCompanyLogo: ImageView
    private lateinit var tvCompanyNameTextView: TextView
    private lateinit var tvPrice: TextView
    private lateinit var tvDuration: TextView
    private lateinit var tvOrigin: TextView
    private lateinit var tvDestination: TextView
    private lateinit var tvArrival: TextView
    private lateinit var tvDepartment: TextView
    private lateinit var tvInfo: TextView
    private lateinit var tvUrl: String
    private lateinit var btnGoToWebsite: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_flight_details, container, false)

        userRepository = UserRepository(AppDatabase.getInstance(requireContext()).userDao())

        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                requireActivity().supportFragmentManager.popBackStack("flightsFragmentBackStack", FragmentManager.POP_BACK_STACK_INCLUSIVE)
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)

        tvCompanyLogo = view.findViewById(R.id.tvCompanyLogo)
        tvCompanyNameTextView = view.findViewById(R.id.tvCompanyNameTextView)
        tvPrice = view.findViewById(R.id.tvPrice)
        tvDuration = view.findViewById(R.id.tvDuration)
        tvArrival = view.findViewById(R.id.tvArrival)
        tvDepartment = view.findViewById(R.id.tvDepartment)
        tvOrigin = view.findViewById(R.id.tvOrigin)
        tvDestination = view.findViewById(R.id.tvDestination)
        tvInfo = view.findViewById(R.id.tvInfo)
        btnGoToWebsite = view.findViewById(R.id.tvBtnGoToWebsite)

        val flightData = arguments?.getParcelable("flightItem") as? FlightItem
        flightData?.let {
            fillFlightDetails(it)
        }

        val bookAll = arguments?.getBoolean("bookAll")
        val arrDate = flightData?.arrival?.substringBefore(" ")
        val destCity = arguments?.getString("destCity")
        val returnDate = arguments?.getString("retDate")

        Log.e("bookAllFlightDetails", "$bookAll, arrDate: $arrDate, retDate: $returnDate, destCity: $destCity")

        btnGoToWebsite.setOnClickListener {
            if(isLogged()) {
                val flightData = arguments?.getParcelable("flightItem") as? FlightItem
                flightData?.let {
                    insertFlightToHistory(it)
                }
            }

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tvUrl))
            startActivity(intent)

            if(bookAll == true){
                val bundle = Bundle()
                bundle.putBoolean("bookAll", bookAll)
                bundle.putString("arrDate", arrDate)
                if(returnDate?.isEmpty() == false) bundle.putString("retDate", returnDate)
                bundle.putString("destCity", destCity)
                findNavController().navigate(R.id.nav_hotels, bundle)
            }
        }

        if(!isDarkMode()){
            val relativeLayout = view?.findViewById<RelativeLayout>(R.id.flight_details_container)
            relativeLayout?.setBackgroundColor(ContextCompat.getColor(requireContext(), android.R.color.white))
        }

        return view
    }

    private fun fillFlightDetails(flightItem: FlightItem) {
        // Uzupełnij widok danymi o locie
        Picasso.get().load(flightItem.logo).into(tvCompanyLogo)
        tvCompanyNameTextView.text = flightItem.companyName
        tvPrice.text = "Price: ${flightItem.price} €"
        tvOrigin.text = "Origin: ${flightItem.origin}"
        tvDestination.text = "Destination: ${flightItem.destination}"
        tvDepartment.text = "Department: ${flightItem.departure}"
        tvArrival.text = "Arrival: ${flightItem.arrival}"
        tvUrl = flightItem.url
        tvDuration.text = "Duration: ${flightItem.duration} minutes"
        tvInfo.text = "Airports: ${flightItem.info}"
    }

    private fun insertFlightToHistory(flightItem: FlightItem) {
        val navView = (activity as MainActivity).findViewById<NavigationView>(R.id.nav_view)
        val headerView = navView.getHeaderView(0)
        val email = headerView.findViewById<TextView>(R.id.subtitleTextView).text.toString()

        lifecycleScope.launch(Dispatchers.Main) {
            val appDatabase: AppDatabase = AppDatabase.getInstance(requireContext())

            val historyDao: HistoryDao = appDatabase.historyDao()
            val userId = userRepository.getUserByEmail(email)!!.id

            withContext(Dispatchers.IO) {
                // Check if a flight with the same name already exists
                val existingFlight = historyDao.getFlightByName(userId, flightItem.origin,
                    flightItem.destination, flightItem.companyName)

                if (existingFlight != null) {
                    // Update existing flight entry
                    existingFlight.apply {
                        price = flightItem.price
                        origin = flightItem.origin
                        destination = flightItem.destination
                        companyName = flightItem.companyName
                        departure = flightItem.departure
                        arrival = flightItem.arrival
                        url = flightItem.url
                        logo = flightItem.logo
                        info = flightItem.info
                        duration = flightItem.duration
                        timestamp = System.currentTimeMillis()
                    }

                    CoroutineScope(Dispatchers.IO).launch {
                        historyDao.updateFlight(existingFlight)
                    }
                } else {
                    // Insert a new flight entry
                    val newFlightHistory = FlightHistory(
                        userId = userId,
                        price = flightItem.price,
                        origin = flightItem.origin,
                        destination = flightItem.destination,
                        companyName = flightItem.companyName,
                        departure = flightItem.departure,
                        arrival = flightItem.arrival,
                        url = flightItem.url,
                        logo = flightItem.logo,
                        info = flightItem.info,
                        duration = flightItem.duration,
                        timestamp = System.currentTimeMillis()
                    )

                    CoroutineScope(Dispatchers.IO).launch {
                        historyDao.insertFlight(newFlightHistory)
                    }
                }
            }
            Log.e("FlightDetails", "Dodano itemka!")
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
