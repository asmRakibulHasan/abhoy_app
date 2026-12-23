package com.example.abhoy.ui.history

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.abhoy.data.EventOrder
import com.example.abhoy.data.ordered
import com.example.abhoy.data.sampleEvents

class HistoryViewModel : ViewModel() {
    var order by mutableStateOf(EventOrder.All)

    val events get() = sampleEvents.ordered(order)
}
