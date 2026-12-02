package com.example.spacenews.data.api;

import com.example.spacenews.data.model.Article;
import com.example.spacenews.data.model.ArticlesResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Описание API для Retrofit. Мы пишем только интерфейс, а реализацию Retrofit создаёт сам
 * (метод retrofit.create(SpaceflightNewsApi.class) в ApiClient).
 *
 * Документация API: https://api.spaceflightnewsapi.net/v4/docs/
 */
public interface SpaceflightNewsApi {

    /**
     * Список статей, новые сверху.
     * GET https://api.spaceflightnewsapi.net/v4/articles/?limit=20&offset=0&search=mars
     *
     * @param limit  сколько статей вернуть (размер страницы)
     * @param offset сколько статей пропустить от начала (для подгрузки следующих страниц)
     * @param search строка поиска по заголовку и тексту; если передать null, параметр не добавится в URL
     */
    @GET("v4/articles/")
    Call<ArticlesResponse> getArticles(@Query("limit") int limit,
                                       @Query("offset") int offset,
                                       @Query("search") String search);

    /**
     * Одна статья по id.
     * GET https://api.spaceflightnewsapi.net/v4/articles/12345/
     */
    @GET("v4/articles/{id}/")
    Call<Article> getArticle(@Path("id") int id);
}
