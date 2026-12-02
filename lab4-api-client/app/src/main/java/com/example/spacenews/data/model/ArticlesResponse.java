package com.example.spacenews.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Ответ на запрос списка статей. Сервер отдаёт данные постранично:
 * {
 *   "count": 31000,                       — сколько статей всего
 *   "next": "https://...&offset=20",      — ссылка на следующую страницу (null, если это последняя)
 *   "previous": null,                     — ссылка на предыдущую страницу
 *   "results": [ {статья}, {статья}, ... ] — статьи текущей страницы
 * }
 */
public class ArticlesResponse {

    @SerializedName("count")
    private int count;

    @SerializedName("next")
    private String next;

    @SerializedName("previous")
    private String previous;

    @SerializedName("results")
    private List<Article> results;

    public int getCount() {
        return count;
    }

    public String getNext() {
        return next;
    }

    public String getPrevious() {
        return previous;
    }

    public List<Article> getResults() {
        return results != null ? results : new ArrayList<>();
    }

    /** Есть ли ещё страницы после этой. */
    public boolean hasMore() {
        return next != null;
    }
}
