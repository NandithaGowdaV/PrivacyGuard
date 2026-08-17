package com.privacyguard.app.ui.screens.results

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.privacyguard.app.PrivacyGuardApp
import com.privacyguard.app.data.repository.SessionDetail
import com.privacyguard.app.reports.PdfExporter
import com.privacyguard.app.reports.ReportGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ResultsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = getApplication<PrivacyGuardApp>().scanRepository

    private val _detail = MutableStateFlow<SessionDetail?>(null)
    val detail: StateFlow<SessionDetail?> = _detail

    private val _savedPdfPath = MutableStateFlow<String?>(null)
    val savedPdfPath: StateFlow<String?> = _savedPdfPath

    fun load(sessionId: Long) {
        viewModelScope.launch {
            _detail.value = repository.getSessionDetail(sessionId)
        }
    }

    fun saveReport(notes: String) {
        val d = _detail.value ?: return
        viewModelScope.launch {
            val content = ReportGenerator.build(d, notes)
            val file = PdfExporter.export(getApplication(), content)
            repository.saveIncidentReport(d.session.id, content.incidentCode, notes, file.absolutePath)
            _savedPdfPath.value = file.absolutePath
        }
    }
}
