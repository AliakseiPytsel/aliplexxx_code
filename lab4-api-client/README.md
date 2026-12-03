# ЛР №4 — клиент для стороннего API (Android, Java)

Приложение **«Космические новости»** показывает свежие новости о космонавтике из открытого
**Spaceflight News API**.

| | |
|---|---|
| **API** | Spaceflight News API v4 |
| **Сайт / документация** | <https://spaceflightnewsapi.net>, <https://api.spaceflightnewsapi.net/v4/docs/> |
| **В списке public-apis** | раздел **News** → *Spaceflight News*: «Spaceflight related news 🚀», Auth: No, HTTPS: Yes, CORS: Yes |
| **Ключ API** | не нужен |
| **Базовый URL** | `https://api.spaceflightnewsapi.net/` |
| **Список** | `GET v4/articles/?limit=20&offset=0&search=mars` |
| **Одна статья** | `GET v4/articles/{id}/` |

**Как выполнено задание**

| Требование | Где сделано |
|---|---|
| Клиент для стороннего API под Android | весь проект |
| Два экрана на **Fragment** | `ArticleListFragment` (список), `ArticleDetailFragment` (подробности) |
| Список на **RecyclerView** | `ArticleListFragment` + `ArticleAdapter` (`ListAdapter` + `DiffUtil`) |
| Экран с детальной информацией | `ArticleDetailFragment`: картинка, источник, заголовок, дата, авторы, текст, кнопка «Читать полностью» |
| Классы модели для API | `Article`, `Author`, `ArticlesResponse` (Gson, `@SerializedName`) |
| Взаимодействие через **OkHttp** и **Retrofit** | `ApiClient` (OkHttpClient + HttpLoggingInterceptor + Retrofit + GsonConverterFactory), `SpaceflightNewsApi` |
| Паттерн **MVVM**, ViewModel, LiveData | `ArticleListViewModel`, `ArticleDetailViewModel`, `ArticleRepository` |

**Что ещё умеет:** поиск по статьям (кнопка «Найти» на клавиатуре, крестик сбрасывает поиск),
обновление свайпом вниз, бесконечная прокрутка (следующие 20 статей подгружаются при прокрутке),
крутилка загрузки, сообщения об ошибках с кнопкой «Повторить» (нет интернета, сервер не отвечает, ошибка сервера),
надпись «Ничего не найдено». После поворота экрана данные не загружаются заново: их хранит ViewModel.
Есть тёмная тема.

## Структура

```
app/src/main/java/com/example/spacenews/
├── MainActivity.java                 ← одна Activity, в неё подставляются фрагменты
├── data/
│   ├── model/                        ← МОДЕЛЬ (Model)
│   │   ├── Article.java              ← статья (поля JSON → поля Java)
│   │   ├── Author.java               ← автор
│   │   └── ArticlesResponse.java     ← страница списка: count, next, previous, results
│   ├── api/
│   │   ├── SpaceflightNewsApi.java   ← интерфейс Retrofit: @GET, @Query, @Path
│   │   └── ApiClient.java            ← настройка OkHttp + Retrofit (Singleton)
│   └── repository/
│       └── ArticleRepository.java    ← единая точка доступа к данным, enqueue(), тексты ошибок
├── ui/
│   ├── list/
│   │   ├── ArticleListFragment.java  ← ПРЕДСТАВЛЕНИЕ (View): экран 1
│   │   ├── ArticleListViewModel.java ← VIEWMODEL экрана 1: LiveData со списком, загрузкой, ошибкой
│   │   └── ArticleAdapter.java       ← адаптер RecyclerView
│   └── detail/
│       ├── ArticleDetailFragment.java   ← экран 2
│       └── ArticleDetailViewModel.java  ← VIEWMODEL экрана 2
└── util/DateFormatter.java           ← "2026-12-01T10:15:00Z" → "1 декабря 2026, 13:15"

app/src/main/res/layout/
├── activity_main.xml           ← Toolbar + FragmentContainerView
├── fragment_article_list.xml   ← поиск, SwipeRefreshLayout + RecyclerView, крутилки, сообщение об ошибке
├── item_article.xml            ← одна строка списка
└── fragment_article_detail.xml ← экран статьи

app/src/test/java/com/example/spacenews/
├── SpaceflightNewsApiTest.java ← тесты Retrofit/Gson/репозитория на локальном MockWebServer (8 тестов)
└── DateFormatterTest.java      ← тесты форматирования даты (4 теста)
```

Ответы на контрольные вопросы: [`docs/answers.md`](docs/answers.md) (Word: `docs/lab4-otvety-na-voprosy.docx`).
Полный разбор для защиты: [`docs/guide.md`](docs/guide.md) (Word: `docs/lab4-polnyi-razbor.docx`).
Каждая папка и каждая строка кода (таблицы «№ — код — что делает»): `docs/lab4-kazhdaya-papka-i-stroka.docx`.
Архив проекта без документов: `SpaceNews.zip` в корне репозитория.

## Как запустить

Android Studio и эмулятор ставятся так же, как в ЛР №2 (см. `README.md` в корне репозитория, шаги 1 и 4).

1. **File → Open…** и выберите папку **`lab4-api-client`**: в ней лежит `settings.gradle.kts`. Корень репозитория открывать не нужно.
2. **Trust Project**, затем дождитесь окончания **Gradle Sync**. Первый раз скачиваются Retrofit, OkHttp, Glide и AndroidX, это несколько минут.
3. Выберите эмулятор и нажмите **▶ Run 'app'**. **В эмуляторе должен быть интернет.**
4. Unit-тесты: правой кнопкой по папке `app/src/test/java` → **Run 'Tests in …'**.
   Им интернет не нужен: ответы сервера подставляет локальный MockWebServer.

## Что показать преподавателю

| Действие | Что будет |
|---|---|
| Запустить приложение | Крутилка, затем список: картинка, заголовок, начало текста, источник и дата |
| Прокрутить список вниз до конца | Внизу появляется маленькая крутилка, подгружаются следующие 20 статей |
| Потянуть список вниз | Список обновляется (`SwipeRefreshLayout`) |
| Ввести `mars` и нажать «Найти» на клавиатуре | Статьи только про Марс (запрос `?search=mars`) |
| Нажать крестик в поле поиска | Снова все статьи |
| Нажать на статью | Второй экран: большая картинка, источник, заголовок, дата, авторы, текст, кнопка «Читать полностью на сайте» |
| Стрелка «Назад» в панели или системная «Назад» | Возврат к списку на ту же позицию прокрутки |
| Повернуть экран на любом экране | Данные на месте, повторного запроса нет (видно в Logcat) |
| Включить авиарежим и потянуть список | Сообщение «Нет подключения к интернету» и кнопка «Повторить» |

**Запросы в Logcat:** внизу Studio откройте **Logcat** и введите в фильтр `okhttp`.
Для каждого запроса видно строку вида `--> GET https://api.spaceflightnewsapi.net/v4/articles/?limit=20&offset=0`,
а для ответа `<-- 200 https://... (312ms)`. Так пишет `HttpLoggingInterceptor` из OkHttp.

## Если что-то пошло не так

- **В списке «Нет подключения к интернету», хотя интернет есть:** в эмуляторе откройте браузер и проверьте сеть.
  Помогает **Device Manager → ⋮ → Cold Boot Now**.
- **Ошибка Gradle про JDK:** **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK** → встроенная **jbr-21**.
- **Картинка у какой-то статьи серая:** сайт-источник не отдал картинку. Glide в этом случае показывает заглушку, так и задумано.
