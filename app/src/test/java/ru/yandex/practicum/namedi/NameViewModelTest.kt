package ru.yandex.practicum.namedi

import org.junit.Assert.assertEquals
import org.junit.Test

class NameViewModelTest {

    @Test
    fun initialName_comesFromInjectedRepository() {
        val repository = FakeNameRepository(initialName = "Стартовое имя")
        val viewModel = NameViewModel(repository)

        assertEquals("Стартовое имя", viewModel.name.value)
    }

    @Test
    fun changeName_updatesNameStateFlow() {
        val viewModel = NameViewModel(FakeNameRepository())

        viewModel.changeName("Анна")

        assertEquals("Анна", viewModel.name.value)
    }

    @Test
    fun changeName_savesNewNameIntoInjectedRepository() {
        val repository = FakeNameRepository()
        val viewModel = NameViewModel(repository)

        viewModel.changeName("Иван")
        viewModel.changeName("Пётр")

        assertEquals(listOf("Иван", "Пётр"), repository.savedNames)
        assertEquals("Пётр", repository.getInitialName())
    }

    @Test
    fun recreatingViewModelWithSameRepository_restoresLastName() {
        val sharedRepository = InMemoryNameRepository()
        val firstViewModel = NameViewModel(sharedRepository)
        firstViewModel.changeName("Мария")

        // Моделируем создание нового ViewModel с тем же экземпляром зависимости.
        val recreatedViewModel = NameViewModel(sharedRepository)

        assertEquals("Мария", recreatedViewModel.name.value)
    }

    @Test
    fun viewModelsWithDifferentRepositories_doNotAffectEachOther() {
        val firstViewModel = NameViewModel(FakeNameRepository())
        val secondViewModel = NameViewModel(FakeNameRepository())

        firstViewModel.changeName("Олег")

        assertEquals("Олег", firstViewModel.name.value)
        assertEquals("", secondViewModel.name.value)
    }

    @Test
    fun factory_createsViewModelUsingProvidedRepository() {
        val repository = FakeNameRepository(initialName = "Фабрика")
        val factory = NameViewModelFactory(repository)

        val viewModel = factory.create(NameViewModel::class.java)
        assertEquals("Фабрика", viewModel.name.value)

        viewModel.changeName("Новое значение")
        assertEquals("Новое значение", repository.getInitialName())
    }

    private class FakeNameRepository(
        private var initialName: String = ""
    ) : NameRepository {
        val savedNames = mutableListOf<String>()

        override fun getInitialName(): String = initialName

        override fun saveName(name: String) {
            savedNames.add(name)
            initialName = name
        }
    }
}
