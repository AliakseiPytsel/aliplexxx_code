# ЛР №3 — разбор кода приложения «Заметки»

## 1. Общая схема

```
MainActivity (одна Activity)
 └── контейнер R.id.container
       ├── NotesListFragment  — список (стартовый экран)
       ├── AddNoteFragment    — создание (кнопка «+»)
       └── EditNoteFragment   — редактирование и удаление (нажатие на заметку)

Фрагменты ──► DatabaseHelper (SQLiteOpenHelper) ──► файл notes.db
```

## 2. База данных — `DatabaseHelper.java`

Таблица `notes`:

| Колонка | Тип | Что хранит |
|---|---|---|
| `_id` | INTEGER PRIMARY KEY AUTOINCREMENT | номер заметки |
| `title` | TEXT NOT NULL | заголовок |
| `content` | TEXT | текст |
| `category` | TEXT | категория («Работа», «Учёба»…) |
| `date` | INTEGER | дата изменения в миллисекундах |
| `position` | INTEGER | порядок для ручной сортировки |

- `onCreate(db)` — вызывается один раз, когда базы ещё нет: `CREATE TABLE`.
- `onUpgrade(...)` — если увеличить `DB_VERSION`: таблица пересоздаётся.
- `getNotes(sort, grouped)` — `db.query(...)` с `ORDER BY`, затем цикл `while (cursor.moveToNext())`,
  каждая строка превращается в `Note` методом `readNote(cursor)`. В конце `cursor.close()`.
- `getNote(id)` — одна заметка: `query` с условием `_id = ?` и `cursor.moveToFirst()`.
- `addNote(note)` — `db.insert(...)`. Позиция = минимальная − 1, чтобы новая заметка была первой при
  ручной сортировке.
- `updateNote(note)` — `db.update(..., "_id = ?", ...)`, `deleteNote(id)` — `db.delete(...)`.
- `savePositions(list)` — после перетаскивания записывает каждой заметке её номер в списке; всё внутри
  **транзакции** (`beginTransaction` → `setTransactionSuccessful` → `endTransaction`).
- `toValues(note)` — `ContentValues`: пары «колонка → значение» для `insert` и `update`.
- Значения передаются через `?`, а не склейкой строк — так нет SQL-инъекций.

## 3. Single Activity и фрагменты

**MainActivity**: `setContentView`, при первом запуске (`savedInstanceState == null`) добавляет
`NotesListFragment`. При повороте экрана фрагмент восстанавливается сам, поэтому второй раз его не добавляем.

Переход на другой экран:

```java
getSupportFragmentManager().beginTransaction()
        .replace(R.id.container, fragment)  // заменить текущий экран
        .addToBackStack(null)               // «Назад» вернёт предыдущий
        .commit();
```

Возврат после сохранения/удаления: `getParentFragmentManager().popBackStack()`.

**Передача id в EditNoteFragment** — через аргументы (`Bundle`) в методе `newInstance(id)`. Через
конструктор нельзя: при пересоздании Android вызывает пустой конструктор, а аргументы сохраняет.

**Методы фрагмента**: `onCreateView` — «надуть» разметку (`inflater.inflate`), `onViewCreated` — найти View,
повесить обработчики, загрузить данные.

**AddNoteFragment** и **EditNoteFragment** используют одну разметку `fragment_note.xml`. В создании кнопка
«Удалить» скрыта. Заголовок обязателен: если пустой — `setError("Введите заголовок")`.
В редактировании поля заполняются из базы только при `savedInstanceState == null`, чтобы после поворота
экрана не стереть то, что пользователь уже ввёл. Удаление — через `AlertDialog` с подтверждением.

## 4. Список — `NotesAdapter.java` и `NotesListFragment.java`

- `recyclerView.setLayoutManager(new LinearLayoutManager(...))` — вертикальный список;
  `recyclerView.setAdapter(adapter)`.
- Адаптер:
  - `onCreateViewHolder` — создаёт карточку из `item_note.xml` через `LayoutInflater`;
  - `onBindViewHolder` — заполняет карточку: заголовок, дата, текст, категория; по нажатию вызывает
    `listener.onNoteClick(note)` → фрагмент открывает редактирование;
  - `getItemCount` — количество заметок;
  - `NoteViewHolder` хранит найденные `TextView`, чтобы не вызывать `findViewById` при каждой прокрутке.
- `setNotes(...)` → `notifyDataSetChanged()` — перерисовать список.

## 5. Дополнительные задания

**Сортировка.** `Spinner` с тремя вариантами. `getSort()` возвращает кусок SQL для `ORDER BY`:
`date DESC` (сначала новые), `title COLLATE LOCALIZED ASC` (по алфавиту с учётом русского языка),
`position ASC` (вручную).

**Поиск.** `EditText` + `TextWatcher`: после каждой буквы вызывается `loadNotes()`. Заметки берутся из
базы и фильтруются в Java: заголовок + текст переводятся в нижний регистр и проверяется `contains(запрос)`.
Так регистр не важен и для русских букв.

**Категории и группировка.** Категория выбирается в форме из `Spinner` (список в `strings.xml`) и хранится
в колонке `category`. При включённой галочке «Группировать» запрос сортирует сначала по категории
(`ORDER BY category, ...`), а адаптер показывает заголовок группы над первой заметкой каждой категории
(если категория отличается от предыдущей заметки).

**Drag&drop.** `ItemTouchHelper.SimpleCallback(UP | DOWN, 0)`:
- `isLongPressDragEnabled()` — тянуть можно только в режиме «Вручную», без группировки и поиска (иначе
  на экране не все заметки или порядок задан другим правилом);
- `onMove` — `adapter.moveNote(from, to)`: меняет заметки местами и вызывает `notifyItemMoved`;
- `clearView` (палец отпущен) — `db.savePositions(...)`: новый порядок сохраняется в базе.

## 6. Возможные вопросы на защите

- **Когда вызывается `onCreate` у SQLiteOpenHelper?** При первом `getReadableDatabase()`/
  `getWritableDatabase()`, если файла базы ещё нет.
- **Где лежит база?** `/data/data/com.example.notes/databases/notes.db`.
- **Зачем закрывать Cursor?** Он держит ресурсы (память); незакрытые курсоры — утечка.
- **`replace` и `add`?** `add` кладёт фрагмент поверх, `replace` убирает текущий и ставит новый.
- **Что делает `addToBackStack`?** Запоминает переход, чтобы «Назад» вернул предыдущий экран.
- **Почему RecyclerView быстрый?** Создаёт карточки только для видимой части экрана и переиспользует их
  при прокрутке (ViewHolder).
- **Зачем транзакция в `savePositions`?** Либо сохраняются все позиции, либо ни одной; и это быстрее.
