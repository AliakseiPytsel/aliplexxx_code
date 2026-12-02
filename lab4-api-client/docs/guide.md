# Лабораторная работа №4 — полный разбор

# Часть 1. Суть работы

Нужно было сделать Android-приложение, которое:

1. **Берёт данные из стороннего API** через интернет. API выбирается из списка
   <https://github.com/public-apis/public-apis> и согласуется с преподавателем.
2. Состоит **из двух экранов на Fragment**: первый — **список** (`RecyclerView`), второй — **подробная информация**
   об элементе списка.
3. Имеет **классы модели** под ответы API.
4. Работает с сетью через **OkHttp** и **Retrofit**.
5. (Часть 2) Построено по паттерну **MVVM** с архитектурными компонентами **ViewModel** и **LiveData**.

**Выбранный API — Spaceflight News API** (раздел *News* в public-apis): новости о космонавтике со всех
крупных сайтов (NASA, SpaceNews, Spaceflight Now, ESA…). Ключ не нужен, работает по HTTPS.
Отдаёт JSON, умеет постраничную выдачу (`limit`/`offset`) и поиск (`search`).

Чему учит работа:
- как Android-приложение ходит в сеть и почему **нельзя делать это в главном потоке**;
- что такое **HTTP-запрос и ответ**, методы, коды, **JSON** и как он превращается в Java-объекты;
- как **Retrofit** + **OkHttp** + **Gson** делают это почти без ручного кода;
- как устроены **Fragment**, **RecyclerView** и переход между экранами;
- что такое **MVVM** и зачем нужны **ViewModel** и **LiveData**.

---

# Часть 2. Как делали работу (по шагам)

1. **Выбрали API** без ключа, с картинками и с двумя удобными запросами: «список» и «одна запись по id».
   Проверили, что он есть в public-apis, и изучили формат ответа в документации `/v4/docs/`.
2. **Создали проект** со структурой Android Studio (Java, как в прошлых работах) и подключили библиотеки в
   `app/build.gradle.kts`: Retrofit, OkHttp, Gson-конвертер, Glide, RecyclerView, Fragment, Lifecycle, Material.
3. **Написали модели** `Article`, `Author`, `ArticlesResponse` по JSON из документации.
4. **Описали API интерфейсом** `SpaceflightNewsApi` и **настроили клиент** `ApiClient` (OkHttp + Retrofit).
5. **Сделали репозиторий** `ArticleRepository`: он выполняет запросы асинхронно и превращает ошибки в понятный текст.
6. **Сделали ViewModel** для каждого экрана: состояние экрана хранится в `LiveData`.
7. **Сделали фрагменты и разметки**: список с адаптером и экран статьи. Переход идёт через `FragmentManager` и back stack.
8. **Добавили удобства**: поиск, обновление свайпом, подгрузку при прокрутке, обработку ошибок, тёмную тему.
9. **Написали unit-тесты**: на локальном тестовом сервере (MockWebServer) проверили, что Retrofit строит
   правильные URL, а Gson правильно разбирает JSON. Все 12 тестов проходят.

---

# Часть 3. MVVM: кто за что отвечает

```
┌─────────────────────────────┐   действия пользователя   ┌──────────────────────────┐
│  VIEW                        │ ───────────────────────▶ │  VIEWMODEL                │
│  ArticleListFragment          │  refresh(), search(),    │  ArticleListViewModel      │
│  ArticleDetailFragment        │  onListEndReached()...   │  ArticleDetailViewModel    │
│  (+ разметки XML, адаптер)    │                          │                            │
│                               │ ◀─────────────────────── │  MutableLiveData<...>      │
│  observe(...) → render()      │   LiveData: список,      │                            │
└─────────────────────────────┘   загрузка, ошибка        └────────────┬─────────────┘
                                                                         │ loadArticles(...)
                                                                         ▼
                                                           ┌──────────────────────────┐
                                                           │  MODEL                     │
                                                           │  ArticleRepository         │
                                                           │  SpaceflightNewsApi (Retrofit)
                                                           │  Article, ArticlesResponse │
                                                           └────────────┬─────────────┘
                                                                         │ HTTPS GET, JSON
                                                                         ▼
                                                           api.spaceflightnewsapi.net
```

- **Model** — данные и работа с ними: классы модели, Retrofit-интерфейс, репозиторий. Ничего не знает об экранах.
- **View** — фрагменты и XML. Только **показывают** состояние и **передают** нажатия во ViewModel. В сеть не ходят.
- **ViewModel** — посредник. Хранит **состояние экрана** в `LiveData`, получает данные из репозитория,
  **не держит ссылок на View/Activity/Fragment**, поэтому **переживает поворот экрана**.

**Почему это удобно.** При повороте Activity и фрагменты уничтожаются и создаются заново. Если бы
данные лежали во фрагменте, их пришлось бы загружать снова (или сохранять в Bundle, как в ЛР №2). ViewModel
живёт дольше: новый фрагмент получает **ту же** ViewModel, подписывается на её LiveData и сразу получает
последние данные. Повторного запроса в сеть нет.

---

# Часть 4. Слой данных (Model)

## Модели: `Article`, `Author`, `ArticlesResponse`

Ответ на `GET /v4/articles/?limit=20&offset=0`:

```json
{
  "count": 31250,
  "next": "https://api.spaceflightnewsapi.net/v4/articles/?limit=20&offset=20",
  "previous": null,
  "results": [
    {
      "id": 28451,
      "title": "Starship completes orbital refueling test",
      "authors": [{"name": "Jeff Foust", "socials": null}],
      "url": "https://spacenews.com/...",
      "image_url": "https://spacenews.com/.../starship.jpg",
      "news_site": "SpaceNews",
      "summary": "SpaceX transferred propellant ...",
      "published_at": "2026-11-30T18:05:00Z",
      "updated_at": "2026-11-30T18:20:11Z",
      "featured": true,
      "launches": [], "events": []
    }
  ]
}
```

Каждому ключу JSON соответствует поле класса:

```java
@SerializedName("image_url")
private String imageUrl;
```

`@SerializedName` сообщает Gson, из какого ключа JSON брать значение. Без неё Gson искал бы ключ `imageUrl`.
Массив `authors` превращается в `List<Author>`, а объект в `results` — в `Article`.
Ключи, для которых нет полей (`launches`, `events`, `socials`), Gson просто пропускает.

Геттеры защищены от `null`: `getResults()` и `getAuthors()` возвращают пустой список, если поля нет в ответе.
`hasMore()` проверяет, что `next != null`, то есть на сервере есть следующая страница.

## `SpaceflightNewsApi` — описание API для Retrofit

```java
@GET("v4/articles/")
Call<ArticlesResponse> getArticles(@Query("limit") int limit,
                                   @Query("offset") int offset,
                                   @Query("search") String search);

@GET("v4/articles/{id}/")
Call<Article> getArticle(@Path("id") int id);
```

- `@GET("...")` — HTTP-метод и путь относительно базового URL.
- `@Query("limit")` добавляет к URL `?limit=20`. Если значение `null`, параметр не добавляется:
  так без поиска уходит запрос без `search`.
- `@Path("id")` подставляет значение в `{id}` в пути.
- `Call<T>` — ещё не выполненный запрос. Тип `T` — то, во что Gson превратит тело ответа.

Реализацию интерфейса мы **не пишем**: `retrofit.create(SpaceflightNewsApi.class)` создаёт её сам
(через динамический прокси Java).

## `ApiClient` — настройка OkHttp и Retrofit

```java
HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

OkHttpClient okHttpClient = new OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(logging)
        .build();

Retrofit retrofit = new Retrofit.Builder()
        .baseUrl("https://api.spaceflightnewsapi.net/")
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build();
```

- **OkHttp** реально отправляет байты по сети: соединения, HTTPS, таймауты.
- **Interceptor** (перехватчик) видит каждый запрос и ответ. `HttpLoggingInterceptor` пишет их в Logcat:
  `--> GET https://...` и `<-- 200 ... (312ms)`. Через перехватчики также добавляют заголовки (например, токен).
- **Retrofit** строит запрос из аннотаций интерфейса и отдаёт его OkHttp.
- **GsonConverterFactory** — конвертер: JSON → Java-объект.
- Клиент создаётся **один раз** (Singleton, `getApi()`), потому что у OkHttp свой пул потоков и соединений.

## `ArticleRepository` — репозиторий

ViewModel не работает с Retrofit напрямую, она вызывает репозиторий:

```java
public Call<ArticlesResponse> loadArticles(int offset, String search,
                                           ResultCallback<ArticlesResponse> callback) {
    Call<ArticlesResponse> call = api.getArticles(PAGE_SIZE, offset, search);
    call.enqueue(new RetrofitCallback<>(callback));
    return call;
}
```

- **`enqueue()`** — асинхронный вызов: запрос уходит в **фоновый поток** OkHttp, а метод сразу возвращает управление.
  Главный поток не блокируется, приложение не зависает.
- Когда ответ пришёл, Retrofit на Android **сам переключается в главный поток** и вызывает `onResponse` или `onFailure`.
- `RetrofitCallback` переводит ответ в простой вид, который нужен ViewModel:
  - `onResponse` + `isSuccessful()` (код 200–299) → `onSuccess(данные)`;
  - `onResponse` с кодом 404 → «Статья не найдена (код 404)», с другим кодом → «Сервер вернул ошибку (код 500)»;
  - `onFailure` (запрос вообще не прошёл): `UnknownHostException` → «Нет подключения к интернету»,
    `SocketTimeoutException` → «Сервер долго не отвечает», испорченный JSON → «Не удалось разобрать ответ сервера».
  - Если запрос отменили сами (`call.isCanceled()`), ошибку не показываем.
- Метод возвращает `Call`, чтобы ViewModel могла **отменить** запрос.

---

# Часть 5. ViewModel и LiveData

## `ArticleListViewModel`

```java
private final MutableLiveData<List<Article>> articles = new MutableLiveData<>(Collections.emptyList());
private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
private final MutableLiveData<Boolean> loadingMore = new MutableLiveData<>(false);
private final MutableLiveData<String> error = new MutableLiveData<>(null);

public LiveData<List<Article>> getArticles() { return articles; }
```

- **LiveData** — контейнер с данными, на который можно **подписаться**. Когда значение меняется, все подписчики
  получают новое. Подписчик учитывает **жизненный цикл**: данные приходят, только когда экран активен,
  а при уничтожении экрана подписка удаляется сама, поэтому утечек памяти нет.
- **MutableLiveData** можно менять (`setValue`/`postValue`). Наружу отдаём тип `LiveData`, чтобы фрагмент не мог
  менять данные сам.
- Состояние экрана — это четыре значения: **список**, **идёт загрузка**, **идёт подгрузка**, **текст ошибки**.

Первая загрузка запускается **в конструкторе** ViewModel. ViewModel создаётся один раз на экран, поэтому при
повороте запрос не повторяется.

Методы, которые вызывает фрагмент:
- `refresh()` — загрузить первую страницу заново (свайп вниз);
- `search(text)` — новый поиск; пустая строка сбрасывает поиск; одинаковый запрос дважды не отправляется;
- `onListEndReached()` — долистали до конца, нужна следующая страница. Не срабатывает, если загрузка уже
  идёт, если страниц больше нет или если прошлая подгрузка упала с ошибкой;
- `retry()` — кнопка «Повторить»;
- `onErrorShown()` — фрагмент показал Snackbar, ошибку можно убрать. Иначе после поворота она показалась бы снова.

Главный метод `load(reset)`:
1. Отменяет предыдущий запрос (например, если пользователь быстро сменил поиск).
2. `offset = reset ? 0 : nextOffset`: первая страница или следующая.
3. Ставит `loading` или `loadingMore` в `true`, `error` в `null`.
4. Вызывает репозиторий. В `onSuccess`: при `reset` список заменяется, иначе новая страница **дописывается**
   к старой; `nextOffset` увеличивается на размер страницы. В `onError` в `error` кладётся текст ошибки.

**`setValue` или `postValue`?** `setValue` можно вызывать только из главного потока, а `postValue` — из любого.
Колбэк Retrofit на Android уже приходит в главный поток, поэтому используется `setValue`.

**`onCleared()`** вызывается, когда экран закрыт навсегда (не при повороте). Там незаконченный запрос
отменяется (`call.cancel()`).

## `ArticleDetailViewModel`

Работает так же, но для одной статьи. `loadArticle(id)` проверяет `if (id == articleId) return;`. После поворота
фрагмент снова вызывает `loadArticle`, но статья уже загружена или загружается, поэтому повторного запроса нет.

---

# Часть 6. Экраны (View)

## `MainActivity` — контейнер для фрагментов

```java
if (savedInstanceState == null) {
    getSupportFragmentManager().beginTransaction()
            .setReorderingAllowed(true)
            .add(R.id.fragment_container, ArticleListFragment.class, null)
            .commit();
}
```

- Разметка `activity_main.xml` содержит только верхнюю панель (`MaterialToolbar`) и `FragmentContainerView`.
- Фрагмент со списком добавляется **только при первом запуске**. После поворота `FragmentManager` восстанавливает
  фрагменты сам; если добавить фрагмент ещё раз, на экране окажутся два списка.
- `addOnBackStackChangedListener` показывает стрелку «Назад» в панели, только когда открыт второй экран.
- `onSupportNavigateUp()` обрабатывает нажатие на стрелку так же, как системную кнопку «Назад».
- `applySystemBarInsets` добавляет отступы, чтобы панель не залезала под статус-бар (как в ЛР №2).

## `ArticleListFragment` — экран 1

```java
public ArticleListFragment() {
    super(R.layout.fragment_article_list);
}
```
Фрагмент сам «надувает» (inflate) разметку, переданную в конструктор. Вся настройка идёт в `onViewCreated`:

1. `viewModel = new ViewModelProvider(this).get(ArticleListViewModel.class);`
   `ViewModelProvider` возвращает **существующую** ViewModel этого фрагмента (после поворота) или создаёт новую.
2. Находим View, настраиваем `RecyclerView`: `LinearLayoutManager` (вертикальный список), адаптер, разделители
   `MaterialDividerItemDecoration`.
3. **Подписываемся** на LiveData:
   ```java
   viewModel.getArticles().observe(getViewLifecycleOwner(), articles -> {
       adapter.submitList(articles);
       render();
   });
   ```
   `getViewLifecycleOwner()` — жизненный цикл **View** фрагмента. Когда фрагмент уходит в back stack, его View
   уничтожается, и подписка снимается сама.
4. `render()` рисует экран по текущему состоянию: центральная крутилка при первой загрузке, крутилка
   `SwipeRefreshLayout` при обновлении, маленькая крутилка внизу при подгрузке, сообщение «Ошибка + Повторить»
   или «Ничего не найдено» для пустого списка, Snackbar, если ошибка случилась при уже показанном списке.

**Бесконечная прокрутка.** `RecyclerView.OnScrollListener.onScrolled`: если последняя видимая строка ближе 5 строк
к концу, вызывается `viewModel.onListEndReached()`.

**Поиск.** `TextInputEditText` с `imeOptions="actionSearch"`. На клавиатуре появляется кнопка «Найти», её нажатие
ловит `setOnEditorActionListener`, и вызывается `viewModel.search(...)`. Если поле очистить (крестик
`endIconMode="clear_text"`), `TextWatcher` вызывает `search(null)`, и снова показываются все статьи.

**Переход на второй экран:**
```java
getParentFragmentManager().beginTransaction()
        .setReorderingAllowed(true)
        .replace(R.id.fragment_container, ArticleDetailFragment.class,
                 ArticleDetailFragment.createArguments(article.getId()))
        .addToBackStack(null)
        .commit();
```
- `replace` ставит в контейнер второй фрагмент вместо первого.
- `addToBackStack` запоминает транзакцию: кнопка «Назад» отменит её и вернёт список. Фрагмент списка
  и его ViewModel при этом не уничтожаются, поэтому данные и позиция прокрутки сохраняются.
- **Данные передаются через аргументы (Bundle)**, а не через конструктор: система пересоздаёт фрагменты
  пустым конструктором (например, при повороте) и возвращает им тот же Bundle.

## `ArticleAdapter` — адаптер RecyclerView

- **RecyclerView** не создаёт View на каждую из сотен статей. Он создаёт столько строк, сколько видно на экране
  (плюс пару запасных), и **переиспользует** их при прокрутке.
- **Adapter** связывает данные с RecyclerView:
  - `onCreateViewHolder` надувает `item_article.xml` и создаёт `ViewHolder`;
  - `onBindViewHolder` заполняет строку данными статьи под номером `position`.
- **ViewHolder** хранит ссылки на `ImageView`/`TextView` строки, чтобы не вызывать `findViewById` при каждой прокрутке.
- **ListAdapter + DiffUtil**: при `submitList(новыйСписок)` адаптер сам сравнивает старый и новый списки
  (`areItemsTheSame` сравнивает по id, `areContentsTheSame` — по содержимому) и обновляет только изменившиеся
  строки, с анимацией. Вызывать `notifyDataSetChanged()` вручную не нужно.
- **Glide** загружает картинку по URL в фоне, кэширует её, ставит заглушку `image_placeholder`, пока картинка
  грузится или если загрузить её не удалось, и обрезает под размер (`centerCrop`).
- Нажатие на строку передаётся фрагменту через интерфейс `OnArticleClickListener`.

## `ArticleDetailFragment` — экран 2

- `createArguments(id)` кладёт id в Bundle; в `onViewCreated` id читается через `requireArguments().getInt(...)`.
- ViewModel загружает статью вторым запросом `GET v4/articles/{id}/`.
- `bind(article)` заполняет экран: картинка (Glide), источник, заголовок, дата публикации (`DateFormatter`), авторы,
  отметка «★ Избранная статья», текст, дата обновления.
- Кнопка **«Читать полностью на сайте»** открывает статью в браузере **неявным Intent**:
  `new Intent(Intent.ACTION_VIEW, Uri.parse(url))`. Если браузера нет, показывается Toast.

---

# Часть 7. Что происходит при запуске (по шагам)

1. Система запускает `MainActivity`; та добавляет `ArticleListFragment`.
2. Фрагмент в `onViewCreated` получает ViewModel. Она **создаётся** и в конструкторе вызывает `refresh()`.
3. `loading = true`, и на экране появляется крутилка.
4. Репозиторий вызывает `api.getArticles(20, 0, null).enqueue(...)`. OkHttp в **фоновом потоке** отправляет
   `GET https://api.spaceflightnewsapi.net/v4/articles/?limit=20&offset=0`.
5. Сервер отвечает `200 OK` с JSON, и Gson превращает его в `ArticlesResponse`.
6. Retrofit вызывает `onResponse` в **главном потоке**, а ViewModel делает `articles.setValue(список)` и `loading.setValue(false)`.
7. Наблюдатели фрагмента срабатывают: `adapter.submitList(...)` и `render()`. Список на экране.
8. Нажатие на статью → транзакция `replace` + `addToBackStack` → `ArticleDetailFragment` → своя ViewModel →
   `GET v4/articles/{id}/` → экран статьи.
9. Поворот экрана: Activity и фрагменты пересоздаются, ViewModel остаются. Фрагменты подписываются заново
   и сразу получают сохранённые данные. Запросов нет.
10. «Назад»: транзакция отменяется, View списка создаётся заново и подписывается на ту же ViewModel.
    Список и позиция прокрутки на месте.

---

# Часть 8. Тесты

`app/src/test/.../SpaceflightNewsApiTest.java` использует **MockWebServer** — настоящий HTTP-сервер на компьютере,
который отдаёт заранее заданный JSON. Интернет не нужен, ответ всегда одинаковый. Тесты проверяют:
- путь запроса: `/v4/articles/?limit=20&offset=0` без поиска и `...&search=mars%20rover` с поиском;
- путь для одной статьи: `/v4/articles/28451/`;
- что Gson заполнил все поля (`image_url` → `imageUrl`, авторы через запятую, `featured`);
- что последняя страница (`next: null`) даёт `hasMore() == false`;
- тексты ошибок репозитория: код 500, код 404, испорченный JSON.

`DateFormatterTest` проверяет форматирование даты: `2024-05-01T12:34:56Z` → `1 мая 2024, 12:34`, перевод
в часовой пояс Минска, дробные секунды, неизвестный формат.

---

# Часть 9. Вопросы, которые могут задать на защите

**Почему именно Retrofit, а не только OkHttp?** OkHttp — это HTTP-клиент: с ним нужно вручную собирать URL,
читать тело ответа как строку и разбирать JSON. Retrofit позволяет описать API интерфейсом с аннотациями,
сам строит запросы и с помощью конвертера отдаёт готовые объекты. Внутри он всё равно использует OkHttp.

**Что будет, если вызвать `execute()` в главном потоке?** `NetworkOnMainThreadException`. Поэтому в приложении
используется `enqueue()`, а `execute()` — только в тестах, где главного потока Android нет.

**Где тут многопоточность?** Запрос выполняется в пуле потоков OkHttp (`Dispatcher` → `ExecutorService`).
Результат Retrofit возвращает в главный поток через `Handler(Looper.getMainLooper())`. Картинки Glide качает в своих
фоновых потоках.

**Почему ViewModel не хранит ссылку на фрагмент или Context?** ViewModel живёт дольше фрагмента. Если бы она держала
ссылку на старый фрагмент после поворота, получилась бы утечка памяти, а обращение к уничтоженному View привело бы
к падению. Поэтому ViewModel только выставляет данные в LiveData, а кто их рисует, она не знает.

**Чем `getViewLifecycleOwner()` отличается от `this` в `observe`?** У фрагмента два жизненных цикла: самого фрагмента
и его View. В back stack фрагмент жив, а View уничтожена. Если подписаться с `this`, при каждом возврате
добавлялся бы ещё один наблюдатель, и `render()` вызывался бы несколько раз для старых View.

**Зачем `@SerializedName`?** В JSON ключи в стиле `snake_case` (`image_url`), а в Java поля в стиле `camelCase`
(`imageUrl`). Аннотация задаёт соответствие.

**Зачем разрешение INTERNET?** Без него любой сетевой запрос завершится `SecurityException`. Разрешение обычное
(normal), поэтому спрашивать пользователя не нужно: достаточно строки в манифесте.

**Зачем DiffUtil?** Чтобы при добавлении следующей страницы не перерисовывать весь список, а вставить только
новые строки. Это быстрее, и прокрутка не сбивается.
