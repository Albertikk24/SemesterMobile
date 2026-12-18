# AniTrack — аниме-каталог на Jetpack Compose

AniTrack — учебное Android-приложение (семестровый проект по мобильной разработке):
каталог аниме на основе открытого [Kitsu API](https://kitsu.io/api/edge/). Пользователь
смотрит подборки на главной, ищет тайтлы по названию или жанру, сортирует результаты,
открывает подробную карточку, читает описание на русском и добавляет понравившееся
в избранное. Приложение работает офлайн за счёт локального кэша Room и поддерживает
светлую и тёмную темы.

Главная идея архитектуры: **UI читает данные только из Room**, сеть обновляет базу,
`ViewModel` превращает `Flow` репозитория в `StateFlow`, а Compose подписывается
на состояние. Благодаря этому экраны не ждут сеть, кэш показывается мгновенно,
а ошибка загрузки не стирает уже загруженные данные.

---

## Содержание

1. [Что умеет приложение](#что-умеет-приложение)
2. [Ключевые преимущества проекта](#ключевые-преимущества-проекта)
3. [Скриншоты](#скриншоты)
4. [Стек и библиотеки](#стек-и-библиотеки)
5. [Архитектура и структура проекта](#архитектура-и-структура-проекта)
6. [Поток данных](#поток-данных)
7. [Как интегрирован Kitsu API](#как-интегрирован-kitsu-api)
8. [Локальная база данных (Room)](#локальная-база-данных-room)
9. [Экраны, ViewModel и UI-логика](#экраны-viewmodel-и-ui-логика)
10. [Навигация и переиспользуемые компоненты](#навигация-и-переиспользуемые-компоненты)
11. [Внедрение зависимостей (Hilt)](#внедрение-зависимостей-hilt)
12. [Тестирование](#тестирование)
13. [Запуск и сборка](#запуск-и-сборка)
14. [Соответствие критериям](#соответствие-критериям)
15. [Команда](#команда)

---

## Что умеет приложение

- **Главная** — четыре горизонтальные подборки:
  «Актуальное» (выходящие сейчас тайтлы по популярности),
  «За всё время» (лучшие по рейтингу),
  «Аниме месяца» (выходящие сейчас),
  «Анонсы» (ещё не вышедшие тайтлы).
  В каждой подборке карточки листаются слева направо, есть pull-to-refresh.
- **Поиск** — поле с подсказкой «Поиск…» и debounce 300 мс. Работает по названию
  (минимум 2 символа), по жанру и просто как каталог с выбранной сортировкой.
  Доступны сортировки «По популярности», «По рейтингу», «Новые», «Старые» с иконками;
  блок «По жанрам» раскрывается в полный список категорий; выбранные фильтры
  подсвечиваются, у кнопок есть ripple при нажатии.
- **Детали** — большой постер, рейтинг, характеристики (тип, год, статус, эпизоды,
  возрастной рейтинг), жанры с раскрытием «+N», описание с кнопкой «Подробнее»,
  трейлер (открывается в YouTube), добавление в избранное.
- **Избранное** — хранится в Room и полностью работает офлайн. Изменения с экрана
  деталей сразу появляются в списке избранного благодаря реактивным `Flow`.
- **Офлайн-старт** — при повторном запуске без интернета данные берутся из кэша.
  При ошибке обновления старые данные остаются на экране, а внизу появляется
  Snackbar с кнопкой «Повторить».
- **Тема** — тёмная и светлая. Переключатель находится в шапке главных экранов,
  выбор сохраняется в `SharedPreferences` и переживает перезапуск.
- **Загрузочный экран** — яркий логотип на размытом тематическом фоне
  (ночное небо, тории, силуэт) с плавным исчезновением после старта.
- **Состояния экранов** — скелетоны загрузки, пустые состояния, экран ошибки,
  Snackbar с повтором, сохранение состояния при повороте экрана.
- **Локализация контента** — русские названия (если Kitsu их знает), перевод
  описаний на русский «по требованию», словарь жанров `GenreRu` и перевод
  редких жанров через Google Translate с кэшированием.

---

## Ключевые преимущества проекта

- **Single Source of Truth (Room).** Все экраны читают данные только из локальной базы.
  Сеть — это источник обновлений, который пишет в Room. Поэтому UI не ждёт сеть,
  не мигает при переходах и одинаково работает онлайн и офлайн.
- **Кэш-первый подход + TTL.** Списки обновляются раз в 6 часов, детали — раз в 24 часа.
  При свежем кэше сеть не вызывается вообще, что защищает от лимита Kitsu
  (около 60 запросов в минуту). Pull-to-refresh и кнопка «Повторить» вызывают
  принудительное обновление (`force = true`).
- **Реактивный UI без ручных подписок.** `ViewModel` собирает состояние через
  `combine(...).stateIn(WhileSubscribed(5000))`, а Compose читает его через
  `collectAsStateWithLifecycle()`. При уходе экрана с переднего плана подписка
  автоматически останавливается.
- **Чистое разделение слоёв.** `domain` содержит только модели и интерфейс
  `AnimeRepository`; `ViewModel` не знает про Retrofit, Room и DTO; `data` реализует
  интерфейс. Это позволяет подменять репозиторий фейком в unit-тестах без Android.
- **Безопасная обработка ошибок.** Слой данных возвращает `ApiResult.Success/Error`,
  технические исключения превращаются в понятные сообщения через `ErrorMapper`.
  Отмена корутин (`CancellationException`) не глотается, а пробрасывается дальше.
- **Аккуратная работа с «грязными» данными API.** DTO сделаны nullable, рейтинг
  пересчитывается из процентов, год извлекается из даты, HTML-теги вычищаются
  из описания, название выбирается по приоритету `ru_ru → en → canonicalTitle → en_jp`.
- **Продуманный UX поиска.** Debounce 300 мс и отмена предыдущего `Job` не дают
  отправить лишние запросы; `flatMapLatest` переключает поток результатов при смене
  запроса, жанра или сортировки; состояние фильтров хранится в `SavedStateHandle`.
- **Автоматическая русификация.** Частые жанры переводятся мгновенно по словарю,
  редкие — пакетно через Google Translate и кэшируются навсегда. Описание переводится
  в фоне: экран не блокируется, при ошибке остаётся английский текст.
- **Современный стек.** Jetpack Compose + Material 3, type-safe Navigation Compose 2.8
  (`@Serializable` маршруты), Hilt (KSP), Room (KSP), Retrofit + kotlinx.serialization,
  Coroutines/Flow, Coil, version catalog.
- **Покрытие тестами.** Есть unit-тесты на TTL-политику и на логику `TopViewModel`
  и `SearchViewModel` с фейковым репозиторием.

---

## Скриншоты

| Главная | Детали |
|---|---|
| ![Главная](docs/screenshots/01-top.png) | ![Детали](docs/screenshots/02-details.png) |

| Поиск | Избранное | Офлайн |
|---|---|---|
| ![Поиск](docs/screenshots/03-search.png) | ![Избранное](docs/screenshots/04-favorites.png) | ![Офлайн](docs/screenshots/05-offline.png) |

> Скриншоты сделаны для ранней версии интерфейса; актуальный дизайн включает
> тёмную/светлую тему, четыре подборки на главной, обновлённый поиск и сплэш-экран.

---

## Стек и библиотеки

| Слой | Технологии и версии |
|---|---|
| UI | Jetpack Compose (BOM 2024.10.01), Material 3, Material Icons Extended, Navigation Compose 2.8.3, Coil 2.7.0 |
| Логика | ViewModel, StateFlow, SavedStateHandle, Coroutines 1.9.0, Flow |
| Данные | Retrofit 2.11.0, OkHttp 4.12.0, kotlinx.serialization 1.7.3, Room 2.6.1 (KSP) |
| DI | Hilt 2.52 (KSP), hilt-navigation-compose 1.2.0 |
| Сборка | Kotlin 2.0.20, AGP 8.6.1, KSP 2.0.20-1.0.25, version catalog (`gradle/libs.versions.toml`) |
| Платформа | minSdk 24 (Android 7.0), targetSdk/compileSdk 35, JVM target 17 |

API:

- **Kitsu API** (`https://kitsu.io/api/edge/`) — JSON:API, без ключа и регистрации.
- **Google Translate** (`https://translate.googleapis.com/`) — публичный эндпоинт
  веб-виджета для перевода описаний и редких жанров; используется только как
  необязательное дополнение и кэшируется в Room.

---

## Архитектура и структура проекта

Проект построен по схеме **MVVM + Repository + Clean-подобное разделение слоёв**.

```text
app/src/main/java/ru/study/anitrack/
├── AniTrackApplication.kt      Hilt-приложение + настройка Coil (кэш картинок)
├── MainActivity.kt             точка входа, тема, системные бары, сплэш
├── core/
│   ├── ApiResult.kt            sealed-результат Success/Error для слоя данных
│   ├── CachePolicy.kt          TTL списков (6 ч) и деталей (24 ч)
│   ├── ErrorMapper.kt          исключения -> понятные пользователю сообщения
│   ├── ThemePreferences.kt     сохранение выбранной темы в SharedPreferences
│   └── TimeProvider.kt         абстракция времени для тестируемости TTL
├── data/
│   ├── remote/                 KitsuApi, TranslationApi, DTO, мапперы DTO -> Entity
│   ├── local/                  Room: AppDatabase, AnimeDao, entity, мапперы Entity -> domain
│   └── repository/             AnimeRepositoryImpl: сеть + кэш, TTL, избранное, перевод
├── di/                         Hilt-модули: сеть, база, репозиторий, диспетчеры
├── domain/
│   ├── model/                  AnimeSummary, AnimeDetails, TopFilter, SearchSort, Genre
│   └── repository/             интерфейс AnimeRepository
└── ui/
    ├── AniTrackApp.kt          корневой composable
    ├── components/             AnimeCard, AnimePosterCard, ScoreBadge, StateViews, ThemeToggle
    ├── format/                 форматирование рейтинга, типа и статуса
    ├── navigation/             Destinations, AnimeNavHost, нижняя навигация
    ├── screen/                 top, search, details, favorites (Screen + ViewModel + UiState + Event)
    ├── splash/                 SplashScreen и логотип AppLogo
    └── theme/                  Color, Theme, Type, AppBackground, ThemeViewModel
```

### Слои и их ответственность

| Слой | Что делает | Чего не делает |
|---|---|---|
| `ui` | Показывает состояние, отправляет события в `ViewModel`, рисует Compose-экраны | Не обращается к сети и Room напрямую |
| `domain` | Описывает доменные модели и контракт `AnimeRepository` | Не знает про Retrofit, DTO, Room, Android |
| `data` | Ходит в Kitsu API, маппит DTO, пишет в Room, отдаёт `Flow` и `ApiResult` | Не знает про Compose и `ViewModel` |
| `core` | Общие утилиты: `ApiResult`, `CachePolicy`, `ErrorMapper`, `TimeProvider`, тема | Не содержит бизнес-логики экранов |
| `di` | Собирает граф зависимостей Hilt | Не содержит логики |

---

## Поток данных

```text
        Kitsu API (JSON:API)
                 │  Retrofit + kotlinx.serialization
                 ▼
        DTO (KitsuListResponse / KitsuSingleResponse)
                 │  toEntity() + очистка данных
                 ▼
        Room: anime, anime_list, list_meta, favorites, anime_genre, translation
                 │  Flow<List<AnimeEntity>> / Flow<AnimeDetails?>
                 ▼
        AnimeRepositoryImpl (observe* / refresh* / search* / setFavorite)
                 │  Flow<List<AnimeSummary>>, Flow<AnimeDetails?>
                 ▼
        ViewModel: combine(...).stateIn(WhileSubscribed(5000))
                 │  StateFlow<UiState>
                 ▼
        Composable: collectAsStateWithLifecycle() -> отрисовка
```

Обратное направление — события пользователя:

```text
Composable --onEvent(Event)--> ViewModel --suspend-вызов--> Repository --> сеть / Room
                                                                              │
                                                           Flow автоматически обновляет UI
```

Ключевые правила:

- `observe*` в репозитории читают **только Room** и возвращают `Flow`.
- `refresh*`, `search*`, `setFavorite` пишут в Room или сеть.
- `refresh*` проверяет TTL: если кэш свежий и `force = false`, сеть не вызывается.
- Если сеть вернула ошибку, кэш не очищается: на экране остаются старые данные,
  а ошибка показывается через Snackbar.
- Обновление списка сохраняет уже загруженные описания: `loadList` читает
  `getSynopsisByIds` и переносит `synopsis` в новые записи, чтобы список не затёр
  текст, открытый на экране деталей.

---

## Как интегрирован Kitsu API

### 1. Retrofit-интерфейс

`data/remote/KitsuApi.kt` описывает два эндпоинта:

| Метод | HTTP-запрос | Назначение |
|---|---|---|
| `getAnime(limit, offset, sort, status, text, categories, fields)` | `GET /anime` | Универсальный список: подборки, поиск по названию, поиск по жанру, каталог с сортировкой |
| `getAnimeById(id, include, fields)` | `GET /anime/{id}?include=categories` | Детали тайтла вместе с жанрами одним запросом |

Параметры `getAnime`:

- `page[limit] = 20`, `page[offset] = 0` — размер страницы Kitsu;
- `sort` — сортировка:
  `-userCount` (по популярности), `-averageRating` (по рейтингу),
  `-startDate` (новые), `startDate` (старые);
- `filter[status]` — `current` или `upcoming`;
- `filter[text]` — поиск по названию;
- `filter[categories]` — slug жанра (например, `action`);
- `fields[anime]` — **sparse fieldsets**: в список запрашиваются только нужные поля
  (`canonicalTitle,titles,averageRating,ratingRank,episodeCount,episodeLength,status,subtype,startDate,ageRating,posterImage,youtubeVideoId,nsfw`),
  а описания (`synopsis,description`) добавляются только для экрана деталей.
  Это сильно уменьшает размер ответа.

Маппинг доменных фильтров в параметры API находится в `AnimeRepositoryImpl`:

| `TopFilter` | `sort` | `filter[status]` | Ключ кэша |
|---|---|---|---|
| `ACTUAL` | `-userCount` | `current` | `top:ACTUAL` |
| `ALL_TIME` | `-averageRating` | — | `top:ALL_TIME` |
| `MONTH` | `-userCount` | `current` | `top:MONTH` |
| `UPCOMING` | `-userCount` | `upcoming` | `top:UPCOMING` |

Поиск и жанры используют ключи с сортировкой:

- `search:<query>:<sort>` — например, `search:naruto:rating`;
- `genre:<slug>:<sort>` — например, `genre:action:newest`;
- `browse:<sort>` — каталог без запроса и жанра, например `browse:popularity`.

### 2. Настройка сети (`NetworkModule`)

`di/NetworkModule.kt` создаёт `Json`, `OkHttpClient`, `Retrofit` и оба API:

- `provideJson()` — `Json { ignoreUnknownKeys = true; coerceInputValues = true }`:
  новые поля Kitsu не ломают парсинг, а неожиданные значения приводятся к значениям
  по умолчанию;
- `provideOkHttpClient()` — добавляет заголовки `Accept: application/vnd.api+json`
  и `User-Agent: AniTrack/1.0 (study project)` (Kitsu просит явный User-Agent),
  подключает `HttpLoggingInterceptor` с уровнем `BASIC`, выставляет таймауты
  соединения и чтения по 20 секунд;
- `provideRetrofit()` — базовый URL `https://kitsu.io/api/edge/` и конвертер
  `json.asConverterFactory("application/json")`;
- `provideKitsuApi()` — `retrofit.create(KitsuApi::class.java)`;
- `provideTranslationApi()` — отдельный `Retrofit` для `translate.googleapis.com`
  без лишних заголовков Kitsu.

### 3. DTO и маппинг «грязных» данных

`data/remote/dto/KitsuDto.kt` повторяет структуру JSON:API:

- `KitsuListResponse(data, included)`, `KitsuSingleResponse(data, included)`;
- `KitsuAnimeDto(id, attributes)`, `KitsuAnimeAttributes(...)`;
- `KitsuTitles(en, enJp, ruRu)` с `@SerialName("en_jp")` и `@SerialName("ru_ru")`;
- `KitsuImageDto(tiny, small, medium, large, original)`;
- `KitsuIncludedDto` / `KitsuCategoryAttributes(title, slug)` — жанры из `included`.

Все поля nullable или со значениями по умолчанию, потому что каталог заполняется
вручную и у части тайтлов данных нет.

`data/remote/DtoMappers.kt`, функция `KitsuAnimeDto.toEntity(now)`:

- **Название:** `titles.ruRu` → `titles.en` → `canonicalTitle` → `titles.enJp`;
- **Рейтинг:** Kitsu отдаёт строку-процент (`"84.5"`), поэтому
  `averageRating.toDoubleOrNull() / 10.0` даёт привычную оценку `8.45`;
- **Год:** берётся из первых четырёх символов `startDate`;
- **Постеры:** `small ?: tiny` для списка и `large ?: original` для деталей;
- **Описание:** `synopsis ?: description`, замена `<br>` на перенос строки,
  удаление HTML-тегов регуляркой, раскодирование `&amp;`, `&quot;`, `&#039;`;
- **Трейлер:** из `youtubeVideoId` собирается ссылка `https://www.youtube.com/watch?v=...`;
- **Служебное поле:** `cachedAt = now`.

### 4. Методы репозитория

`AnimeRepositoryImpl` реализует `AnimeRepository`:

| Метод | Что делает |
|---|---|
| `observeTop(filter)` | `Flow` списка подборки из Room (`observeList(topListKey(filter))`) |
| `refreshTop(filter, force)` | Проверяет TTL; при необходимости грузит `/anime` с `sort` и `status`, сохраняет в Room |
| `observeSearch(query, sort)` | `Flow` результатов поиска по названию из Room |
| `search(query, sort, force)` | Грузит `/anime?filter[text]=...&sort=...`, сохраняет в Room |
| `observeGenre(slug, sort)` | `Flow` тайтлов жанра из Room |
| `searchByGenre(slug, sort, force)` | Грузит `/anime?filter[categories]=...&sort=...` |
| `observeBrowse(sort)` | `Flow` каталога без запроса и жанра из Room |
| `refreshBrowse(sort, force)` | Грузит `/anime?sort=...` для выбранной сортировки |
| `observeDetails(id)` | Объединяет 4 `Flow` из Room: тайтл, жанры, избранное, перевод описания |
| `refreshDetails(id, force)` | `GET /anime/{id}?include=categories`, сохраняет тайтл, жанры и время обновления |
| `ensureRussianSynopsis(id)` | Ленивый перевод описания на русский с кэшем в Room |
| `observeFavorites()` | `Flow` избранного из Room (`ORDER BY addedAt DESC`) |
| `setFavorite(id, favorite)` | Добавляет/удаляет запись в таблице `favorites` |

Общий сценарий загрузки списка — `loadList(listKey, fetch)`:

1. вызывает `fetch()` (Retrofit-запрос);
2. отфильтровывает `nsfw = true` (каталог без 18+);
3. маппит DTO в `AnimeEntity`, отбрасывает записи без `id` и названия,
   убирает дубли через `distinctBy { it.id }`;
4. подставляет сохранённые описания из `getSynopsisByIds`;
5. делает `upsertAnime` и атомарную замену состава списка `replaceList`
   (внутри `@Transaction`: `clearList` → `insertListEntries` → `setListUpdatedAt`);
6. ловит ошибки: `CancellationException` пробрасывается, остальные превращаются
   в `ApiResult.Error(ErrorMapper.message(throwable), throwable)`.

Ключи кэша и TTL:

- списки — `CachePolicy.LIST_TTL_MILLIS` = 6 часов;
- детали — `CachePolicy.DETAILS_TTL_MILLIS` = 24 часа;
- `CachePolicy.isExpired(updatedAt, now, ttlMillis)` возвращает `true`,
  если записи ещё нет (`updatedAt == null`) или TTL истёк.

### 5. Перевод описаний и жанров

- **Жанры.** Kitsu отдаёт жанры только на английском. `GenreRu.lookup(title, slug)`
  содержит словарь самых частых категорий. Если жанра нет в словаре, он ищется
  в таблице `genre_translation`; если и там нет — недостающие названия переводятся
  **одним пакетным запросом** через `TranslationApi` и сохраняются в `genre_translation`
  навсегда.
- **Описание.** `ensureRussianSynopsis(id)`:
  1. если перевод уже есть в `translation` — выходит сразу;
  2. берёт `synopsis` из `anime`;
  3. режет текст на куски через `TranslationParser.chunks(text, 1600)`
     (по предложениям, чтобы не упереться в лимит длины URL);
  4. переводит каждый кусок `TranslationApi.translate(...)`;
  5. разбирает вложенные массивы ответа `TranslationParser.parse(...)`;
  6. склеивает результат и сохраняет `TranslationEntity` в Room.

`TranslationApi.translate` использует публичный эндпоинт `GET translate_a/single`
с параметрами `client=gtx`, `sl=en`, `tl=ru`, `dt=t`, `q=<текст>` и возвращает
`JsonElement`, потому что формат ответа — вложенные массивы, а не объект.
Вся операция обёрнута в `runCatching`: перевод не критичен, и при ошибке
пользователь просто видит английский текст.

### 6. Обработка ошибок

- `ApiResult<out T>` — `sealed interface` с `Success<T>` и `Error(message, cause)`.
  `ViewModel` обрабатывает результат через `when`/`as?`, без `try/catch`.
- `ErrorMapper.message(throwable)`:
  - `IOException` → «Нет подключения к интернету»;
  - `HttpException` с кодом `429` → «Слишком много запросов. Попробуйте через минуту»;
  - `404` → «Данные не найдены»;
  - `5xx` → «Сервер временно недоступен. Попробуйте позже»;
  - иначе → «Не удалось загрузить данные».
- В `AnimeRepositoryImpl` отмена корутины всегда пробрасывается (`catch (cancellation: CancellationException) { throw cancellation }`),
  чтобы `viewModelScope` корректно отменялся.

---

## Локальная база данных (Room)

`data/local/AppDatabase.kt` — база `anitrack.db`, версия 3, `exportSchema = false`.
При смене схемы используется `fallbackToDestructiveMigration()`: база — это кэш,
поэтому её дешевле пересоздать.

| Таблица | Назначение | Ключевые поля |
|---|---|---|
| `anime` | Кэш тайтлов (одна строка на аниме, без дублей между экранами) | `id`, `title`, `imageUrl`, `largeImageUrl`, `synopsis`, `score`, `rank`, `episodeCount`, `episodeLength`, `status`, `subtype`, `year`, `ageRating`, `trailerUrl`, `cachedAt` |
| `anime_list` | Состав и порядок списков | `listKey`, `animeId`, `position` |
| `list_meta` | Время последней синхронизации списка (TTL) | `listKey`, `updatedAt` |
| `details_meta` | Время загрузки деталей (отдельный TTL) | `animeId`, `updatedAt` |
| `favorites` | Избранное, отдельно от кэша | `animeId`, `addedAt` |
| `anime_genre` | Жанры тайтла с экрана деталей | `animeId`, `title` |
| `translation` | Кэш перевода описания | `animeId`, `text`, `createdAt` |
| `genre_translation` | Кэш перевода названий жанров | `slug`, `titleRu`, `createdAt` |

Основные методы `AnimeDao`:

- **Чтение:** `observeList(listKey)`, `observeFavorites()`, `observeAnime(id)`,
  `observeGenres(id)`, `observeIsFavorite(id)`, `observeTranslation(id)`,
  `getAnime(id)`, `getSynopsisByIds(ids)`, `getListUpdatedAt(listKey)`,
  `getDetailsUpdatedAt(id)`, `getTranslation(id)`, `getGenreTranslations(slugs)`.
- **Запись:** `upsertAnime(entities)`, `insertListEntries(entries)`,
  `clearList(listKey)`, `setListUpdatedAt(meta)`, `setDetailsUpdatedAt(meta)`,
  `insertGenres(genres)`, `upsertTranslation(translation)`,
  `upsertGenreTranslations(translations)`, `insertFavorite(favorite)`,
  `deleteFavorite(id)`.
- **Транзакции:** `replaceList(listKey, entries, updatedAt)` и
  `replaceGenres(animeId, genres)` — атомарно очищают и записывают данные.

Почему таблицы разделены:

- `favorites` не зависит от кэша: обновление или очистка списков не сбрасывает избранное;
- `anime_genre` и `translation` не затираются обновлением списка;
- `list_meta` и `details_meta` хранят время синхронизации отдельно, чтобы
  обновление списка не «омолаживало» детали и наоборот.

Маппинг Entity → доменные модели находится в `data/local/EntityMappers.kt`:
`AnimeEntity.toSummary()` и `AnimeEntity.toDetails(genres, isFavorite, synopsisTranslated)`.

---

## Экраны, ViewModel и UI-логика

Каждый экран следует одному паттерну:

- `*UiState` — `data class` с состоянием экрана;
- `*Event` — `sealed interface` событий пользователя;
- `*ViewModel` — принимает `AnimeRepository` через Hilt, обрабатывает события,
  собирает `StateFlow<UiState>`;
- `*Screen` — Composable, который подписывается на состояние через
  `collectAsStateWithLifecycle()` и вызывает `viewModel.onEvent(...)`.

### Главная (`ui/screen/top`)

- `TopViewModel` подписывается на `repository.observeTop(filter)` для каждого
  значения `TopFilter.entries` (4 подборки), объединяет их через
  `combine(sectionFlows)` и собирает `TopUiState(sections, isLoading, isRefreshing, error)`.
- В `init` вызывается `refresh(force = false)`.
- `refresh` запускает четыре запроса параллельно:
  `TopFilter.entries.map { async { repository.refreshTop(it, force) } }.awaitAll()`.
  Это ускоряет холодный старт.
- `TopEvent.Refresh` вызывает `refresh(force = true)` (pull-to-refresh),
  `TopEvent.ErrorShown` сбрасывает ошибку.
- Скелетон показывается только если данных нет совсем: `isLoading = !loaded && lists.all { it.isEmpty() }`.
  Если кэш уже есть, он отображается сразу.
- UI: `TopScreen` с `PullToRefreshBox`, заголовок с логотипом и переключателем темы,
  четыре секции `HomeSection` с горизонтальными `LazyRow`.
- Компактная карточка `AnimePosterCard` клипает только постер, а не всю колонку:
  это исправляет обрезание первых букв в названиях и подписях под карточками.

### Поиск (`ui/screen/search`)

`SearchViewModel` хранит три источника фильтров в `MutableStateFlow`:
`query`, `selectedGenre`, `selectedSort`, а также `genresExpanded`.
Значения запроса, жанра и сортировки сохраняются в `SavedStateHandle`
(ключи `search_query`, `search_genre_slug`, `search_sort`).

- `input = combine(query, selectedGenre, selectedSort)` — снимок фильтров.
- `results` — `Flow` из Room:
  - выбран жанр → `repository.observeGenre(slug, sort ?: POPULARITY)`;
  - текст от 2 символов → `repository.observeSearch(text, sort ?: POPULARITY)`;
  - текст короче 2 символов → пустой список;
  - пустой запрос, но выбрана сортировка → `repository.observeBrowse(sort)`;
  - иначе → пустой список (показываются подсказки).
  Переключение источника сделано через `flatMapLatest`, поэтому старый поток
  результатов автоматически отменяется.
- `uiState` собирается через `combine(input, results, isSearching, hasSearched, error)`,
  затем объединяется с `genresExpanded`, и всё это через
  `stateIn(WhileSubscribed(5000))`.
- События (`SearchEvent`): `QueryChanged`, `SelectGenre`, `SelectSort`,
  `ToggleGenres`, `ClearQuery`, `Retry`, `ErrorShown`.
- Ввод текста: `onQueryChanged` сбрасывает выбранный жанр, сохраняет сортировку
  и запускает `performSearch` с debounce 300 мс; предыдущий `searchJob` отменяется.
  При запросе короче 2 символов поиск не запускается.
- Выбор жанра: `onGenreSelected` очищает текст, запускает `performGenreSearch`.
  Повторное нажатие на тот же жанр снимает фильтр; если выбрана сортировка,
  открывается каталог `browse`.
- Сортировка: `onSortSelected` переключает выбранный `SearchSort`; повторное
  нажатие возвращает сортировку по умолчанию. `SearchSort` содержит `apiSort`:
  `POPULARITY = "-userCount"`, `RATING = "-averageRating"`,
  `NEWEST = "-startDate"`, `OLDEST = "startDate"`.
- `clear()` сбрасывает запрос, жанр, сортировку и флаги состояния.
- `retry()` повторяет последний сценарий с `force = true`.

UI (`SearchScreen`):

- шапка «Поиск» с переключателем темы;
- `OutlinedTextField` с placeholder «Поиск…», иконкой поиска и кнопкой очистки;
- `SortFilterRow` — горизонтальная лента `SortChip` с иконками
  (`LocalFireDepartment`, `Star`, `AutoAwesome`, `History`), плавной сменой цвета
  через `animateColorAsState` и ripple;
- `GenreSection` — кнопка «По жанрам» с шевроном и `AnimatedVisibility`:
  раскрывается `FlowRow` со всеми жанрами из `GenreCatalog.popular` (30 категорий)
  в прокручиваемой области; выбранный жанр подсвечен;
- `SearchContent` показывает: подсказку «Введите хотя бы 2 символа», популярные
  запросы, скелетон, ошибку с повтором, «Ничего не найдено» или список `AnimeList`.

### Детали (`ui/screen/details`)

- `DetailsViewModel` получает `animeId` из type-safe маршрута:
  `savedStateHandle.toRoute<DetailsRoute>().animeId`.
- `uiState` объединяет `repository.observeDetails(animeId)` с флагами
  `error`, `hasLoaded`, `isTranslating`.
- `DetailsEvent.SetFavorite` вызывает `repository.setFavorite(animeId, favorite)`;
  `Retry` — `refresh(force = true)`; `ErrorShown` сбрасывает ошибку.
- `refresh(force)` вызывает `repository.refreshDetails(animeId, force)`. При успехе
  запускается `ensureRussianSynopsis(animeId)`: перевод идёт в фоне, а
  `isTranslating` показывает индикатор. Русский текст подменяется сам, когда
  приходит из Room.
- UI: постер с градиентом и скримом, кнопки «Назад» и «Избранное»,
  характеристики, жанры с раскрытием «+N», описание с `maxLines` и кнопкой
  «Подробнее» (состояние в `rememberSaveable`), трейлер, Snackbar ошибок.

### Избранное (`ui/screen/favorites`)

- `FavoritesViewModel` подписан на `repository.observeFavorites()`, маппит в
  `FavoritesUiState` и отдаёт через `stateIn`.
- `FavoritesEvent.Remove` вызывает `repository.setFavorite(id, false)`.
- Экран работает полностью офлайн: данные читаются только из Room.
- UI: шапка со счётчиком и переключателем темы, список `AnimeCard` с кнопкой
  удаления в слоте `trailing`, пустое состояние с подсказкой.

### Тема, фон и загрузочный экран

- `core/ThemePreferences` — `@Singleton` с `SharedPreferences`:
  `isDark: StateFlow<Boolean>`, методы `toggle()` и `setDark(value)`.
  По умолчанию включена тёмная тема.
- `ui/theme/ThemeViewModel` — тонкая Hilt-обёртка над `ThemePreferences`.
- `ThemeToggle` / `ThemeToggleButton` — круглая кнопка с иконкой солнца/луны;
  `Surface(onClick)` даёт ripple. Используется в шапках главной, поиска и избранного.
- `MainActivity` собирает `isDark` через `collectAsStateWithLifecycle()`, передаёт
  его в `AniTrackTheme(darkTheme = isDark)` и в `LaunchedEffect(isDark)` обновляет
  `enableEdgeToEdge(...)`: на тёмной теме иконки системных баров светлые,
  на светлой — тёмные.
- `ui/theme/Color.kt` содержит две палитры (`LightColors` и `DarkColors`) и цвета
  фоновых градиентов; `AppBackground` выбирает градиент по яркости текущего фона.
- `AniTrackApp` задаёт `LocalContentColor = onBackground`, чтобы текст без явного
  цвета оставался читаемым на градиенте.
- `ui/splash/SplashScreen` — загрузочный экран поверх приложения: векторный фон
  `res/drawable/splash_background.xml` (ночное небо, луна, звёзды, холмы, тории,
  силуэт) размывается через `Modifier.blur(26.dp)` и затемняется градиентом,
  по центру — градиентный логотип `AppLogo` с иконкой Play, название `AniTrack`
  и индикатор загрузки. Экран держится 1350 мс и плавно исчезает за 420 мс;
  `rememberSaveable` в `MainActivity` не даёт показывать его повторно при повороте.
- `AniTrackApplication` реализует `ImageLoaderFactory` для Coil:
  crossfade, кэш в памяти 25% доступной памяти, дисковый кэш 256 МБ
  в `cacheDir/image_cache`.

---

## Навигация и переиспользуемые компоненты

- `ui/navigation/Destinations.kt` — type-safe маршруты Navigation Compose 2.8:
  `@Serializable data object TopRoute`, `SearchRoute`, `FavoritesRoute` и
  `@Serializable data class DetailsRoute(val animeId: String)`. Аргумент передаётся
  как поле data-класса, без строковых ключей и ручного `Bundle`.
- `AnimeNavHost` — единственный `NavHost` приложения:
  - нижняя навигация (`NavigationBar`) видна только на корневых вкладках
    «Главная», «Поиск», «Избранное»;
  - экран деталей открывается поверх и скрывает нижнюю панель;
  - переходы анимированы `fadeIn`/`slideInHorizontally` и обратными `fadeOut`/`slideOutHorizontally`;
  - `Scaffold` прозрачный, потому что фон рисует `AppBackground` под всем `NavHost`.
- Переиспользуемые компоненты (`ui/components`):
  - `AnimeCard` — карточка для вертикальных списков, параметр `trailing` позволяет
    добавить кнопку удаления в избранном без дублирования кода;
  - `AnimePosterCard` — компактная карточка для горизонтальных подборок;
  - `FeaturedAnimeCard` — большой баннер для первого места;
  - `ScoreBadge` — бейдж рейтинга со звездой;
  - `AnimeList` — список карточек с одинаковыми отступами;
  - `StateViews` — `SkeletonList`, `EmptyState`, `ErrorState`, `ErrorSnackbar`, `LoadingState`;
  - `ThemeToggle` — переключатель темы.
- Форматирование (`ui/format/AnimeFormat.kt`): `formatScore` (8.886 → «8.9» с точкой),
  `subtypeLabel` (TV → «Сериал», movie → «Фильм» и т. д.),
  `statusLabel` (current → «Выходит», finished → «Завершён» и т. д.).

---

## Внедрение зависимостей (Hilt)

- `AniTrackApplication` помечен `@HiltAndroidApp`.
- `MainActivity` — `@AndroidEntryPoint`, получает `ThemePreferences` через
  `@Inject lateinit var`.
- ViewModel помечены `@HiltViewModel` и получают зависимости через `@Inject constructor`.
- Модули (`di/`):

| Модуль | Что предоставляет |
|---|---|
| `NetworkModule` | `Json`, `OkHttpClient`, `Retrofit`, `KitsuApi`, `TranslationApi` |
| `DatabaseModule` | `AppDatabase` (Room) и `AnimeDao` |
| `RepositoryModule` | `@Binds` `AnimeRepositoryImpl` → `AnimeRepository` |
| `DispatcherModule` | `@IoDispatcher CoroutineDispatcher = Dispatchers.IO` |
| `AppModule` | `@Binds` `SystemTimeProvider` → `TimeProvider` |
| `Qualifiers` | аннотация `@IoDispatcher` |

Благодаря DI репозиторий и диспетчеры подменяются в unit-тестах без Hilt и Android.

---

## Тестирование

Unit-тесты лежат в `app/src/test/java/ru/study/anitrack/`:

| Тест | Что проверяет |
|---|---|
| `core/CachePolicyTest` (3 теста) | `isExpired`: отсутствие записи, истёкший TTL, свежий кэш |
| `ui/screen/top/TopViewModelTest` (1 тест) | Сборка `TopViewModel` с фейковым `AnimeRepository`: 4 секции, загрузка, отсутствие ошибки |
| `ui/screen/search/SearchViewModelTest` (2 теста) | Выбор сортировки запускает `refreshBrowse` и применяется к текстовому поиску; выбор жанра сохраняет сортировку; повторный тап сбрасывает жанр; раскрытие жанров меняет `genresExpanded` |

Тесты используют `StandardTestDispatcher` / `UnconfinedTestDispatcher`,
`Dispatchers.setMain`, `advanceUntilIdle()` и фейковый репозиторий вместо сети и Room.

Запуск тестов:

```powershell
.\gradlew.bat testDebugUnitTest
```

---

## Запуск и сборка

1. Открыть проект в Android Studio (подойдёт JDK 17 или новее; сборка проверялась на JDK 21).
2. `local.properties` уже содержит путь к Android SDK (`sdk.dir`); при необходимости
   поправить под свою машину.
3. Собрать: `gradlew.bat assembleDebug` или нажать Run в Android Studio.
4. Запустить на эмуляторе или устройстве с Android 7.0+ (minSdk 24). Для первой
   загрузки нужен интернет.

Готовая debug-сборка лежит в корне проекта: `AniTrack-debug.apk`.
Установить её можно через `adb install AniTrack-debug.apk` или скопировав на устройство.

Сборка и тесты из консоли (PowerShell, Windows):

```powershell
$env:JAVA_HOME = "C:\Users\<пользователь>\.jdks\jbr-17.0.14"   # пример, укажите свой JDK 17+
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

Путь к проекту лучше держать без кириллицы (например,
`C:\Users\<пользователь>\AndroidStudioProjects\SemesterMobile`), тогда сборка
и unit-тесты запускаются напрямую, без обходных путей.

Проверка офлайн-режима: открыть «Главную» → включить авиарежим → закрыть и снова
открыть приложение → данные видны из кэша; при pull-to-refresh появляется Snackbar
«Нет подключения к интернету».

---

## Соответствие критериям

| Критерий | Где смотреть |
|---|---|
| MVVM, разделение слоёв | пакеты `data`, `domain`, `ui`; `ViewModel` не знает про Retrofit/Room |
| UiState как data class | `TopUiState`, `SearchUiState`, `FavoritesUiState`, `DetailsUiState` |
| События через ViewModel | `TopEvent`, `SearchEvent`, `FavoritesEvent`, `DetailsEvent` + `onEvent()` |
| Repository как SSOT | `AnimeRepositoryImpl`: `observe*` из Room, `refresh*`/`search*` в сеть |
| Retrofit + sealed Result | `KitsuApi`, `TranslationApi`, `ApiResult` (`Success`/`Error`) |
| Coroutines, отмена | `viewModelScope`, `stateIn(WhileSubscribed)`, отмена `Job` в debounce, `flatMapLatest`, проброс `CancellationException` |
| Загрузка/ошибки в UI | `SkeletonList`, `LoadingState`, `ErrorState`, `ErrorSnackbar` |
| StateFlow/реактивность | `combine(...).stateIn(...)` + `collectAsStateWithLifecycle` |
| Поворот экрана | `ViewModel` + `SavedStateHandle` (запрос, жанр, сортировка) + `rememberSaveable` (описание, жанры, сплэш) |
| Навигация | `Destinations.kt`: `@Serializable` routes, `DetailsRoute(animeId)`, нижняя панель только на корневых вкладках |
| Кэш/офлайн | Room + `CachePolicy`; старт без сети, сохранение описаний при обновлении списков |
| «Кэш → сеть» | `refreshTop`/`search*`/`refreshBrowse`: отдают кэш сразу, сеть только при истёкшем TTL или `force` |
| Интеграция API | `KitsuApi` (JSON:API, sort/filter/sparse fieldsets), `NetworkModule`, DTO и `DtoMappers` |
| Локализация | `GenreRu`, `TranslationApi`, `TranslationParser`, таблицы `translation` и `genre_translation` |
| Переиспользуемые компоненты | `AnimeCard` со слотом `trailing`, `AnimePosterCard`, `AnimeList`, `ScoreBadge`, `EmptyState`, `ThemeToggle` |
| Тема | `ThemePreferences`, `ThemeViewModel`, `AniTrackTheme`, `AppBackground`, динамические системные бары |
| Поиск | сортировки `SearchSort` с иконками, раскрывающийся `GenreSection`, подсветка выбора и ripple, debounce 300 мс |
| Загрузочный экран | `ui/splash/SplashScreen.kt`, `res/drawable/splash_background.xml`, `AppLogo` |
| DI | Hilt-модули `NetworkModule`, `DatabaseModule`, `RepositoryModule`, `DispatcherModule`, `AppModule` |
| Тесты | `CachePolicyTest`, `TopViewModelTest`, `SearchViewModelTest` |

---

## Команда (2 человека)

- **Data:** Retrofit, DTO, Room, TTL, Hilt-модули, перевод и локализация, тесты TTL.
- **UI:** навигация, 4 экрана, компоненты, состояния загрузки/ошибок, тема, сплэш, поиск и фильтры.
- Контракт (доменные модели + `AnimeRepository`) согласуется первым коммитом.
