package com.example.billspiliter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.billspiliter.data.AppDatabase
import com.example.billspiliter.data.Trip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TripViewModel(application: Application) : AndroidViewModel(application) {

    private val tripDao = AppDatabase.getDatabase(application).tripDao()

    private val _allTrips = MutableStateFlow<List<Trip>>(emptyList())
    val allTrips = _allTrips.asStateFlow()

    init {
        viewModelScope.launch {
            tripDao.getAllTripsFlow().collectLatest {
                _allTrips.value = it
            }
        }
    }

    fun insertTrip(trip: Trip) {
        viewModelScope.launch(Dispatchers.IO) {
            tripDao.insert(trip)
        }
    }

    fun deleteTrip(trip: Trip) {
        viewModelScope.launch(Dispatchers.IO) {
            tripDao.delete(trip)
        }
    }
}
