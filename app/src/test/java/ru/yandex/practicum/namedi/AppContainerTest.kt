package ru.yandex.practicum.namedi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class AppContainerTest {

    @Test
    fun container_returnsSameRepositoryInstanceWithinOneScope() {
        val container = AppContainer()

        assertSame(container.nameRepository, container.nameRepository)
    }

    @Test
    fun differentContainers_haveIndependentRepositories() {
        val firstContainer = AppContainer()
        val secondContainer = AppContainer()

        assertNotSame(firstContainer.nameRepository, secondContainer.nameRepository)

        firstContainer.nameRepository.saveName("Первый контейнер")
        assertEquals("Первый контейнер", firstContainer.nameRepository.getInitialName())
        assertEquals("", secondContainer.nameRepository.getInitialName())
    }

    @Test
    fun factoryFromContainer_passesSharedRepositoryIntoViewModel() {
        val container = AppContainer()
        val factory = container.provideNameViewModelFactory()

        val viewModel = factory.create(NameViewModel::class.java)
        viewModel.changeName("Сергей")

        assertEquals("Сергей", container.nameRepository.getInitialName())
        assertEquals("Сергей", container.provideNameViewModelFactory().create(NameViewModel::class.java).name.value)
    }
}
