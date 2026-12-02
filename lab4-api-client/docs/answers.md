# Ответы на контрольные вопросы (ЛР №4)

**1. Какие библиотеки в Android используются для сетевого взаимодействия?**

- **`HttpURLConnection`** (`java.net`) — встроенный низкоуровневый HTTP-клиент из Java. Работает без библиотек,
  но потоки, разбор JSON и обработку ошибок приходится писать вручную.
- **OkHttp** (Square) — HTTP-клиент: HTTP/2, пул соединений, кэш, сжатие gzip, таймауты, повтор запросов,
  **перехватчики** (interceptors, например `HttpLoggingInterceptor` для логов). Синхронные (`execute()`) и
  асинхронные (`enqueue()`) вызовы.
- **Retrofit** (Square) — надстройка над OkHttp. API описывается Java-интерфейсом с аннотациями
  `@GET`, `@POST`, `@Path`, `@Query`, `@Body`, `@Header`, а реализацию создаёт сам Retrofit. Конвертеры
  (`converter-gson`, `converter-moshi`, `converter-jackson`) превращают ответ в Java-объекты. Поддерживает
  `Call`, RxJava, корутины Kotlin.
- **Volley** (Google) — очередь запросов с кэшем, удобна для небольших JSON-запросов и картинок.
- **Ktor Client** — HTTP-клиент для Kotlin (корутины, мультиплатформа).
- **Cronet** — сетевой стек Chromium (QUIC/HTTP/3).
- Библиотеки для картинок, которые сами качают их по сети: **Glide**, **Picasso**, **Coil**, **Fresco**.
- Разбор JSON: **Gson**, **Moshi**, **Jackson**, **kotlinx.serialization**, встроенный `org.json`.

**В этой работе:** OkHttp (HTTP-клиент, таймауты, логирование), Retrofit (интерфейс `SpaceflightNewsApi`),
Gson через `GsonConverterFactory` (JSON → `Article`), Glide (картинки статей).

**2. Перечислите методы HTTP-запросов.**

| Метод | Назначение | Тело запроса | Идемпотентный* |
|---|---|---|---|
| `GET` | получить ресурс | нет | да |
| `POST` | создать ресурс / отправить данные на обработку | да | нет |
| `PUT` | заменить ресурс целиком | да | да |
| `PATCH` | изменить часть ресурса | да | нет |
| `DELETE` | удалить ресурс | обычно нет | да |
| `HEAD` | как GET, но только заголовки, без тела | нет | да |
| `OPTIONS` | какие методы поддерживает ресурс (используется в CORS) | нет | да |
| `TRACE` | вернуть полученный запрос (диагностика) | нет | да |
| `CONNECT` | установить туннель (например, HTTPS через прокси) | нет | нет |

\* Идемпотентный: если повторить запрос несколько раз, результат будет тот же, что и после одного раза.

В Retrofit каждому методу соответствует аннотация: `@GET`, `@POST`, `@PUT`, `@PATCH`, `@DELETE`, `@HEAD`,
`@OPTIONS`, `@HTTP(method = "...")`. В работе используются два `GET`-запроса: список статей и одна статья.

**3. Назовите форматы данных для передачи по HTTP и способы их преобразования в Java-объекты.**

Формат указывается в заголовке `Content-Type` (что отправляем) и `Accept` (что хотим получить).

| Формат | `Content-Type` | Как превратить в Java-объекты |
|---|---|---|
| **JSON** (самый распространённый) | `application/json` | Gson, Moshi, Jackson, kotlinx.serialization, `org.json.JSONObject` вручную; в Retrofit — `GsonConverterFactory`, `MoshiConverterFactory`, `JacksonConverterFactory` |
| **XML** | `application/xml`, `text/xml` | `XmlPullParser`, SAX, DOM, Simple XML / JAXB; в Retrofit — `SimpleXmlConverterFactory`, `JaxbConverterFactory` |
| **Protocol Buffers** (двоичный) | `application/x-protobuf` | классы, сгенерированные `protoc`; `ProtoConverterFactory` |
| Форма | `application/x-www-form-urlencoded` | `@FormUrlEncoded` + `@Field` в Retrofit |
| Файлы, несколько частей | `multipart/form-data` | `@Multipart` + `@Part`, `MultipartBody`, `RequestBody` |
| Текст | `text/plain`, `text/html` | `ScalarsConverterFactory` → `String` |
| Двоичные данные (картинки, файлы) | `image/jpeg`, `application/octet-stream` | `ResponseBody.byteStream()`, `BitmapFactory`, Glide |

Преобразование Java-объекта в поток байтов называется **сериализацией**, обратное — **десериализацией**.
В работе Gson сопоставляет ключи JSON с полями класса. Если имена различаются, используется аннотация
`@SerializedName("image_url") private String imageUrl;`. Вложенные объекты и массивы (`"authors": [...]`)
превращаются в объекты и `List<Author>`.

**4. Что такое Request и Response?**

HTTP работает по схеме «запрос → ответ». Клиент отправляет **запрос (Request)**, сервер возвращает **ответ (Response)**.

**Request** состоит из:
- **стартовой строки**: метод, путь, версия протокола, например `GET /v4/articles/?limit=20 HTTP/1.1`;
- **заголовков**: `Host`, `Accept`, `Content-Type`, `Authorization`, `User-Agent` и т. д.;
- **тела (body)**, которое есть не у всех методов: данные для `POST`/`PUT`/`PATCH`.

**Response** состоит из:
- **строки статуса**: версия, **код** и текст, например `HTTP/1.1 200 OK`;
- **заголовков**: `Content-Type`, `Content-Length`, `Cache-Control`, `Set-Cookie` и т. д.;
- **тела**: сами данные (JSON, HTML, картинка).

Коды ответа: `1xx` — информационные, `2xx` — успех (`200 OK`, `201 Created`, `204 No Content`),
`3xx` — перенаправление (`301`, `304 Not Modified`), `4xx` — ошибка клиента (`400 Bad Request`,
`401 Unauthorized`, `403 Forbidden`, `404 Not Found`, `429 Too Many Requests`), `5xx` — ошибка сервера
(`500 Internal Server Error`, `503 Service Unavailable`).

В библиотеках это классы: в OkHttp — `okhttp3.Request` (создаётся через `Request.Builder().url(...).get().build()`)
и `okhttp3.Response` (`code()`, `headers()`, `body()`); в Retrofit — `retrofit2.Response<T>`:
`isSuccessful()` (код 200–299), `code()`, `body()` (уже готовый объект `T`), `errorBody()`.
В работе это видно в `ArticleRepository.RetrofitCallback.onResponse`: при `isSuccessful()` берём `body()`,
при `404` показываем «Статья не найдена», при других кодах — «Сервер вернул ошибку (код …)».

**5. Назовите особенности отправки запросов из главного потока Android-приложения.**

- **Главный поток (main / UI thread)** рисует интерфейс и обрабатывает нажатия. Каждый кадр должен успеть
  отрисоваться примерно за 16 мс.
- Сетевой запрос длится от сотен миллисекунд до десятков секунд. Если делать его в главном потоке,
  интерфейс **зависнет**. Если главный поток не отвечает около **5 секунд**, система показывает диалог
  **ANR** (*Application Not Responding*).
- Поэтому начиная с Android 3.0 (API 11) сетевой вызов в главном потоке сразу бросает
  **`NetworkOnMainThreadException`** (проверку делает `StrictMode`).
- Обратное правило: **менять View можно только из главного потока**. Из другого потока будет
  `CalledFromWrongThreadException`. Значит, результат запроса нужно вернуть в главный поток: `Handler`
  с `Looper.getMainLooper()`, `runOnUiThread()`, `View.post()`, `LiveData.postValue()`.
- Для любого запроса в манифесте нужно разрешение `android.permission.INTERNET`. Обычный `http://` без
  шифрования с Android 9 по умолчанию запрещён (cleartext traffic), нужен `https://`.
- Нужно обрабатывать ошибки сети (`UnknownHostException`, `SocketTimeoutException`), отменять ненужные
  запросы, а при повороте экрана не терять результат и не запускать запрос заново. Именно поэтому данные
  хранятся в **ViewModel**.

**В этой работе:** `call.enqueue(...)` выполняет запрос в фоновом потоке OkHttp, а Retrofit на Android сам
возвращает `onResponse`/`onFailure` в главный поток. Там ViewModel кладёт данные в LiveData через `setValue`.
В `onCleared()` незаконченный запрос отменяется (`call.cancel()`).

**6. Перечислите способы реализации асинхронности и многопоточности в Android.**

- **`Thread` / `Runnable`**: создать поток вручную. Это самый простой и самый неудобный способ.
- **`Handler` + `Looper` + `MessageQueue`**: отправить задачу в очередь нужного потока, например
  `new Handler(Looper.getMainLooper()).post(...)`. Сюда же относятся `HandlerThread`, `runOnUiThread()`, `View.post()`.
- **`ExecutorService` / пул потоков** (`Executors.newFixedThreadPool()`, `newSingleThreadExecutor()`),
  `Future`, `CompletableFuture` (с API 24).
- **`AsyncTask`**: устарел (deprecated с API 30), раньше использовался для «фон → результат в UI».
- **Колбэки библиотек**: `enqueue(Callback)` в OkHttp и Retrofit (используется в этой работе), Volley.
- **RxJava / RxAndroid**: реактивные потоки, `subscribeOn(Schedulers.io())`, `observeOn(AndroidSchedulers.mainThread())`.
- **Kotlin Coroutines**: `suspend`-функции, `launch`/`async`, `Dispatchers.IO`/`Main`, `withContext`;
  `viewModelScope`, `lifecycleScope`, `Flow`.
- **`LiveData`** с `postValue()`: передача результата из фонового потока подписчикам в главном потоке.
- **WorkManager**: отложенная и гарантированная фоновая работа, которая переживает перезапуск приложения.
- **Service / Foreground Service, JobScheduler**: долгие фоновые операции вне экрана.
- Устаревшие: `Loader` / `AsyncTaskLoader`, `IntentService`.

**7. Какие абстракции используются для создания и переключения потоков?**
*(в этой работе: Java + Retrofit/OkHttp + LiveData)*

| Абстракция | Где в работе | Что делает |
|---|---|---|
| `retrofit2.Call<T>` | `SpaceflightNewsApi.getArticles()`, `getArticle()` | Объект одного запроса. `execute()` выполняет его синхронно в текущем потоке (так делают тесты), `enqueue(Callback)` — асинхронно, `cancel()` отменяет |
| `retrofit2.Callback<T>` | `ArticleRepository.RetrofitCallback` | Колбэк результата: `onResponse()` (сервер ответил, даже с кодом 404/500) и `onFailure()` (нет сети, таймаут, ошибка разбора JSON) |
| `okhttp3.Dispatcher` + `ExecutorService` | внутри OkHttp | `enqueue()` отдаёт запрос в пул фоновых потоков OkHttp (до 64 запросов одновременно, до 5 на один хост) |
| Callback executor Retrofit (`Handler` + `Looper.getMainLooper()`) | внутри Retrofit | На Android Retrofit сам **переключает** результат из фонового потока в **главный**: вызывает `Callback` через `Handler` главного потока |
| `LiveData` / `MutableLiveData` | обе ViewModel | `setValue()` — из главного потока (в работе так и есть, потому что колбэк уже в главном потоке); `postValue()` — из любого потока, значение будет доставлено в главный. Подписчики (`observe`) всегда получают данные в главном потоке и только когда экран активен |
| Потоки Glide | `ArticleAdapter`, `ArticleDetailFragment` | Glide сам качает и декодирует картинку в своих фоновых потоках, а в `ImageView` ставит её в главном потоке |

Аналоги в других технологиях: в RxJava потоки переключают `Scheduler`
(`subscribeOn(Schedulers.io())` / `observeOn(AndroidSchedulers.mainThread())`), в корутинах Kotlin —
`CoroutineDispatcher` (`Dispatchers.IO`, `Dispatchers.Main`, `withContext(...)`) и `CoroutineScope`
(`viewModelScope`). Без библиотек это `Thread`, `ExecutorService` и `Handler`/`Looper`.
