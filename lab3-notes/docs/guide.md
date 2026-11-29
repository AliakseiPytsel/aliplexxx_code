# ЛР №3 — подробный разбор приложения «Заметки»

## 1. Коротко: как устроено приложение

```
MainActivity (единственная Activity)
 ├── MaterialToolbar — панель инструментов (заголовок, кнопки меню, стрелка «Назад»)
 └── FragmentContainerView — сюда подставляется текущий экран
       ├── NotesListFragment  — список заметок         (стартовый экран)
       ├── CreateNoteFragment — новая заметка           (кнопка «+»)
       └── EditNoteFragment   — редактирование/удаление (нажатие на заметку)

Фрагменты ──► NotesRepository (все SQL-запросы) ──► DatabaseHelper (SQLiteOpenHelper) ──► notes.db
```

Фрагменты не пишут SQL: они вызывают методы `NotesRepository` (`getNotes`, `insertNote`, `updateNote`,
`deleteNote` …). Репозиторий получает базу у `DatabaseHelper`, выполняет запросы и превращает строки
`Cursor` в объекты `Note`. Так интерфейс и хранение данных разделены.

## 2. Single Activity и фрагменты

**Fragment** — часть интерфейса со своей разметкой и жизненным циклом, которая живёт внутри Activity.
Подход Single Activity: одна Activity, а экраны — это фрагменты, которые меняются в контейнере.

### MainActivity

- `onCreate`: `setContentView(R.layout.activity_main)`, `setSupportActionBar(toolbar)`.
- Стартовый фрагмент добавляется **только если `savedInstanceState == null`**. При повороте экрана Activity
  пересоздаётся, а `FragmentManager` сам восстанавливает фрагменты и стек «Назад»; если добавить список
  ещё раз, получится два списка друг на друге.
- `openCreateNote()` / `openEditNote(id)` выполняют транзакцию:
  ```java
  getSupportFragmentManager().beginTransaction()
          .setReorderingAllowed(true)
          .setCustomAnimations(enter, exit, popEnter, popExit)
          .replace(R.id.fragment_container, fragment)   // заменить текущий экран
          .addToBackStack(null)                         // «Назад» вернёт список
          .commit();
  ```
- Стрелка «Назад» на панели видна, когда в стеке есть записи (`getBackStackEntryCount() > 0`), за этим
  следит `addOnBackStackChangedListener`. Нажатие на стрелку (`onSupportNavigateUp`) передаётся в
  `OnBackPressedDispatcher`, то есть работает как системная кнопка «Назад».
- `EdgeToEdge.enable(this)` + обработчик `WindowInsets`: панель получает отступ под строку состояния,
  контейнер — под навигационную панель и клавиатуру.

### Передача id заметки во фрагмент

```java
public static EditNoteFragment newInstance(long noteId) {
    Bundle args = new Bundle();
    args.putLong(ARG_NOTE_ID, noteId);
    EditNoteFragment fragment = new EditNoteFragment();
    fragment.setArguments(args);
    return fragment;
}
```

Почему не через конструктор: система при пересоздании (поворот экрана, нехватка памяти) создаёт фрагмент
**пустым конструктором**, а аргументы (`Bundle`) сохраняет и возвращает. Параметры конструктора потерялись бы.

### Жизненный цикл фрагмента (что где делается)

| Метод | Что делаем |
|---|---|
| `onCreate` | данные, не связанные с View: репозиторий, настройки, восстановление `query`/фильтра из `savedInstanceState` |
| `onCreateView` | `inflater.inflate(R.layout.…, container, false)` — создаём разметку |
| `onViewCreated` | `findViewById`, адаптер, слушатели, меню (`MenuProvider`), загрузка данных |
| `onSaveInstanceState` | сохраняем строку поиска и выбранный фильтр |
| `onDestroyView` | обнуляем ссылки на View: фрагмент в стеке «Назад» живёт, а его View уничтожено |

Когда открывается редактирование, у списка уничтожается только View (`onDestroyView`), сам объект
фрагмента остаётся в стеке. При возврате снова вызываются `onCreateView` → `onViewCreated` → `refresh()`,
поэтому список всегда показывает свежие данные из базы.

### Меню и кнопка «Назад» во фрагментах

- `requireActivity().addMenuProvider(provider, getViewLifecycleOwner(), Lifecycle.State.RESUMED)` —
  фрагмент добавляет свои пункты на панель Activity. Привязка к `getViewLifecycleOwner()` означает, что пункты
  исчезнут сами, когда View фрагмента уйдёт с экрана.
- В форме `OnBackPressedCallback` перехватывает «Назад»: если поля изменены — диалог «Сохранить изменения?»
  (Сохранить / Не сохранять / Отмена), иначе просто `popBackStack()`.

### Почему три фрагмента, а форма одна

Создание и редактирование выглядят одинаково (заголовок, категория, текст), поэтому общий код вынесен в
абстрактный `NoteFormFragment`, а `CreateNoteFragment` и `EditNoteFragment` переопределяют только отличия:
заголовок экрана, заполнение формы, что делать при сохранении (`insertNote` или `updateNote`), есть ли
кнопка «Удалить». Это шаблонный метод (Template Method) — ООП-наследование без дублирования.

## 3. База данных SQLite

### Схема

**categories**

| Колонка | Тип | Описание |
|---|---|---|
| `_id` | INTEGER PRIMARY KEY AUTOINCREMENT | id |
| `name` | TEXT NOT NULL UNIQUE COLLATE NOCASE | название (без повторов) |
| `color` | INTEGER NOT NULL | цвет метки (ARGB) |

**notes**

| Колонка | Тип | Описание |
|---|---|---|
| `_id` | INTEGER PRIMARY KEY AUTOINCREMENT | id |
| `title` | TEXT NOT NULL | заголовок |
| `content` | TEXT NOT NULL DEFAULT '' | текст |
| `category_id` | INTEGER REFERENCES categories(_id) ON DELETE SET NULL | категория или NULL |
| `created_at`, `updated_at` | INTEGER NOT NULL | время в миллисекундах (`System.currentTimeMillis()`) |
| `position` | INTEGER NOT NULL | порядок при ручной сортировке |
| `search_text` | TEXT NOT NULL | заголовок + текст в нижнем регистре — для поиска |

Связь «одна категория — много заметок» (один-ко-многим) через внешний ключ. `ON DELETE SET NULL`: при
удалении категории заметки не удаляются, а остаются без категории. Внешние ключи в SQLite по умолчанию
выключены, поэтому в `onConfigure` вызывается `db.setForeignKeyConstraintsEnabled(true)`.

### DatabaseHelper (SQLiteOpenHelper)

- `onCreate` — `CREATE TABLE` для двух таблиц + три стартовые категории (Работа, Учёба, Личное) из
  `strings.xml`.
- `onUpgrade` — при увеличении `DATABASE_VERSION` таблицы пересоздаются.
- `getInstance(context)` — Singleton с `context.getApplicationContext()`: одно соединение на всё приложение,
  и Activity не «утекает» из памяти.

### NotesRepository: операции

| Операция | Как сделано |
|---|---|
| Список | `rawQuery(SELECT … LEFT JOIN categories … WHERE … ORDER BY …, args)` → цикл `while (cursor.moveToNext())` |
| Одна заметка | тот же SELECT с `WHERE n._id = ?`, `cursor.moveToFirst()` |
| Добавление | `db.insert("notes", null, contentValues)` — возвращает id новой строки |
| Изменение | `db.update("notes", values, "_id = ?", new String[]{id})` |
| Удаление | `db.delete("notes", "_id = ?", …)`, «удалить все» — `db.delete("notes", "1", null)` |
| Возврат после «Отменить» | `insert` с прежним `_id`, датами и позицией |
| Порядок после drag&drop | несколько `update` в одной **транзакции** |
| Категории | `getCategories()` с `COUNT(n._id)` и `GROUP BY`, `findOrCreateCategory(name)`, `deleteCategory(id)` |

Важные приёмы:

- **`ContentValues`** — набор пар «колонка → значение» для `insert`/`update`.
- **Параметры `?`** вместо склейки строк: значение передаётся отдельно (`selectionArgs`), поэтому кавычки в
  тексте заметки ничего не ломают и SQL-инъекция невозможна.
- **`try (Cursor cursor = …)`** — курсор закрывается автоматически.
- **`LEFT JOIN`** — заметки без категории тоже попадают в выборку (с `INNER JOIN` они бы пропали).
- **Транзакция** `beginTransaction()` → `setTransactionSuccessful()` → `endTransaction()` в `finally`:
  либо применяются все изменения, либо ни одного; к тому же пакет `update` в транзакции работает быстрее.
- Запросы выполняются в главном потоке: данных мало, код проще. В реальном приложении их выносят в фоновый
  поток (`ExecutorService`) или используют Room с `LiveData`.

## 4. Список на RecyclerView

- `recyclerView.setLayoutManager(new LinearLayoutManager(context))` — вертикальный список.
- `NotesAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>`:
  - `getItemViewType` — `TYPE_HEADER` (заголовок категории при группировке) или `TYPE_NOTE`;
  - `onCreateViewHolder` — `LayoutInflater.inflate(R.layout.item_header / item_note)` и соответствующий ViewHolder;
  - `onBindViewHolder` — заполнение: заголовок, дата `dd MMM yyyy HH:mm:ss`, первые 3 строки текста, цветная
    метка категории, «ручка» перетаскивания (видна только при ручной сортировке);
  - `getItemCount` — размер списка.
- `NoteViewHolder` находит View один раз и вешает обработчики: нажатие → `listener.onNoteClick(note)` →
  фрагмент вызывает `MainActivity.openEditNote(id)`. Адаптер ничего не знает о навигации — общается с
  фрагментом через интерфейс `NotesAdapter.Listener`.
- `submitList(newItems)` использует **DiffUtil**: сравнивает старый и новый списки по ключу (`note:5`,
  `header:2`) и содержимому, затем вызывает точечные `notifyItemInserted/Removed/Moved/Changed`. Поэтому
  поиск, удаление и сортировка анимируются.
- Пустой список → вместо него текст «Заметок пока нет» или «Ничего не найдено».

## 5. Дополнительные задачи (7–10 баллов)

### Сортировка

Enum `SortOrder` хранит готовый кусок SQL для `ORDER BY`:

| Пункт меню | ORDER BY |
|---|---|
| Сначала недавно изменённые (по умолчанию) | `updated_at DESC` |
| Сначала давно изменённые | `updated_at ASC` |
| Сначала новые | `created_at DESC` |
| По заголовку А → Я / Я → А | `title COLLATE LOCALIZED ASC/DESC` |
| Вручную | `position ASC` |

`COLLATE LOCALIZED` — сравнение строк по правилам языка устройства (Android регистрирует эту collation в
SQLite), поэтому кириллица сортируется правильно. Выбор сохраняется в `SharedPreferences`.

### Поиск

Поле над списком; `TextWatcher.afterTextChanged` → `loadNotes()` после каждого символа. Запрос:
`WHERE search_text LIKE ? ESCAPE '\'` с параметром `%строка%`.

Почему отдельная колонка `search_text`: в SQLite `LIKE` (без учёта регистра) и `lower()` работают с регистром только у
латинских букв. «Привет» и «привет» для них разные строки. Поэтому при сохранении заметки в `search_text`
пишется `(title + "\n" + content).toLowerCase()`, а строка поиска тоже переводится в нижний регистр.
Символы `%` и `_` в запросе экранируются, чтобы искались буквально (`NoteUtils.buildLikePattern`).

### Категории и группировка

- В форме поле «Категория» — выпадающий список (`MaterialAutoCompleteTextView`) с существующими
  категориями; можно вписать новую — `findOrCreateCategory` создаст её с цветом из палитры. Пустое поле —
  «Без категории».
- Чипы над списком: «Все», каждая категория, «Без категории» — фильтр `WHERE category_id = ?` /
  `IS NULL`.
- ⋮ → «Группировать по категориям»: `ListItemsBuilder` раскладывает заметки по категориям, сортирует группы
  по алфавиту (`Collator`), «Без категории» ставит в конец и перед каждой группой добавляет заголовок с
  количеством. Внутри группы сохраняется выбранная сортировка.
- ⋮ → «Категории…»: список категорий с числом заметок; нажатие — удалить, кнопка — добавить.

### Drag&drop

`ItemTouchHelper` с собственным `Callback`:

- `getMovementFlags` — заголовки нельзя ни двигать, ни смахивать; перетаскивание (вверх/вниз) разрешено
  только в режиме «Вручную», смахивание (влево/вправо) — всегда;
- `isLongPressDragEnabled` — перетаскивание долгим нажатием; кроме того, касание «ручки» ≡ сразу вызывает
  `itemTouchHelper.startDrag(holder)`;
- `canDropOver` — нельзя бросить на заголовок и, при группировке, в другую категорию;
- `onMove` → `adapter.moveItem(from, to)` (меняет элементы местами и вызывает `notifyItemMoved`);
- `clearView` (палец отпущен) → `saveOrder()`: новый порядок сохраняется в колонку `position`.

Как пересчитываются позиции (`NoteUtils.reassignPositions`): берутся позиции заметок, видимых на экране,
сортируются по возрастанию и раздаются заново в новом порядке. Если на экране только часть заметок
(поиск или фильтр), скрытые заметки не сдвигаются. Сохраняются только изменившиеся строки, одной транзакцией.
Новая заметка получает `MIN(position) − 1`, то есть встаёт первой.

### Удаление

1. Корзина на экране редактирования → подтверждение → `deleteNote(id)` → возврат к списку.
2. Смахивание карточки (`onSwiped`) → заметка удаляется сразу, `Snackbar` «Заметка удалена» с кнопкой
   **«Отменить»** → `restoreNote(note)` вставляет её обратно с тем же id и позицией.
3. Корзина на экране списка → «Удалить все заметки?» → `deleteAllNotes()`.

## 6. Поворот экрана

- Фрагменты и стек «Назад» восстанавливает `FragmentManager`.
- Текст в полях ввода (у них есть `android:id`) Android сохраняет сам. Поэтому `EditNoteFragment` заполняет
  форму из базы **только если `savedInstanceState == null`**, иначе он затёр бы правки пользователя.
- Строка поиска и выбранная категория сохраняются в `onSaveInstanceState` списка, сортировка и группировка —
  в `SharedPreferences`.

## 7. Тесты

`app/src/test/…` — JUnit-тесты логики без Android:

- `ListItemsBuilderTest` — группировка: порядок групп по алфавиту, «Без категории» в конце, количество в
  заголовке;
- `NoteUtilsTest` — поиск без учёта регистра для кириллицы, экранирование `%`/`_`, пересчёт позиций после
  перетаскивания, разбор сохранённой сортировки.

## 8. Вопросы, которые могут задать на защите

**Где создаётся база и когда вызывается `onCreate` у SQLiteOpenHelper?** При первом вызове
`getReadableDatabase()`/`getWritableDatabase()`, если файла `notes.db` ещё нет. Файл лежит в
`/data/data/com.example.notes/databases/`.

**Что будет, если добавить колонку?** Увеличить `DATABASE_VERSION` — вызовется `onUpgrade`. У нас там
пересоздание таблиц; в реальном приложении — `ALTER TABLE notes ADD COLUMN …`, чтобы не потерять данные.

**Зачем `_id`?** Первичный ключ, уникально определяет строку; по нему ищем, изменяем и удаляем заметку.
Имя `_id` — соглашение Android (его ожидают `CursorAdapter` и др.).

**Чем `rawQuery` отличается от `query`?** `rawQuery` принимает готовый SQL, `query` собирает его из
параметров (таблица, колонки, условие, сортировка). Для JOIN удобнее `rawQuery`.

**Почему фрагмент, а не отдельные Activity?** Одна Activity проще: общая панель, анимации переходов, общий
стек «Назад», фрагменты можно переиспользовать (например, показать список и форму рядом на планшете).

**Чем `add` отличается от `replace`?** `add` кладёт фрагмент поверх существующих, `replace` удаляет текущий
фрагмент контейнера и ставит новый.

**Что делает `addToBackStack`?** Запоминает транзакцию; кнопка «Назад» откатывает её
(`popBackStack()`), возвращая предыдущий фрагмент.

**Зачем `getViewLifecycleOwner()`?** У фрагмента два жизненных цикла: самого фрагмента и его View. Меню и
обработчик «Назад» привязаны к View, чтобы не остаться активными, когда экран ушёл в стек.

**Как работает переиспользование в RecyclerView?** Создаётся столько ViewHolder'ов, сколько помещается на
экран, плюс немного запаса. Уехавший за край ViewHolder попадает в пул и заполняется данными нового элемента
в `onBindViewHolder`; `onCreateViewHolder` больше не вызывается.

**Почему `notifyDataSetChanged` хуже DiffUtil?** Перерисовывает весь список без анимаций; DiffUtil находит
минимальные изменения и вызывает точечные уведомления.

**Как защищены данные от SQL-инъекций?** Все значения передаются через `?` и массив аргументов, а не
склейкой строк.

**Где хранятся настройки сортировки?** В `SharedPreferences` (`notes_prefs`): пары «ключ — значение» в
XML-файле, для небольших настроек. Заметки — в SQLite, потому что это структурированные данные с запросами.
