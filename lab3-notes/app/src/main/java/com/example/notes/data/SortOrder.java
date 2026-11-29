package com.example.notes.data;

/**
 * Варианты сортировки списка. У каждого варианта есть готовый кусок SQL для ORDER BY.
 * COLLATE LOCALIZED — сравнение строк по правилам текущего языка (кириллица, регистр).
 */
public enum SortOrder {
    MANUAL("n.position ASC"),                                  // вручную (drag&drop)
    UPDATED_DESC("n.updated_at DESC"),                         // сначала недавно изменённые
    UPDATED_ASC("n.updated_at ASC"),                           // сначала давно изменённые
    CREATED_DESC("n.created_at DESC"),                         // сначала новые
    TITLE_ASC("n.title COLLATE LOCALIZED ASC, n.updated_at DESC"),  // по заголовку А→Я
    TITLE_DESC("n.title COLLATE LOCALIZED DESC, n.updated_at DESC"); // по заголовку Я→А

    private final String orderBy;

    SortOrder(String orderBy) {
        this.orderBy = orderBy;
    }

    public String getOrderBy() {
        return orderBy;
    }

    /** Безопасное чтение из настроек: неизвестное значение превращается в сортировку по умолчанию. */
    public static SortOrder fromName(String name) {
        if (name != null) {
            for (SortOrder order : values()) {
                if (order.name().equals(name)) {
                    return order;
                }
            }
        }
        return UPDATED_DESC;
    }
}
