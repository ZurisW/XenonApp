package com.example.myapplication.ui.home

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import com.example.myapplication.R

class HomeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_home, container, false)
        val homeViewModel =
            ViewModelProvider(this)[HomeViewModel::class.java]

        val flightButton = view.findViewById<LinearLayout>(R.id.flight_button)
        val hotelButton = view.findViewById<LinearLayout>(R.id.hotel_button)
        val carButton = view.findViewById<LinearLayout>(R.id.car_button)
        val mapButton = view.findViewById<LinearLayout>(R.id.map_button)
        val bookAllButton = view.findViewById<LinearLayout>(R.id.bookall_button)

        flightButton.setOnClickListener {
            findNavController().safelyNavigate(R.id.nav_flights)
        }

        hotelButton?.setOnClickListener {
            findNavController().safelyNavigate(R.id.nav_hotels)
        }

        carButton?.setOnClickListener {
            findNavController().safelyNavigate(R.id.nav_cars)
        }

        mapButton?.setOnClickListener {
            findNavController().safelyNavigate(R.id.nav_maps)
        }

        bookAllButton?.setOnClickListener {
            val bundle = Bundle()
            bundle.putBoolean("bookAll", true)
            findNavController().safelyNavigate(R.id.nav_flights, bundle)
        }

        return view
    }

    private fun NavController.safelyNavigate(@IdRes resId: Int, args: Bundle? = null) =
        try { navigate(resId, args) }
        catch (e: Exception) { Log.d("HomeFragmnet", "$e") }
}
