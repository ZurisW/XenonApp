package com.example.myapplication.ui.history

import android.os.Bundle
import android.util.Log
import android.view.*
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.ui.cars.CarDetailsFragment
import com.example.myapplication.ui.cars.CarItem
import com.example.myapplication.ui.cars.CarListAdapter
import com.example.myapplication.ui.database.*
import com.example.myapplication.ui.flights.FlightDetailsFragment
import com.example.myapplication.ui.flights.FlightItem
import com.example.myapplication.ui.flights.FlightListAdapter
import com.example.myapplication.ui.hotels.HotelDetailsFragment
import com.example.myapplication.ui.hotels.HotelItem
import com.example.myapplication.ui.hotels.HotelListAdapter
import com.google.android.material.navigation.NavigationView

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.sql.SQLException

class HistoryFragment : Fragment(),
    FlightListAdapter.FlightItemClickListener,
    HotelListAdapter.HotelItemClickListener,
    CarListAdapter.CarItemClickListener {

    private lateinit var historyRecyclerView: RecyclerView
    private lateinit var historyAdapter: HistoryAdapter
    private lateinit var userRepository: UserRepository
    private lateinit var historyRepository: HistoryRepository
    private lateinit var emptyHistoryView: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val root = inflater.inflate(R.layout.fragment_history, container, false)

        userRepository = UserRepository(AppDatabase.getInstance(requireContext()).userDao())
        historyRepository = HistoryRepository(AppDatabase.getInstance(requireContext()).historyDao())
        emptyHistoryView = root.findViewById(R.id.emptyHistoryView)

        (activity as MainActivity?)!!.supportActionBar

        // Inicjalizacja RecyclerView
        historyRecyclerView = root.findViewById(R.id.historyRecyclerView)
        historyRecyclerView.layoutManager = LinearLayoutManager(context)

        // Initialize click listeners
        val flightItemClickListener = this
        val hotelItemClickListener = this
        val carItemClickListener = this

        // Inicjalizacja adaptera
        historyAdapter = HistoryAdapter(
            flightItemClickListener,
            hotelItemClickListener,
            carItemClickListener
        )
        historyRecyclerView.adapter = historyAdapter

        showAllUsersInLogs()
        showAllHistory()

        setHasOptionsMenu(true)

        // Dodaj przykładowe dane (możesz zastąpić tymi z historii)
//        historyAdapter.addItem(
//            FlightItem("100$", "New York", "Berlin", "Lufthansa", "2024-01-15", "2024-01-16", "https://www.skyscanner.com/", "https://static.leevia.com/images/13622/unprocessed_images/original/pixelart.png?1454500257", "dupacyce -> wadowice", "321 min")
//        )
//
//        historyAdapter.addItem(
//            HotelItem("Hotel XYZ", "200$", "Good", "4.5", 5, "https://static.leevia.com/images/13622/unprocessed_images/original/pixelart.png?1454500257", "https://www.skyscanner.com/homtel", "3 kilosy od biedry", "2015-13-11", "2016-10-13")
//        )
//
//        historyAdapter.addItem(
//            CarItem("Toyota Camry", "5", "https://static.leevia.com/images/13622/unprocessed_images/original/pixelart.png?1454500257", "50$", "Berlin", "Munich", "CarCompany", "https://www.skyscanner.com/auto", "4")
//        )
        // Obsługa kliknięć elementów menu

        return root
    }

    // Click item and return to updated history
    override fun onResume() {
        super.onResume()
        showAllHistory()
    }

    private fun showAllUsersInLogs() {
        lifecycleScope.launch(Dispatchers.Main) {
            val allUsers = userRepository.getAllUsers()
            Log.d("AllUsers", "All Users:")
            allUsers.forEach {
                Log.d("User", "ID: ${it.id}, Username: ${it.username}, Password: ${it.password}, Email: ${it.email}, Avatar: ${it.avatarUrl}, Salt: ${it.salt}")
            }
            Log.d("AllUsers", "------------------------------------------")
        }
    }

    private fun showAllHistory() {
        lifecycleScope.launch(Dispatchers.Main) {
            try {
                val appDatabase: AppDatabase = AppDatabase.getInstance(requireContext())
                val historyDao: HistoryDao = appDatabase.historyDao()

                val navView = (activity as MainActivity).findViewById<NavigationView>(R.id.nav_view)
                val headerView = navView.getHeaderView(0)
                val email = headerView.findViewById<TextView>(R.id.subtitleTextView).text.toString()

                val userId = userRepository.getUserByEmail(email)!!.id

                val hotelItem = historyRepository.getHotelHistoryForUser(userId).map { convertToHotelItem(it) }
                val flightItem = historyRepository.getFlightHistoryForUser(userId).map { convertToFlightItem(it) }
                val carItem = historyRepository.getCarHistoryForUser(userId).map { convertToCarItem(it) }

                // Combine all item lists into a single list
                val allItems: List<Any> = hotelItem + flightItem + carItem

                val sortedItems = allItems.sortedByDescending {
                    when (it) {
                        is HotelItem -> it.timestamp
                        is FlightItem -> it.timestamp
                        is CarItem -> it.timestamp
                        else -> 0L
                    }
                }


                // Set items in the adapter
                historyAdapter.setItems(sortedItems)

                // Check if the list is empty and update the UI accordingly
                if (sortedItems.isEmpty()) {
                    emptyHistoryView.visibility = View.VISIBLE
                } else {
                    // Show the RecyclerView when there are items
                    emptyHistoryView.visibility = View.GONE
                }

                historyAdapter.notifyDataSetChanged()
            } catch (e: Exception) {
                // Tutaj możesz obsłużyć błąd wczytywania rekordu, np. usunięcie z bazy danych
                Log.e("ShowAllHistory", "Error loading history: ${e.message}")

            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_history, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_clear_history -> {
                Log.d("HistoryFragment", "Clear History clicked")
                clearHistory()
                return true
            }
            else -> return super.onOptionsItemSelected(item)
        }
    }

    private fun clearHistory() {
        AlertDialog.Builder(requireContext())
            .setTitle("Clear History")
            .setMessage("Are you sure you want to clear your history?")
            .setPositiveButton("Yes") { _, _ ->
                lifecycleScope.launch {
                    val navView = (activity as MainActivity).findViewById<NavigationView>(R.id.nav_view)
                    val headerView = navView.getHeaderView(0)
                    val email = headerView.findViewById<TextView>(R.id.subtitleTextView).text.toString()

                    val userId = userRepository.getUserByEmail(email)!!.id

                    clearHistoryForUser(userId)
                }
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun clearHistoryForUser(userId: Long) {
        lifecycleScope.launch(Dispatchers.Main) {
            historyRepository.deleteAllHistoryForUser(userId)
        }

        showAllHistory()
    }

    private fun convertToHotelItem(history: HotelHistory): HotelItem {
        return HotelItem(
            name = history.name,
            price = history.price,
            ratingWord = history.ratingWord,
            rating = history.rating,
            stars = history.stars,
            image = history.image,
            url = history.url,
            distance = history.distance,
            checkin = history.checkin,
            checkout = history.checkout,
            timestamp = history.timestamp
        )
    }

    private fun convertToFlightItem(history: FlightHistory): FlightItem {
        return FlightItem(
            price = history.price,
            origin = history.origin,
            destination = history.destination,
            companyName = history.companyName,
            departure = history.departure,
            arrival = history.arrival,
            url = history.url,
            logo = history.logo,
            info = history.info,
            duration = history.duration,
            timestamp = history.timestamp
        )
    }

    private fun convertToCarItem(history: CarHistory): CarItem {
        return CarItem(
            carName = history.carName,
            seatNumber = history.seatNumber,
            carImg = history.carImg,
            price = history.price,
            origin = history.origin,
            destination = history.destination,
            companyName = history.companyName,
            dplnk = history.dplnk,
            stars = history.stars,
            timestamp = history.timestamp
        )
    }

    override fun onCarItemClick(carItem: CarItem) {
        val fragment = CarDetailsFragment()
        val bundle = Bundle()
        bundle.putParcelable("carItem", carItem)
        fragment.arguments = bundle

        val transaction = requireActivity().supportFragmentManager.beginTransaction()
        transaction.add(R.id.history_container, fragment)
        transaction.addToBackStack("carsFragmentBackStack")
        transaction.commit()
    }

    override fun onFlightItemClick(flightItem: FlightItem) {
        val fragment = FlightDetailsFragment()
        val bundle = Bundle()
        bundle.putParcelable("flightItem", flightItem)
        fragment.arguments = bundle

        val transaction = requireActivity().supportFragmentManager.beginTransaction()
        transaction.add(R.id.history_container, fragment)
        transaction.addToBackStack("flightsFragmentBackStack")
        transaction.commit()
    }

    override fun onHotelItemClick(hotelItem: HotelItem) {
        val fragment = HotelDetailsFragment()
        val bundle = Bundle()
        bundle.putParcelable("hotelItem", hotelItem)
        fragment.arguments = bundle

        val transaction = requireActivity().supportFragmentManager.beginTransaction()
        transaction.add(R.id.history_container, fragment)
        transaction.addToBackStack("hotelsFragmentBackStack")
        transaction.commit()
    }
}