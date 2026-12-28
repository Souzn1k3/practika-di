# Практика с ручным внедрением зависимостей (DI)

Отдельный учебный пример по уроку «Практика с DI» на Kotlin и Jetpack Compose. Приложение выводит на экран поле ввода имени и текст с текущим именем клиента. По условию урока код не переносится в Playlist Maker, а разбирается изолированно.

Проект демонстрирует две ключевые вещи:
1. Передачу зависимостей снаружи без сторонних DI-библиотек (ручной DI).
2. Сохранение введённого имени при повороте экрана за счёт правильного жизненного цикла `ViewModel`.

## Возможности

- Ввод имени в `TextField` с подсказкой `Новое имя`.
- Мгновенное отображение введённого имени в тексте `Имя клиента ...` под полем ввода.
- Сохранение введённого имени после поворота экрана (смены ориентации).
- Ручной DI без Hilt, Dagger и Koin: зависимости собираются вручную в одном явном месте.

## 1. Следует ли исходный код внедрению зависимостей

**Нет, исходный код не следует внедрению зависимостей.**

В `NameEditActivity` зависимость создаётся прямо внутри самой Activity:

```kotlin
private val nameViewModel = NameViewModel()
```

Из-за этого Activity жёстко привязана к конкретному классу `NameViewModel` и к его конструктору без параметров. Если понадобится передавать в ViewModel репозиторий или другой сервис, придётся менять код и `NameViewModel`, и `NameEditActivity`.

Помимо отсутствия DI, в исходном коде есть ещё несколько проблем:

1. **`NameViewModel` не является Android `ViewModel`.** Это обычный Kotlin-класс без наследования от `androidx.lifecycle.ViewModel`. Он не хранится в `ViewModelStore` и не переживает пересоздание Activity.
2. **Состояние хранится в поле Activity.** При повороте экрана система уничтожает старую Activity вместе со всеми её полями и создаёт новую. Новый `NameViewModel()` стартует с пустой строкой.
3. **Наружу открыт изменяемый `MutableStateFlow`.** Любой внешний код может напрямую менять `nameViewModel.name.value`, игнорируя методы ViewModel.
4. **Опечатка в имени метода.** `changName` вместо `changeName`.
5. **Использование `collectAsState()` без привязки к жизненному циклу** (не критично для учебного экрана, но лучше знать про `collectAsStateWithLifecycle`). В проекте оставлен `collectAsState()` как в условии для наглядности сравнения.

### Было и стало (ключевые части)

**Было:** зависимость создаётся внутри Activity, ViewModel переживает только жизнь одного экземпляра Activity.

```kotlin
class NameEditActivity : AppCompatActivity() {
    private val nameViewModel = NameViewModel()
    // ...
}

class NameViewModel() {
    val name = MutableStateFlow("")
    fun changName(newName: String) {
        name.value = newName
    }
}
```

**Стало:** зависимость `NameRepository` передаётся в `NameViewModel` через конструктор, а сам `NameViewModel` создаётся фабрикой, которую передаёт контейнер зависимостей извне Activity.

```kotlin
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
```

В Activity больше нет вызова `NameViewModel()`:

```kotlin
class NameEditActivity : AppCompatActivity() {

    private val appContainer: AppContainer by lazy {
        (application as NameApp).appContainer
    }

    private val nameViewModel: NameViewModel by viewModels {
        appContainer.provideNameViewModelFactory()
    }
    // ...
}
```

## Как устроен ручной DI в проекте

Используются только стандартные классы Android и Kotlin, никаких DI-библиотек.

Цепочка создания и передачи зависимостей:

```text
NameApp (Application)
  └── AppContainer (DI-контейнер, живёт всё время работы приложения)
        ├── создаёт и хранит один NameRepository (InMemoryNameRepository)
        └── создаёт NameViewModelFactory(nameRepository)
              └── передаёт NameViewModelFactory в Activity через by viewModels
                    └── фабрика создаёт NameViewModel(nameRepository)
                          └── хранится в системном ViewModelStore Activity
```

Роль каждого файла:

- `NameRepository` и `InMemoryNameRepository` - абстракция хранения имени и её простая реализация в памяти. ViewModel знает только интерфейс `NameRepository`.
- `AppContainer` - ручной контейнер зависимостей. Именно здесь мы сами решаем, когда и сколько раз создавать объекты. Репозиторий создаётся один раз через `lazy` и переиспользуется.
- `NameViewModelFactory` - реализация `ViewModelProvider.Factory`. Позволяет системному механизму `ViewModelProvider` создавать `NameViewModel` с параметрами конструктора и сохранять его в `ViewModelStore`.
- `NameApp` - класс `Application`, зарегистрированный в `AndroidManifest.xml`. Хранит единственный экземпляр `AppContainer`.
- `NameEditActivity` - получает ViewModel через `by viewModels { ... }` с фабрикой из контейнера и передаёт состояние в Compose.
- `NameScreen` - чистый (stateless) composable-экран, который принимает `name: String` и колбэк `onNameChange: (String) -> Unit`. Благодаря этому экран можно открыть в Compose Preview с любым тестовым именем и проверить отдельно от логики.

### Схема зависимостей

```mermaid
classDiagram
    class NameApp {
        +appContainer
    }
    class AppContainer {
        +nameRepository
        +provideNameViewModelFactory()
    }
    class NameRepository {
        <<interface>>
        +getInitialName()
        +saveName(name)
    }
    class InMemoryNameRepository
    class NameViewModelFactory {
        -nameRepository
        +create(modelClass)
    }
    class NameViewModel {
        -nameRepository
        +name: StateFlow
        +changeName(newName)
    }
    class NameEditActivity

    NameApp --> AppContainer : создаёт и хранит
    AppContainer --> NameRepository : создаёт один экземпляр
    NameRepository <|.. InMemoryNameRepository
    AppContainer --> NameViewModelFactory : передаёт репозиторий
    NameViewModelFactory --> NameViewModel : создаёт с зависимостью
    NameViewModel --> NameRepository : зависит от интерфейса
    NameEditActivity --> NameViewModelFactory : использует фабрику из контейнера
```

### Почему такое решение гибкое

Если захотим хранить имя не в оперативной памяти, а в `SharedPreferences` или базе данных, мы:

1. Напишем новый класс `PreferencesNameRepository : NameRepository`.
2. Поменяем одну строку в `AppContainer`: вернём `PreferencesNameRepository(...)` вместо `InMemoryNameRepository()`.

При этом код `NameViewModel` и `NameEditActivity` менять вообще не придётся.

## 2. Эксперимент: задаём имя и переворачиваем экран

Сценарий эксперимента из условия: запустить приложение, ввести в поле имя (например, `Анна`), повернуть устройство.

### Результат с исходным кодом (до рефакторинга)

**Имя сбрасывается.** На экране снова пустое поле с подсказкой `Новое имя` и надпись `Имя клиента ` без имени.

Почему так происходит - пошагово:
1. При повороте устройства Android меняет конфигурацию (`Configuration`, ориентацию экрана).
2. По умолчанию система уничтожает текущий экземпляр `NameEditActivity` (`onDestroy`) и создаёт новый (`onCreate`).
3. Поле `private val nameViewModel = NameViewModel()` принадлежит конкретному экземпляру Activity. Старая Activity удалена вместе с её полем, а для новой Activity выполняется инициализация поля заново - вызывается `NameViewModel()`.
4. В новом объекте `MutableStateFlow("")` изначально содержит пустую строку. Кроме того, `NameViewModel` в исходнике не наследуется от `androidx.lifecycle.ViewModel`, поэтому Android вообще ничего не знает о необходимости его сохранять.

### Результат после рефакторинга (этот проект)

**Имя сохраняется.** И после поворота в поле остаётся `Анна`, а под ним отображается `Имя клиента Анна `.

Почему теперь работает правильно - пошагово:
1. `NameViewModel` теперь наследуется от `androidx.lifecycle.ViewModel`.
2. Получаем мы его через делегат `by viewModels { appContainer.provideNameViewModelFactory() }`. Этот делегат обращается к `ViewModelStore` текущей Activity.
3. При смене конфигурации Android специально сохраняет `ViewModelStore` (через `NonConfigurationInstances`) и передаёт его новому экземпляру Activity. `onCleared()` у ViewModel при этом НЕ вызывается.
4. Новая Activity запрашивает `NameViewModel` у `ViewModelStore`, находит уже существующий экземпляр и получает именно его. Фабрика не вызывается повторно, новый пустой `MutableStateFlow` не создаётся.
5. Compose подписывается на тот же `StateFlow`, в котором уже лежит строка `Анна`, и сразу отрисовывает её.

Дополнительная защита в нашем ручном DI: даже если создать новый экземпляр `NameViewModel` через фабрику из того же `AppContainer`, он возьмёт `initialName` из общего `NameRepository`, где имя уже сохранено методом `saveName`. Этот сценарий проверен unit-тестом `recreatingViewModelWithSameRepository_restoresLastName`.

### Граница сохранения состояния (важно понимать)

- **Поворот экрана и смена темы** (смена конфигурации) - имя сохраняется благодаря `ViewModelStore`.
- **Полное уничтожение процесса приложения системой** (например, из-за нехватки памяти после долгого пребывания в фоне) - ни `ViewModel`, ни `InMemoryNameRepository` не переживают смерть процесса, и имя вернётся к значению из хранилища по умолчанию (пустая строка). Для восстановления после смерти процесса в реальных проектах используют `SavedStateHandle` внутри ViewModel и/или сохранение на диск (`SharedPreferences`, DataStore, Room).

### Как проверено в этом проекте

Код проверен автоматически без подключения телефона:
- Собран рабочий debug APK (`assembleDebug`).
- Прогнаны unit-тесты на логику ViewModel, передачу зависимостей, время жизни объектов в контейнере и восстановление имени при создании нового экземпляра ViewModel с общим репозиторием (9 тестов, все зелёные).
- Сохранение при самом повороте на устройстве обеспечивается штатным механизмом Android `ViewModelStore` через `by viewModels`.

## 3. Насколько хороши решения с ручным DI

Короткий ответ: **для небольших проектов, учебных примеров и отдельных модулей - отлично, для больших приложений со сложным графом зависимостей - уже требуют много ручной работы.**

### Плюсы ручного DI (как в условии урока)

1. **Простота и наглядность - всё явно.** В `AppContainer.kt` видно каждый шаг: откуда берётся репозиторий, как он попадает в фабрику и как фабрика передаёт его в ViewModel. Ничего не происходит «по магии» в фоне.
2. **Не нужны внешние библиотеки.** Не нужно подключать Hilt, Dagger или Koin, настраивать плагины и кодогенерацию KSP/kapt, следить за совместимостью версий аннотаций с версией Kotlin. Сборка проще и быстрее, меньше внешних зависимостей.
3. **Понятен.** Механику DI легко объяснить новичку и пройти шаг за шагом в отладчике. В стеке вызовов только наш код, а не сгенерированные фабрики фреймворка.
4. **Полный контроль над временем жизни объектов.** Мы сами явно выбираем scope каждой зависимости:
   - `lazy` в `AppContainer` на уровне `Application` - один репозиторий на всё приложение (singleton);
   - `by viewModels` с `ViewModelStore` - один `NameViewModel` на время жизни экрана, переживающий поворот;
   - обычный вызов конструктора - новый независимый экземпляр при каждом запросе, если разделять данные не нужно.

Дополнительный плюс: **лёгкое тестирование.** Благодаря передаче зависимостей через конструктор в тестах можно передать в `NameViewModel` простой `FakeNameRepository` и проверить логику за миллисекунды без запуска Android-эмулятора (именно так устроены тесты в этом репозитории).

### Минусы и ограничения ручного DI

1. **Шаблонный (бойлерплейт) код.** Для каждого ViewModel с зависимостями нужна фабрика (`NameViewModelFactory`). При добавлении второго параметра в конструктор ViewModel приходится не забыть поменять и его фабрику, и `AppContainer`.
2. **Сложность при росте графа зависимостей.** В проекте из нескольких десятков экранов и сотен классов вручную держать в голове порядок создания и связи между объектами становится тяжело.
3. **Нет автоматической проверки графа при компиляции.** В Dagger/Hilt многие ошибки (отсутствующая привязка интерфейса, цикл зависимостей) находит компилятор ещё на этапе сборки. При ручном DI ошибка в `AppContainer` чаще обнаруживается только в момент запуска конкретного экрана.
4. **Ручное ведение разных областей жизни (scope).** В большом приложении нужны разные контейнеры для разных уровней жизни (приложение, пользовательский сеанс, экран). Поддерживать их вручную сложнее и легче допустить ошибку со ссылкой на `Activity` в долгоживущем объекте (утечка памяти).

### Вывод

Ручной DI в этом задании идеально подходит под цель урока: понять механику передачи зависимостей, не скрывая её за аннотациями и фреймворками. Для небольших проектов его недостатки почти незаметны. Но в большом коммерческом проекте вроде Playlist Maker, где экранов и зависимостей много, разумно использовать Hilt/Dagger или Koin, чтобы избавить разработчиков от ручного написания десятков фабрик.

## Структура проекта

```text
app/src/main/java/ru/yandex/practicum/namedi/
├── NameApp.kt               - класс Application, хранит единый AppContainer
├── AppContainer.kt          - ручной DI-контейнер, контролирует время жизни зависимостей
├── NameRepository.kt        - интерфейс NameRepository и реализация InMemoryNameRepository
├── NameViewModel.kt         - Android ViewModel с зависимостью из конструктора и StateFlow
├── NameViewModelFactory.kt  - фабрика для передачи зависимости при создании ViewModel
├── NameEditActivity.kt      - Activity, получающая ViewModel через by viewModels и фабрику
└── NameScreen.kt            - Compose-экран ввода имени и Preview

app/src/test/java/ru/yandex/practicum/namedi/
├── NameViewModelTest.kt     - 6 тестов логики ViewModel и фабрики
└── AppContainerTest.kt      - 3 теста времени жизни зависимостей в DI-контейнере
```

## Тестирование

Написано **9 unit-тестов** (JUnit4):
- начальное значение берётся из переданного через конструктор репозитория;
- `changeName` обновляет `StateFlow` и сохраняет имя в репозиторий;
- при создании нового ViewModel с тем же общим репозиторием имя восстанавливается;
- ViewModel с разными репозиториями изолированы друг от друга;
- фабрика передаёт именно переданный ей репозиторий;
- `AppContainer` возвращает один и тот же экземпляр репозитория внутри своей области жизни и не делит его с другим контейнером.

Команды для запуска:

```bash
# Windows (PowerShell / CMD)
.\gradlew.bat testDebugUnitTest

# macOS / Linux
./gradlew testDebugUnitTest
```

Проверка на момент выполнения: **BUILD SUCCESSFUL**, результаты:
- `NameViewModelTest`: `tests=6, failures=0, errors=0`
- `AppContainerTest`: `tests=3, failures=0, errors=0`

HTML-отчёт после запуска: `app/build/reports/tests/testDebugUnitTest/index.html`.

## Сборка и запуск приложения

Требования: JDK 17 или 21 (сборка проверена на JDK 21) и Android SDK Platform 35.

```bash
# Windows
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

Путь к собранному APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Для ручной проверки эксперимента на устройстве или эмуляторе:
1. Откройте проект в Android Studio и запустите `app` (`Run`).
2. Введите любое имя в поле с подсказкой `Новое имя`.
3. Поверните устройство (на эмуляторе кнопки поворота на панели справа или Ctrl+F11).
4. Убедитесь, что введённое имя осталось и в поле ввода, и в тексте `Имя клиента ...` под ним.

<details>
<summary>Полный исходный код из условия (до рефакторинга)</summary>

```kotlin
class NameEditActivity : AppCompatActivity() {

    private val nameViewModel = NameViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val name by nameViewModel.name.collectAsState()
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                TextField(
                    value = name,
                    onValueChange = { nameViewModel.changName(it) },
                    placeholder = { Text("Новое имя") }
                )
                Spacer(Modifier.size(16.dp))
                Text("Имя клиента $name ")
            }
        }
    }
}

class NameViewModel() {
    val name = MutableStateFlow("")
    fun changName(newName: String) {
        name.value = newName
    }
}
```

</details>
