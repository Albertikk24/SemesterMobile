# AniTrack — аниме-каталог на Jetpack Compose

Семестровый проект по мобильной разработке. Сетевое приложение с несколькими экранами,
локальным кэшем и архитектурой MVVM.

## Что умеет

- **Главная** — четыре подборки («Актуальное», «За всё время», «Аниме месяца», «Анонсы»);
  тайтлы в каждой листаются слева направо, есть pull-to-refresh.
- **Поиск** — поле «Поиск…» с debounce 300 мс, сортировка по популярности, рейтингу,
  новизне и дате выхода, раскрывающийся блок «По жанрам» с полным списком категорий,
  подсветка выбранных фильтров и ripple при нажатии.
- **Детали** — постер, рейтинг, основные характеристики, жанры с раскрытием «+N»,
  описание с кнопкой «Подробнее», трейлер, избранное.
- **Избранное** — хранится в Room, полностью работает офлайн.
- **Офлайн-старт** — при повторном запуске без сети данные берутся из кэша.
- **Тема** — тёмная и светлая, переключатель в шапке главных экранов; выбор сохраняется
  в SharedPreferences и переживает перезапуск.
- **Загрузочный экран** — яркий логотип на размытом тематическом фоне (ночное небо, тории,
  силуэт) с плавным исчезновением после старта.
- Скелетоны загрузки, Snackbar с «Повторить», поворот экрана без потери состояния.

## Скриншоты

| Топ | Детали |
|---|---|
| ![Топ](docs/screenshots/01-top.png) | ![Детали](docs/screenshots/02-details.png) |

| Поиск | Избранное | Офлайн |
|---|---|---|
| ![Поиск](docs/screenshots/03-search.png) | ![Избранное](docs/screenshots/04-favorites.png) | ![Офлайн](docs/screenshots/05-offline.png) |

## Стек

| Слой | Технологии |
|---|---|
| UI | Jetpack Compose, Material 3, Navigation Compose 2.8 (type-safe routes), Coil |
| Логика | ViewModel, StateFlow, SavedStateHandle |
| Данные | Retrofit + kotlinx.serialization, Room (KSP), Repository |
| DI | Hilt (KSP) |
| Прочее | Coroutines/Flow, version catalog |

API: [Kitsu API](https://kitsu.io/api/edge/) — JSON:API, **без ключа**. Ответы кэшируются в Room,
поэтому лимиты API (≈60 запросов/мин) не мешают работе.

## Архитектура

```
ui/          Compose-экраны, UiState, Event; ViewModel -> только репозиторий
domain/      модели (AnimeSummary, AnimeDetails) и интерфейс AnimeRepository
data/
  remote/    KitsuApi, DTO, мапперы DTO -> Entity
  local/     Room: entity, DAO, AppDatabase, мапперы Entity -> domain
  repository AnimeRepositoryImpl: сеть + кэш, TTL, избранное
core/        ApiResult, CachePolicy (TTL), ErrorMapper, TimeProvider
di/          Hilt-модули: сеть, база, диспетчеры, привязки
```

### Поток данных

```
KitsuApi ──► DTO ──► Entity ──► Room
                                  │  Flow
                                  ▼
                        AnimeRepositoryImpl
                                  │  Flow
                                  ▼
                    ViewModel (combine + stateIn)
                                  │  StateFlow
                                  ▼
                        Composable: collectAsStateWithLifecycle
```

- UI **всегда** читает из Room. Сеть пишет в Room, после чего Flow сам обновляет экран.
- `refresh*` проверяет TTL: списки — 6 часов, детали — 24 часа (`CachePolicy`).
- Pull-to-refresh вызывает `refresh(force = true)`.
- Ошибка сети не стирает кэш: на экране остаются старые данные + Snackbar с повтором.

### Схема Room

| Таблица | Назначение |
|---|---|
| `anime` | кэш тайтлов (одна строка на аниме, без дублей между экранами) |
| `anime_list` | состав и порядок списков: `top:ACTUAL`, `genre:action:rating`, `search:naruto:popularity`, `browse:newest` |
| `list_meta` | время последней синхронизации списка (TTL) |
| `details_meta` | время загрузки деталей (отдельный TTL, чтобы список не «омолаживал» детали) |
| `favorites` | избранное; отдельно от кэша, чтобы обновление не сбрасывало отметки |
| `anime_genre` | жанры с экрана деталей; отдельно, чтобы список их не затирал |

## Запуск

1. Открыть проект в Android Studio (JDK 17).
2. `local.properties` уже содержит путь к SDK; при необходимости поправить `sdk.dir`.
3. Собрать: `gradlew.bat assembleDebug` или Run в Android Studio.
4. Эмулятор/устройство с Android 7.0+ (minSdk 24), нужен интернет для первой загрузки.

Готовая debug-сборка лежит в корне: `AniTrack-debug.apk` (её же можно поставить через `adb install`).

Сборка из консоли (если в PATH стоит Java 8, как на этой машине, нужен JDK 17):

```powershell
$env:JAVA_HOME = "C:\Users\stasi\.jdks\jbr-17.0.14"   # пример, укажите свой JDK 17
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

Проект лежит по пути без кириллицы (`C:\Users\stasi\AndroidStudioProjects\SemesterMobile`),
поэтому и сборка, и unit-тесты запускаются напрямую, без обходных путей.

Проверка офлайн-режима: открыть «Топ» → включить авиарежим → убить и открыть приложение →
данные видны, при pull-to-refresh появляется Snackbar «Нет подключения к интернету».

## Соответствие критериям

| Критерий | Где смотреть |
|---|---|
| MVVM, разделение слоёв | пакеты `data`, `domain`, `ui`; ViewModel не знает про Retrofit/Room |
| UiState как data class | `TopUiState`, `SearchUiState`, `FavoritesUiState`, `DetailsUiState` |
| События через ViewModel | `TopEvent`, `SearchEvent`, `FavoritesEvent`, `DetailsEvent` + `onEvent()` |
| Repository как SSOT | `AnimeRepositoryImpl`: `observe*` из Room, `refresh*` в сеть |
| Retrofit + sealed Result | `KitsuApi`, `ApiResult` (`Success`/`Error`) |
| Coroutines, отмена | `viewModelScope`, `stateIn(WhileSubscribed)`, cancel в debounce, `CancellationException` пробрасывается |
| Загрузка/ошибки в UI | `SkeletonList`, `LoadingState`, `ErrorState`, `ErrorSnackbar` |
| StateFlow/реактивность | `combine(...).stateIn(...)` + `collectAsStateWithLifecycle` |
| Поворот экрана | ViewModel + `SavedStateHandle` (фильтр, поисковый запрос) + `rememberSaveable` (описание) |
| Навигация | `Destinations.kt`: `@Serializable` routes, `DetailsRoute(animeId)` |
| Кэш/офлайн | Room + `CachePolicy`; старт без сети |
| «Кэш → сеть» | `refreshTop`: отдаёт кэш сразу, сеть только при TTL-истечении |
| Переиспользуемые компоненты | `AnimeCard` со слотом `trailing`, `AnimeList`, `ScoreBadge`, `EmptyState` |
| Тесты | `CachePolicyTest` (TTL), `TopViewModelTest` и `SearchViewModelTest` (ViewModel с фейковым репозиторием) |

## Команда (2 человека)

- **Data:** Retrofit, DTO, Room, TTL, Hilt-модули, тесты TTL.
- **UI:** навигация, 4 экрана, компоненты, состояния загрузки/ошибок, тема.
- Контракт (доменные модели + `AnimeRepository`) согласуется первым коммитом.

## Известные ограничения

- Пагинация не реализована: на экране 20 элементов (лимит Kitsu на страницу).
- Трейлер открывается во внешнем приложении YouTube, без встроенного плеера.
- `local.properties` машинозависим и не коммитится в git.
