package com.greencare.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.greencare.data.repository.BotanicalRepository
import com.greencare.service.PhotoTransferProgressBus
import com.greencare.service.PhotoTransferService
import com.greencare.service.PhotoTransferState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class IdentificationViewModel(
    application: Application,
    @Suppress("unused") private val botanicalRepository: BotanicalRepository
) : AndroidViewModel(application) {

    private val _selectedPhotoPath = MutableStateFlow<String?>(null)
    val selectedPhotoPath: StateFlow<String?> = _selectedPhotoPath.asStateFlow()

    private val _selectedOrgan = MutableStateFlow("Feuille")
    val selectedOrgan: StateFlow<String> = _selectedOrgan.asStateFlow()

    val transferState: StateFlow<PhotoTransferState> = PhotoTransferProgressBus.state

    fun setPhotoPath(path: String) {
        _selectedPhotoPath.value = path
        PhotoTransferProgressBus.reset()
    }

    fun setOrgan(organ: String) {
        _selectedOrgan.value = organ
    }

    fun startPhotoTransferAndIdentify() {
        val path = _selectedPhotoPath.value ?: return
        PhotoTransferService.startTransfer(
            context = getApplication(),
            photoPath = path,
            organ = _selectedOrgan.value
        )
    }
}
