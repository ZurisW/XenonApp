package com.example.myapplication.ui.cars

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.ui.flights.FlightItem
import com.example.myapplication.ui.flights.FlightListAdapter
import com.squareup.picasso.Picasso

class CarListAdapter(
    private val carList: List<CarItem>,
    private val carItemClickListener: CarItemClickListener
) : RecyclerView.Adapter<CarListAdapter.CarViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.car_item, parent, false)
        return CarViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
        val currentItem = carList[position]
        holder.carNameTextView.text = currentItem.carName
        holder.priceTextView.text = "Price: " + currentItem.price + " € per day"
//        holder.seatNumberTextView.text = "Seats: " + currentItem.seatNumber
        holder.originTextView.text = currentItem.origin
//        holder.carStarsTextView.text = currentItem.stars
        holder.carCompanyNameTextView.text = currentItem.companyName
        holder.destinationTextView.text = currentItem.destination.takeIf { it.isNotBlank() } ?: "-"


        Picasso.get()
            .load(currentItem.carImg)
            .into(holder.logo)

        holder.websiteButton.setOnClickListener {
            carItemClickListener.onCarItemClick(currentItem)
        }
    }

    override fun getItemCount() = carList.size

    class CarViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val carNameTextView: TextView = itemView.findViewById(R.id.carNameTextView)
//        val seatNumberTextView: TextView = itemView.findViewById(R.id.seatNumberTextView)
//        val carStarsTextView: TextView = itemView.findViewById(R.id.carStarsTextView)
        val priceTextView: TextView = itemView.findViewById(R.id.carPriceTextView)
        val originTextView: TextView = itemView.findViewById(R.id.carOriginTextView)
        val carCompanyNameTextView: TextView = itemView.findViewById(R.id.carCompanyNameTextView)
        val destinationTextView: TextView = itemView.findViewById(R.id.carDestinationTextView)
//        val pickUpTimeTextView: TextView = itemView.findViewById(R.id.carPickUpTimeTextView)
        val logo: ImageView = itemView.findViewById(R.id.companyLogo)
        val websiteButton: Button = itemView.findViewById(R.id.websiteButton)
    }

    interface CarItemClickListener {
        fun onCarItemClick(carItem: CarItem)
    }
}
