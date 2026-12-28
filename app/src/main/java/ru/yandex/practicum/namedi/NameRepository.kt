package ru.yandex.practicum.namedi

interface NameRepository {
    fun getInitialName(): String
    fun saveName(name: String)
}

class InMemoryNameRepository : NameRepository {
    private var currentName: String = ""

    override fun getInitialName(): String = currentName

    override fun saveName(name: String) {
        currentName = name
    }
}
