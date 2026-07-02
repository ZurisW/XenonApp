package com.example.myapplication.ui.hotels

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

class HotelListAdapter(
    private val hotelList: List<HotelItem>,
    private val hotelItemClickListener: HotelItemClickListener
) : RecyclerView.Adapter<HotelListAdapter.HotelViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HotelViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.hotel_item, parent, false)
        return HotelViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: HotelViewHolder, position: Int) {
        val currentItem = hotelList[position]
        holder.nameTextView.text = currentItem.name
        holder.priceTextView.text = currentItem.price
//        holder.ratingWordTextView.text = "Tripadv rating: ${currentItem.ratingWord}"
        holder.ratingTextView.text = "Tripadv score: ${currentItem.rating}"
        holder.starsTextView.text = "${currentItem.stars} stars"

        Picasso.get()
            .load(currentItem.image)
            .into(holder.image)

        holder.websiteButtonHotel.setOnClickListener {
            hotelItemClickListener.onHotelItemClick(currentItem)
        }
    }

    override fun getItemCount() = hotelList.size

    class HotelViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val nameTextView: TextView = itemView.findViewById(R.id.nameTextView)
        val priceTextView: TextView = itemView.findViewById(R.id.priceHotelTextView)
        val starsTextView: TextView = itemView.findViewById(R.id.starsTextView)
        val ratingTextView: TextView = itemView.findViewById(R.id.ratingTextView)
//        val ratingWordTextView: TextView = itemView.findViewById(R.id.ratingWordTextView)
        val image: ImageView = itemView.findViewById(R.id.hotelImage)
        val websiteButtonHotel: Button = itemView.findViewById(R.id.websiteButtonHotel)
    }

    interface HotelItemClickListener {
        fun onHotelItemClick(hotelItem: HotelItem)
    }
}
