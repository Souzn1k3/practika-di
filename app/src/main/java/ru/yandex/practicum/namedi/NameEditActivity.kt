package ru.yandex.practicum.namedi

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

class NameEditActivity : AppCompatActivity() {

    private val appContainer: AppContainer by lazy {
        (application as NameApp).appContainer
    }

    // Зависимость не создаётся напрямую через конструктор в поле Activity.
    // Система создаёт ViewModel через переданную фабрику и хранит её в ViewModelStore.
    private val nameViewModel: NameViewModel by viewModels {
        appContainer.provideNameViewModelFactory()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val name by nameViewModel.name.collectAsState()

            MaterialTheme {
                NameScreen(
                    name = name,
                    onNameChange = { nameViewModel.changeName(it) }
                )
            }
        }
    }
}
