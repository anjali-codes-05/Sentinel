package com.alexa.sentinel

import android.app.Application
import com.alexa.sentinel.data.local.PreferencesRepository
import com.alexa.sentinel.data.local.SentinelDatabase
import com.alexa.sentinel.data.ocr.OcrTextExtractor
import com.alexa.sentinel.data.repository.EducationRepository
import com.alexa.sentinel.data.repository.ScanHistoryRepository
import com.alexa.sentinel.domain.engine.ScamDetectionEngine

class AppContainer(application: Application) {
    private val database by lazy { SentinelDatabase.getInstance(application) }

    val preferencesRepository by lazy { PreferencesRepository(application) }
    val scanHistoryRepository by lazy { ScanHistoryRepository(database.scanHistoryDao()) }
    val educationRepository by lazy { EducationRepository() }
    val detectionEngine by lazy { ScamDetectionEngine() }
    val ocrTextExtractor by lazy { OcrTextExtractor(application) }
}

class SentinelApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
