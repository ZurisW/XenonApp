package com.example.myapplication.ui.flights

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.squareup.picasso.Picasso

class FlightListAdapter(
    private val flightList: List<FlightItem>,
    private val flightItemClickListener: FlightItemClickListener
) : RecyclerView.Adapter<FlightListAdapter.FlightViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FlightViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.flight_item, parent, false)
        return FlightViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: FlightViewHolder, position: Int) {
        val currentItem = flightList[position]
        holder.priceTextView.text = "Price: " + currentItem.price + "€"
        holder.originTextView.text = currentItem.origin
        holder.destinationTextView.text = currentItem.destination
        holder.departureTextView.text = "Dep: " + currentItem.departure
        holder.arrivalTextView.text = "Arr: " + currentItem.arrival
        holder.airlineTextView.text = currentItem.companyName

        Picasso.get()
            .load(currentItem.logo)
            .into(holder.logo)

//        holder.websiteButton.setOnClickListener {
//            onItemClick(currentItem.url)
//        }
        holder.websiteButton.setOnClickListener {
            flightItemClickListener.onFlightItemClick(currentItem)
        }
    }

    override fun getItemCount() = flightList.size

    class FlightViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val priceTextView: TextView = itemView.findViewById(R.id.flightPriceTextView)
        val originTextView: TextView = itemView.findViewById(R.id.flightNameTextView)
        val airlineTextView: TextView = itemView.findViewById(R.id.flightCompanyNameTextView)
        val destinationTextView: TextView = itemView.findViewById(R.id.flightDestinationTextView)
        val departureTextView: TextView = itemView.findViewById(R.id.departureDateTextView)
        val arrivalTextView: TextView = itemView.findViewById(R.id.arrivalDateTextView)
        val logo: ImageView = itemView.findViewById(R.id.companyLogo)
        val websiteButton: Button = itemView.findViewById(R.id.websiteButton)
    }

    interface FlightItemClickListener {
        fun onFlightItemClick(flightItem: FlightItem)
    }
}
