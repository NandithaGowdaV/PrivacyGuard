package com.privacyguard.app.ui.screens.reports

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.privacyguard.app.PrivacyGuardApp
import com.privacyguard.app.data.database.entities.IncidentReportEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class ReportsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = getApplication<PrivacyGuardApp>().scanRepository

    val reports: StateFlow<List<IncidentReportEntity>> = repository.observeReports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
