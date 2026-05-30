package com.example

import android.app.Application
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppInfo(
    val packageName: String,
    val name: String,
    val icon: Drawable?
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SettingsRepository(application)
    private val pm: PackageManager = application.packageManager

    val appTheme = repository.appTheme.stateIn(viewModelScope, SharingStarted.Lazily, "dark")
    val extraDimEnabled = repository.extraDimEnabled.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val extraDimIntensity = repository.extraDimIntensity.stateIn(viewModelScope, SharingStarted.Lazily, 0.5f)

    val readingModeEnabled = repository.readingModeEnabled.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val readingModeIntensity = repository.readingModeIntensity.stateIn(viewModelScope, SharingStarted.Lazily, 0.5f)
    
    val batterySaverEnabled = repository.batterySaverEnabled.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val batterySaverIntensity = repository.batterySaverIntensity.stateIn(viewModelScope, SharingStarted.Lazily, 0.8f)

    val globalForceDark = repository.globalForceDark.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val autoSchedule = repository.autoSchedule.stateIn(viewModelScope, SharingStarted.Lazily, false)

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    init {
        loadInstalledApps()
    }

    private fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            val apps = packages.filter { 
                pm.getLaunchIntentForPackage(it.packageName) != null 
            }.map { app ->
                AppInfo(
                    packageName = app.packageName,
                    name = app.loadLabel(pm).toString(),
                    icon = app.loadIcon(pm)
                )
            }.sortedBy { it.name.lowercase() }
            
            _installedApps.value = apps
        }
    }

    fun setAppTheme(theme: String) {
        viewModelScope.launch { repository.setAppTheme(theme) }
    }

    fun setExtraDimEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setExtraDimEnabled(enabled) }
    }

    fun setExtraDimIntensity(intensity: Float) {
        viewModelScope.launch { repository.setExtraDimIntensity(intensity) }
    }

    fun setReadingModeEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setReadingModeEnabled(enabled) }
    }

    fun setReadingModeIntensity(intensity: Float) {
        viewModelScope.launch { repository.setReadingModeIntensity(intensity) }
    }

    fun setBatterySaverEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setBatterySaverEnabled(enabled) }
    }

    fun setBatterySaverIntensity(intensity: Float) {
        viewModelScope.launch { repository.setBatterySaverIntensity(intensity) }
    }

    fun setGlobalForceDark(enabled: Boolean) {
        viewModelScope.launch { repository.setGlobalForceDark(enabled) }
    }

    fun setAutoSchedule(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoSchedule(enabled) }
    }

    // Since we need to read state synchronously in compose for a list gracefully, 
    // we'll provide a way to observe individual app state
    fun observeAppForceDark(packageName: String): StateFlow<Boolean> {
        return repository.appForceDarkEnabled(packageName)
            .stateIn(viewModelScope, SharingStarted.Lazily, false)
    }

    fun toggleAppForceDark(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setAppForceDarkEnabled(packageName, enabled)
        }
    }
}
