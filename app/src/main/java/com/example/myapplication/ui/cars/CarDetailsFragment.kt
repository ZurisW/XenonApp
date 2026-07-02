package com.example.myapplication.ui.cars

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.ui.database.*
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView
import com.squareup.picasso.Picasso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CarDetailsFragment : Fragment() {

    private lateinit var userRepository: UserRepository

    private lateinit var tvcCarName: TextView
    private lateinit var tvcSeatNumber: TextView
    private lateinit var tvcCarImg: ImageView
    private lateinit var tvcPrice: TextView
    private lateinit var tvcOrigin: TextView
    private lateinit var tvcDestination: TextView
    private lateinit var tvcCompanyName: TextView
    private lateinit var tvcStars: TextView
    private lateinit var btnGoToWebsite: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_car_details, container, false)

        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                requireActivity().supportFragmentManager.popBackStack("carsFragmentBackStack", FragmentManager.POP_BACK_STACK_INCLUSIVE)
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)
        userRepository = UserRepository(AppDatabase.getInstance(requireContext()).userDao())

        tvcCarName = view.findViewById(R.id.tvcCarName)
        tvcSeatNumber = view.findViewById(R.id.tvcSeatNumber)
        tvcCarImg = view.findViewById(R.id.tvcCarImg)
        tvcPrice = view.findViewById(R.id.tvcPrice)
        tvcOrigin = view.findViewById(R.id.tvcOrigin)
        tvcDestination = view.findViewById(R.id.tvcDestination)
        tvcCompanyName = view.findViewById(R.id.tvcCompanyName)
        tvcStars = view.findViewById(R.id.tvcStars)
        btnGoToWebsite = view.findViewById(R.id.tvcBtnGoToWebsite)

        val carData = arguments?.getParcelable<CarItem>("carItem")
        carData?.let {
            fillCarDetails(it)
        }

        val bookAll = arguments?.getBoolean("bookAll")

        // Dodaj obsługę przycisku
        btnGoToWebsite.setOnClickListener {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(carData?.dplnk))
            startActivity(intent)
        }

        btnGoToWebsite.setOnClickListener {
            if(isLogged()) {
                val carData = arguments?.getParcelable("carItem") as? CarItem
                carData?.let {
                    insertCarToHistory(it)
                }
            }

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(carData?.dplnk))
            startActivity(intent)

            if (bookAll == true) {
                val bundle = Bundle()
                bundle.putBoolean("bookAll", false)

                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Thank you for your bookings!")
                    .setMessage("We appreciate your reservations. Wishing you an enjoyable travel experience with us!")
                    .setPositiveButton("OK") { dialog, _ ->
                        dialog.dismiss()
                        findNavController().navigate(R.id.nav_home)
                    }
                    .show()
            }
        }

        if(!isDarkMode()){
            val relativeLayout = view?.findViewById<RelativeLayout>(R.id.car_details_container)
            relativeLayout?.setBackgroundColor(ContextCompat.getColor(requireContext(), android.R.color.white))
        }

        return view
    }

    private fun fillCarDetails(carItem: CarItem) {
        // Uzupełnij widok danymi o samochodzie
        tvcCarName.text = carItem.carName
        tvcSeatNumber.text = "Seats: ${carItem.seatNumber}"
        Picasso.get().load(carItem.carImg).into(tvcCarImg)
        tvcPrice.text = "Price: ${carItem.price} € per day"
        tvcOrigin.text = "Car Pick Up Location: ${carItem.origin}"
        tvcDestination.text = "Car Drop Off Location: ${carItem.destination.takeIf { it.isNotBlank() } ?: "-"}"
        tvcCompanyName.text = "Company: ${carItem.companyName}"
        tvcStars.text = "Stars: ${carItem.stars}"
    }

    private fun insertCarToHistory(carItem: CarItem) {
        val navView = (activity as MainActivity).findViewById<NavigationView>(R.id.nav_view)
        val headerView = navView.getHeaderView(0)
        val email = headerView.findViewById<TextView>(R.id.subtitleTextView).text.toString()

        lifecycleScope.launch(Dispatchers.Main) {
            val appDatabase: AppDatabase = AppDatabase.getInstance(requireContext())

            val historyDao: HistoryDao = appDatabase.historyDao()
            val userId = userRepository.getUserByEmail(email)!!.id

            withContext(Dispatchers.IO) {
                // Check if a car with the same name already exists
                val existingCar = historyDao.getCarByName(userId, carItem.carName, carItem.companyName, carItem.origin)

                if (existingCar != null) {
                    // Update existing car entry
                    existingCar.apply {
                        carName = carItem.carName
                        seatNumber = carItem.seatNumber
                        carImg = carItem.carImg
                        price = carItem.price
                        origin = carItem.origin
                        destination = carItem.destination
                        companyName = carItem.companyName
                        dplnk = carItem.dplnk
                        stars = carItem.stars
                        timestamp = System.currentTimeMillis()
                    }

                    CoroutineScope(Dispatchers.IO).launch {
                        historyDao.updateCar(existingCar)
                    }
                } else {
                    // Insert a new car entry
                    val newCarHistory = CarHistory(
                        userId = userId,
                        carName = carItem.carName,
                        seatNumber = carItem.seatNumber,
                        carImg = carItem.carImg,
                        price = carItem.price,
                        origin = carItem.origin,
                        destination = carItem.destination,
                        companyName = carItem.companyName,
                        dplnk = carItem.dplnk,
                        stars = carItem.stars,
                        timestamp = System.currentTimeMillis()
                    )

                    CoroutineScope(Dispatchers.IO).launch {
                        historyDao.insertCar(newCarHistory)
                    }
                }
            }
            Log.e("CarDetails", "Dodano itemka!")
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
