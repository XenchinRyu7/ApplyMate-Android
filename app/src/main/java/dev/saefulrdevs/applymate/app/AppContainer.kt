package dev.saefulrdevs.applymate.app

import android.content.Context
import dev.saefulrdevs.applymate.data.repositories.JsonApplicationRepository
import dev.saefulrdevs.applymate.domain.repositories.ApplicationRepository
import dev.saefulrdevs.applymate.presentation.viewmodel.ApplicationViewModel
import java.io.File

class AppContainer(context: Context) {
    private val storageFile = File(context.filesDir, "applications.json")
    val repository: ApplicationRepository = JsonApplicationRepository(storageFile)
    val viewModel: ApplicationViewModel = ApplicationViewModel(repository = repository)
}
