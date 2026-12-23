package com.example.core.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.feature.cloud.CloudLibraryViewModel
import com.example.feature.gamecompanion.GameCompanionViewModel
import com.example.feature.home.HomeHubViewModel
import com.example.feature.library.LocalLibraryViewModel
import com.example.feature.retroachievements.RetroAchievementsViewModel
import com.example.feature.settings.SettingsViewModel
import com.example.feature.shell.ShellViewModel

/**
 * Single constructor-injected factory creating all dedicated feature ViewModels from [AppContainer].
 */
class KoreViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ShellViewModel::class.java) -> ShellViewModel(container) as T
            modelClass.isAssignableFrom(LocalLibraryViewModel::class.java) -> LocalLibraryViewModel(container) as T
            modelClass.isAssignableFrom(CloudLibraryViewModel::class.java) -> CloudLibraryViewModel(container) as T
            modelClass.isAssignableFrom(RetroAchievementsViewModel::class.java) -> RetroAchievementsViewModel(container) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container) as T
            modelClass.isAssignableFrom(GameCompanionViewModel::class.java) -> GameCompanionViewModel(container) as T
            modelClass.isAssignableFrom(HomeHubViewModel::class.java) -> HomeHubViewModel(container) as T
            else -> throw IllegalArgumentException("Unknown KoreDS ViewModel class: ${modelClass.name}")
        }
    }
}
