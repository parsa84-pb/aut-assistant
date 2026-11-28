package ir.aut.foodnotifier.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.aut.foodnotifier.AutFoodApp
import kotlinx.coroutines.flow.StateFlow

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AutFoodApp

    val controller: AutFoodController = AutFoodController(
        scope = viewModelScope,
        prefs = app.securePrefs,
        repository = app.foodRepository,
        coursesRepository = app.coursesRepository,
        platform = app.platformBridge
    )

    val uiState: StateFlow<MainUiState> = controller.uiState
    val updateState: StateFlow<UpdateUiState> = controller.updateState
}
