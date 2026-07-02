package com.example.myapplication.ui.history

// HistoryAdapter.kt
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.ui.cars.CarItem
import com.example.myapplication.ui.cars.CarListAdapter
import com.example.myapplication.ui.database.CarHistory
import com.example.myapplication.ui.database.FlightHistory
import com.example.myapplication.ui.database.HistoryDao
import com.example.myapplication.ui.database.HotelHistory
import com.example.myapplication.ui.flights.FlightItem
import com.example.myapplication.ui.flights.FlightListAdapter
import com.example.myapplication.ui.hotels.HotelItem
import com.example.myapplication.ui.hotels.HotelListAdapter
import com.squareup.picasso.Picasso

class HistoryAdapter(private val flightItemClickListener: FlightListAdapter.FlightItemClickListener,
                     private val hotelItemClickListener: HotelListAdapter.HotelItemClickListener,
                     private val carItemClickListener: CarListAdapter.CarItemClickListener) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_FLIGHT = 1
        private const val TYPE_HOTEL = 2
        private const val TYPE_CAR = 3
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_FLIGHT -> FlightViewHolder(inflater.inflate(R.layout.flight_item, parent, false))
            TYPE_HOTEL -> HotelViewHolder(inflater.inflate(R.layout.hotel_item, parent, false))
            TYPE_CAR -> CarViewHolder(inflater.inflate(R.layout.car_item, parent,false))
            else -> throw IllegalArgumentException("Unknown view type")
        }
    }

    private val items = mutableListOf<Any>()

    fun addItem(item: Any) {
        items.add(item)
        notifyItemInserted(items.size - 1)
    }

    fun setItems(items: List<Any>) {
        this.items.clear()
        this.items.addAll(items)
        notifyDataSetChanged()
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = items[position]
        when (holder) {
            is FlightViewHolder -> holder.bind(item as FlightItem, flightItemClickListener)
            is HotelViewHolder -> holder.bind(item as HotelItem, hotelItemClickListener)
            is CarViewHolder -> holder.bind(item as CarItem, carItemClickListener)
        }
    }

    override fun getItemCount(): Int = items.size

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is FlightItem -> TYPE_FLIGHT
            is HotelItem -> TYPE_HOTEL
            is CarItem -> TYPE_CAR
            is FlightHistory -> TYPE_FLIGHT
            is HotelHistory -> TYPE_HOTEL
            is CarHistory -> TYPE_CAR
            else -> throw IllegalArgumentException("Unknown item type")
        }
    }

    class FlightViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val priceTextView: TextView = itemView.findViewById(R.id.flightPriceTextView)
        private val originTextView: TextView = itemView.findViewById(R.id.flightNameTextView)
        private val airlineTextView: TextView =
            itemView.findViewById(R.id.flightCompanyNameTextView)
        private val destinationTextView: TextView =
            itemView.findViewById(R.id.flightDestinationTextView)
        private val departureTextView: TextView = itemView.findViewById(R.id.departureDateTextView)
        private val arrivalTextView: TextView = itemView.findViewById(R.id.arrivalDateTextView)
//        private val infoTextView: TextView = itemView.findViewById(R.id.tvInfo)
        private val logo: ImageView = itemView.findViewById(R.id.companyLogo)
        private val websiteButton: Button = itemView.findViewById(R.id.websiteButton)

        fun bind(
            item: FlightItem,
            flightItemClickListener: FlightListAdapter.FlightItemClickListener
        ) {
            priceTextView.text = "Price: " + item.price + "€"
            originTextView.text = item.origin
            destinationTextView.text = item.destination
            departureTextView.text = "Dep: " + item.departure
            arrivalTextView.text = "Arr: " + item.arrival
            airlineTextView.text = item.companyName
//            infoTextView.text = item.info

            Picasso.get()
                .load(item.logo)
                .into(logo)

            // Set up click listener for the button or perform any other binding logic
            websiteButton.setOnClickListener {
                flightItemClickListener.onFlightItemClick(item)
            }
        }
    }

    class HotelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val nameTextView: TextView = itemView.findViewById(R.id.nameTextView)
        val priceTextView: TextView = itemView.findViewById(R.id.priceHotelTextView)
        val starsTextView: TextView = itemView.findViewById(R.id.starsTextView)
        val ratingTextView: TextView = itemView.findViewById(R.id.ratingTextView)
//        val ratingWordTextView: TextView = itemView.findViewById(R.id.ratingWordTextView)
        val image: ImageView = itemView.findViewById(R.id.hotelImage)
        val websiteButtonHotel: Button = itemView.findViewById(R.id.websiteButtonHotel)

        fun bind(item: HotelItem, hotelItemClickListener: HotelListAdapter.HotelItemClickListener) {
            nameTextView.text = item.name
            priceTextView.text = item.price
            starsTextView.text = "${item.stars} stars"
            ratingTextView.text = "Tripadv score: ${item.rating}"
//            ratingWordTextView.text = "Tripadv rating: ${item.ratingWord}"

            Picasso.get()
                .load(item.image)
                .into(image)

            websiteButtonHotel.setOnClickListener {
                hotelItemClickListener.onHotelItemClick(item)
            }
        }
    }

    class CarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val carNameTextView: TextView = itemView.findViewById(R.id.carNameTextView)
        val priceTextView: TextView = itemView.findViewById(R.id.carPriceTextView)
        val originTextView: TextView = itemView.findViewById(R.id.carOriginTextView)
        val carCompanyNameTextView: TextView = itemView.findViewById(R.id.carCompanyNameTextView)
        val destinationTextView: TextView = itemView.findViewById(R.id.carDestinationTextView)
        val logo: ImageView = itemView.findViewById(R.id.companyLogo)
        val websiteButton: Button = itemView.findViewById(R.id.websiteButton)

        fun bind(item: CarItem, carItemClickListener: CarListAdapter.CarItemClickListener) {
            carNameTextView.text = item.carName
            priceTextView.text = "Price: ${item.price} € per day"
            originTextView.text = item.origin
            carCompanyNameTextView.text = item.companyName
            destinationTextView.text = item.destination.takeIf { it.isNotBlank() } ?: "-"

            Picasso.get()
                .load(item.carImg)
                .into(logo)

            websiteButton.setOnClickListener {
                carItemClickListener.onCarItemClick(item)
            }
        }
    }
}
