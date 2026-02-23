package com.example.billspiliter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.billspiliter.data.Trip
import java.text.SimpleDateFormat
import java.util.*

class TripAdapter(
    private val onTripClick: (Trip) -> Unit,
    onDeleteClick: (Trip) -> Unit
) : ListAdapter<Trip, TripAdapter.TripViewHolder>(TripDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TripViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_trip_card, parent, false)
        return TripViewHolder(view)
    }

    override fun onBindViewHolder(holder: TripViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TripViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tripName: TextView = itemView.findViewById(R.id.textViewTripName)
        private val membersCount: TextView = itemView.findViewById(R.id.textViewMembersCount)
        private val dateTime: TextView = itemView.findViewById(R.id.textViewDateTime)

        fun bind(trip: Trip) {
            tripName.text = trip.name
            membersCount.text = "👥 ${trip.membersCount} members"

            // Convert timestamp to readable date
            val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            val date = Date(trip.createdAt)
            dateTime.text = "📅 ${sdf.format(date)}"

            itemView.setOnClickListener { onTripClick(trip) }
        }
    }

    class TripDiffCallback : DiffUtil.ItemCallback<Trip>() {
        override fun areItemsTheSame(oldItem: Trip, newItem: Trip): Boolean =
            oldItem.tripId == newItem.tripId

        override fun areContentsTheSame(oldItem: Trip, newItem: Trip): Boolean =
            oldItem == newItem
    }
}
