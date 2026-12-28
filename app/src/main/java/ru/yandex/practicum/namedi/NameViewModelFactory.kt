package ru.yandex.practicum.namedi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * Фабрика нужна, чтобы система создавала NameViewModel с переданной зависимостью
 * и при этом сохраняла её в ViewModelStore при смене конфигурации (повороте экрана).
 */
class NameViewModelFactory(
    private val nameRepository: NameRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NameViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NameViewModel(nameRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
