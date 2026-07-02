package com.example.myapplication.ui.flights

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class FlightsViewModel : ViewModel() {

    private val _text = MutableLiveData<String>().apply {
        value = "This is flights Fragment"
    }
    val text: LiveData<String> = _text
}