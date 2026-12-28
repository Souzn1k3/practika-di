package ru.yandex.practicum.namedi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Настоящий Android ViewModel: хранится в ViewModelStore и переживает поворот экрана.
 * Зависимость (NameRepository) передаётся извне через конструктор.
 */
class NameViewModel(
    private val nameRepository: NameRepository
) : ViewModel() {

    private val _name = MutableStateFlow(nameRepository.getInitialName())
    val name: StateFlow<String> = _name.asStateFlow()

    fun changeName(newName: String) {
        _name.value = newName
        nameRepository.saveName(newName)
    }
}
