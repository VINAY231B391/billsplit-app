package com.example.billspiliter.sync

import android.util.Log
import com.example.billspiliter.data.Trip
import com.example.billspiliter.data.TripDao
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.launch

class TripSyncManager(private val tripDao: TripDao) {

    private val database: DatabaseReference =
        FirebaseDatabase.getInstance().getReference("users")

    private val userId: String? = FirebaseAuth.getInstance().currentUser?.uid

    fun syncTripsFromFirebase() {
        userId?.let { uid ->
            database.child(uid).child("trips")
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val trips = snapshot.children.mapNotNull {
                            it.getValue(Trip::class.java)
                        }

                        // ✅ Insert all trips inside coroutine
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                            trips.forEach { trip ->
                                tripDao.insert(trip)
                            }
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Log.e("TripSync", "Firebase sync failed: ${error.message}")
                    }
                })
        }
    }


    fun uploadTripToFirebase(trip: Trip) {
        userId?.let { uid ->
            database.child(uid).child("trips").child(trip.tripId.toString())
                .setValue(trip)
        }
    }
}
