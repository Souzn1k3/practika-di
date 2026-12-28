package ru.yandex.practicum.namedi

import android.app.Application

/**
 * Точка хранения контейнера зависимостей уровня приложения.
 * Живёт, пока жив процесс приложения.
 */
class NameApp : Application() {
    val appContainer: AppContainer by lazy { AppContainer() }
}
