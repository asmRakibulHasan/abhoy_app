package com.example.abhoy.ui.history

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.abhoy.AbhoyApplication
import com.example.abhoy.data.EventOrder
import com.example.abhoy.data.HistoryEvent
import com.example.abhoy.data.ordered
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    var order by mutableStateOf(EventOrder.All)

    /** Null until the first read finishes. */
    private var stored by mutableStateOf<List<HistoryEvent>?>(null)
    val events get() = stored?.ordered(order)

    init {
        viewModelScope.launch {
            (application as AbhoyApplication).historyDao.events().collect { stored = it }
        }
    }
}
