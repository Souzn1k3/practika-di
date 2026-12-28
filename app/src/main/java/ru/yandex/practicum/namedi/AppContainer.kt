package ru.yandex.practicum.namedi

/**
 * Ручной DI-контейнер без сторонних библиотек.
 * Сам создаёт зависимости и контролирует их время жизни.
 */
class AppContainer {

    // Единый репозиторий на время жизни контейнера (создаётся лениво при первом обращении).
    val nameRepository: NameRepository by lazy { InMemoryNameRepository() }

    // Фабрика создаётся с репозиторием из контейнера, а не внутри ViewModel.
    fun provideNameViewModelFactory(): NameViewModelFactory {
        return NameViewModelFactory(nameRepository)
    }
}
