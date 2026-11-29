# ЛР №3 — ответы на контрольные вопросы

## 1. Опишите класс Cursor

`android.database.Cursor` — интерфейс для доступа к **результату SQL-запроса** (выборке). Его возвращают
`SQLiteDatabase.query()` и `SQLiteDatabase.rawQuery()`. Курсор похож на указатель на одну строку таблицы
результата: в каждый момент он стоит на одной строке, и из неё можно читать значения колонок.

Основные методы:

| Группа | Методы | Назначение |
|---|---|---|
| Перемещение | `moveToFirst()`, `moveToNext()`, `moveToPrevious()`, `moveToLast()`, `moveToPosition(int)` | перейти к строке; возвращают `false`, если такой строки нет |
| Положение | `getCount()`, `getPosition()`, `isFirst()`, `isLast()`, `isAfterLast()` | сколько строк, на какой строке курсор |
| Колонки | `getColumnIndex(name)`, `getColumnIndexOrThrow(name)`, `getColumnName(i)`, `getColumnCount()` | номер колонки по имени и наоборот |
| Чтение значений | `getString(i)`, `getInt(i)`, `getLong(i)`, `getDouble(i)`, `getBlob(i)`, `isNull(i)`, `getType(i)` | значение колонки `i` в текущей строке |
| Ресурсы | `close()`, `isClosed()` | курсор держит ресурсы (окно данных в памяти), его **обязательно закрывают** |

Изначально курсор стоит **перед первой строкой** (позиция −1), поэтому типичный цикл чтения:

```java
try (Cursor cursor = db.rawQuery("SELECT ... FROM notes", null)) {   // закроется сам
    while (cursor.moveToNext()) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow("_id"));
        String title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
    }
}
```

В проекте так читаются заметки в `NotesRepository.getNotes()` и `readNote(Cursor)`; `isNull()` нужен для
колонки `category_id`, которая может быть `NULL` («Без категории»).

## 2. Опишите класс SQLiteOpenHelper

`android.database.sqlite.SQLiteOpenHelper` — абстрактный вспомогательный класс, который **создаёт базу данных
и управляет её версиями**. Разработчик наследуется от него и переопределяет методы:

- **конструктор** `super(context, "notes.db", null, VERSION)` — имя файла базы и номер версии схемы;
- **`onCreate(SQLiteDatabase db)`** — вызывается один раз, когда файла базы ещё нет: здесь выполняют
  `CREATE TABLE` и при необходимости заполняют начальные данные;
- **`onUpgrade(db, oldVersion, newVersion)`** — вызывается, если номер версии в коде больше, чем у
  существующей базы: здесь меняют схему (`ALTER TABLE` или пересоздание таблиц);
- `onDowngrade(...)` — при уменьшении версии (по умолчанию бросает исключение);
- `onConfigure(db)` — перед `onCreate/onUpgrade` при каждом открытии; например, включение внешних ключей
  `db.setForeignKeyConstraintsEnabled(true)`;
- `onOpen(db)` — после каждого открытия.

Получение базы: **`getWritableDatabase()`** (чтение и запись) и **`getReadableDatabase()`** (чтение).
База открывается лениво — при первом вызове одного из этих методов, — и именно тогда при необходимости
вызывается `onCreate` или `onUpgrade`. `close()` закрывает соединение.

В проекте это `DatabaseHelper`: две таблицы (`categories`, `notes`), внешний ключ
`notes.category_id → categories._id ON DELETE SET NULL`, стартовые категории в `onCreate`.
Помощник сделан одиночкой (Singleton) с `ApplicationContext`, чтобы все экраны использовали одно соединение.

## 3. Какой View используется для отображения списка?

Для списков используется **`RecyclerView`** (`androidx.recyclerview.widget.RecyclerView`) — современный
и рекомендуемый вариант. Устаревшие варианты: `ListView` (вертикальный список) и `GridView` (сетка).
В Jetpack Compose — `LazyColumn`/`LazyRow`, но лабораторная использует классические View.

В приложении список заметок — `RecyclerView` в `fragment_notes_list.xml`.

## 4. Основные классы, используемые при реализации RecyclerView

| Класс | Роль |
|---|---|
| `RecyclerView` | сам контейнер-список; переиспользует View элементов при прокрутке |
| `RecyclerView.Adapter<VH>` | связывает данные с View: создаёт ViewHolder'ы и заполняет их данными |
| `RecyclerView.ViewHolder` | хранит View одного элемента и ссылки на его дочерние View |
| `RecyclerView.LayoutManager` | расставляет элементы: `LinearLayoutManager` (список), `GridLayoutManager` (сетка), `StaggeredGridLayoutManager` (сетка разной высоты) |
| `RecyclerView.ItemDecoration` | отступы и разделители между элементами |
| `RecyclerView.ItemAnimator` | анимации добавления/удаления/перемещения (`DefaultItemAnimator` по умолчанию) |
| `DiffUtil` / `ListAdapter` | вычисляют разницу между старым и новым списком и вызывают точечные `notifyItem…` |
| `ItemTouchHelper` | жесты: перетаскивание (drag&drop) и смахивание (swipe) |

В проекте: `RecyclerView` + `LinearLayoutManager` + `NotesAdapter` (два типа ViewHolder: заголовок группы
и заметка) + `DiffUtil` + `ItemTouchHelper`.

## 5. Основные методы класса RecyclerView.Adapter

Обязательные (абстрактные):

- **`onCreateViewHolder(ViewGroup parent, int viewType)`** — создать новый ViewHolder: «надуть» XML-разметку
  элемента через `LayoutInflater` и обернуть в ViewHolder. Вызывается только тогда, когда нечего
  переиспользовать (несколько раз на экран).
- **`onBindViewHolder(VH holder, int position)`** — заполнить ViewHolder данными элемента `position`.
  Вызывается часто, при каждом показе элемента.
- **`getItemCount()`** — сколько всего элементов.

Часто используемые:

- `getItemViewType(int position)` — тип элемента, если в списке разные макеты (у нас заголовок/заметка);
- `getItemId(int)` + `setHasStableIds(true)` — стабильные id элементов;
- методы уведомления об изменениях: `notifyDataSetChanged()`, `notifyItemInserted(pos)`,
  `notifyItemRemoved(pos)`, `notifyItemChanged(pos)`, `notifyItemMoved(from, to)`,
  `notifyItemRangeInserted/Removed/Changed(...)`. Точечные методы дают анимации и работают быстрее,
  чем `notifyDataSetChanged()`;
- `onViewRecycled(VH)`, `onAttachedToRecyclerView(...)` — жизненный цикл элементов.

## 6. Для чего используется класс RecyclerView.ViewHolder

`ViewHolder` — объект-«держатель» View одного элемента списка. Он:

1. **хранит ссылки на дочерние View** (`TextView` заголовка, даты и т. д.), найденные один раз в
   конструкторе через `findViewById`. Без него `findViewById` вызывался бы при каждой прокрутке, а это
   медленно;
2. **является единицей переиспользования**: когда элемент уходит за край экрана, его ViewHolder попадает
   в пул (`RecycledViewPool`) и затем заполняется данными другого элемента в `onBindViewHolder`;
3. знает свою позицию: `getBindingAdapterPosition()` / `getAbsoluteAdapterPosition()`, тип
   `getItemViewType()` и корневой View `itemView`.

В проекте `NoteViewHolder` хранит заголовок, дату, текст, метку категории и «ручку» перетаскивания, а также
вешает обработчик нажатия (открыть заметку) и касания ручки (начать drag&drop).

## 7. Для чего используется LayoutInflater?

`LayoutInflater` **превращает XML-файл разметки в объекты View** («надувает» разметку): читает XML и
создаёт соответствующие `TextView`, `LinearLayout` и т. д. со всеми атрибутами.

```java
View view = LayoutInflater.from(parent.getContext())
        .inflate(R.layout.item_note, parent, false);
```

Параметры `inflate(resource, root, attachToRoot)`: `root` нужен, чтобы правильно применить `layout_*`
атрибуты корня; `attachToRoot = false` — не добавлять View в родителя сразу (в RecyclerView элементы
добавляет сам список, во фрагменте — FragmentManager).

Где используется: `Activity.setContentView()` (внутри), `Fragment.onCreateView()`,
`Adapter.onCreateViewHolder()`, создание View для диалогов и динамических элементов (у нас — чипы
категорий из `chip_filter.xml`).

## 8. Сущности, с которыми взаимодействует Room DB (Entity, DAO, Database)

**Room** — библиотека Jetpack, слой над SQLite: SQL пишется в аннотациях, а код работы с `Cursor` и
`ContentValues` Room генерирует сам и проверяет запросы **при компиляции**.

- **Entity** — класс-таблица. Каждый объект — строка, каждое поле — колонка.
  ```java
  @Entity(tableName = "notes")
  public class NoteEntity {
      @PrimaryKey(autoGenerate = true) public long id;
      @ColumnInfo(name = "title") @NonNull public String title;
      public String content;
  }
  ```
  Аннотации: `@Entity`, `@PrimaryKey`, `@ColumnInfo`, `@Ignore`, `@ForeignKey`, `@Index`, `@Embedded`.
- **DAO (Data Access Object)** — интерфейс с методами доступа к данным:
  ```java
  @Dao
  public interface NoteDao {
      @Query("SELECT * FROM notes ORDER BY title") List<NoteEntity> getAll();
      @Insert long insert(NoteEntity note);
      @Update void update(NoteEntity note);
      @Delete void delete(NoteEntity note);
  }
  ```
  Может возвращать `LiveData`/`Flow`, тогда список обновляется сам при изменении таблицы.
- **Database** — абстрактный класс-наследник `RoomDatabase`, точка входа: перечисляет Entity, номер версии
  и выдаёт DAO.
  ```java
  @Database(entities = {NoteEntity.class}, version = 1)
  public abstract class AppDatabase extends RoomDatabase {
      public abstract NoteDao noteDao();
  }
  AppDatabase db = Room.databaseBuilder(context, AppDatabase.class, "notes.db").build();
  ```
  Миграции между версиями описываются объектами `Migration`. По умолчанию Room запрещает запросы в главном
  потоке.

Соответствие с нашим проектом: `Note` ≈ Entity, `NotesRepository` ≈ DAO, `DatabaseHelper` ≈ Database.

## 9. В чём разница между ListView и RecyclerView?

| | ListView | RecyclerView |
|---|---|---|
| Переиспользование View | необязательно (`convertView` в `getView`), паттерн ViewHolder — по желанию | **обязательно**: ViewHolder встроен в API |
| Расположение элементов | только вертикальный список | любое через `LayoutManager`: список, горизонтальный список, сетка, «плитка» |
| Анимации | нет встроенных | `ItemAnimator`, анимации добавления/удаления/перемещения |
| Обновление данных | только `notifyDataSetChanged()` (всё целиком) | точечные `notifyItemInserted/Removed/Moved/Changed`, `DiffUtil` |
| Разделители | `divider` в XML | `ItemDecoration` (любые отступы и рисование) |
| Жесты | нет | `ItemTouchHelper`: drag&drop и swipe |
| Нажатия | готовый `setOnItemClickListener` | обработчики вешаются в ViewHolder |
| Заголовки/подвалы | `addHeaderView/addFooterView` | через разные `viewType` или `ConcatAdapter` |
| Где находится | в Android SDK | в библиотеке AndroidX (обновляется отдельно) |

Итог: `RecyclerView` гибче и быстрее на больших списках, поэтому `ListView` сейчас считается устаревшим.
В лабораторной drag&drop, смахивание для удаления, анимации и группировка по категориям сделаны средствами
именно RecyclerView.
