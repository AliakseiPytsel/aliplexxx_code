package com.example.spacenews.data.repository;

import com.example.spacenews.data.api.ApiClient;
import com.example.spacenews.data.api.SpaceflightNewsApi;
import com.example.spacenews.data.model.Article;
import com.example.spacenews.data.model.ArticlesResponse;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Репозиторий — единая точка доступа к данным для ViewModel.
 * ViewModel не знает, откуда берутся данные (сеть, база, кэш): она просто вызывает методы репозитория.
 */
public class ArticleRepository {

    /** Сколько статей загружать за один запрос. */
    public static final int PAGE_SIZE = 20;

    /** Результат асинхронной загрузки: вызывается либо onSuccess, либо onError. */
    public interface ResultCallback<T> {
        void onSuccess(T data);

        void onError(String message);
    }

    private static ArticleRepository instance;

    private final SpaceflightNewsApi api;

    public ArticleRepository(SpaceflightNewsApi api) {
        this.api = api;
    }

    public static synchronized ArticleRepository getInstance() {
        if (instance == null) {
            instance = new ArticleRepository(ApiClient.getApi());
        }
        return instance;
    }

    /**
     * Загружает страницу статей. enqueue() выполняет запрос в фоновом потоке OkHttp,
     * а на Android Retrofit возвращает результат в главный поток, поэтому в callback можно трогать UI и LiveData.
     *
     * @return Call — чтобы ViewModel могла отменить запрос (call.cancel()), если он больше не нужен
     */
    public Call<ArticlesResponse> loadArticles(int offset, String search,
                                               ResultCallback<ArticlesResponse> callback) {
        Call<ArticlesResponse> call = api.getArticles(PAGE_SIZE, offset, search);
        call.enqueue(new RetrofitCallback<>(callback));
        return call;
    }

    /** Загружает одну статью по id. */
    public Call<Article> loadArticle(int id, ResultCallback<Article> callback) {
        Call<Article> call = api.getArticle(id);
        call.enqueue(new RetrofitCallback<>(callback));
        return call;
    }

    /** Переводит ответ Retrofit (Response / Throwable) в простой результат: данные или текст ошибки. */
    private static class RetrofitCallback<T> implements Callback<T> {

        private final ResultCallback<T> callback;

        RetrofitCallback(ResultCallback<T> callback) {
            this.callback = callback;
        }

        @Override
        public void onResponse(Call<T> call, Response<T> response) {
            T body = response.body();
            if (response.isSuccessful() && body != null) {
                callback.onSuccess(body);
            } else if (response.code() == 404) {
                callback.onError("Статья не найдена (код 404)");
            } else {
                callback.onError("Сервер вернул ошибку (код " + response.code() + ")");
            }
        }

        @Override
        public void onFailure(Call<T> call, Throwable t) {
            if (call.isCanceled()) {
                return; // запрос отменили сами — показывать ошибку не нужно
            }
            callback.onError(describeError(t));
        }
    }

    /** Понятное пользователю сообщение для исключения, с которым упал запрос. */
    static String describeError(Throwable t) {
        if (t instanceof UnknownHostException) {
            return "Нет подключения к интернету";
        }
        if (t instanceof SocketTimeoutException) {
            return "Сервер долго не отвечает, попробуйте ещё раз";
        }
        if (t instanceof IOException) {
            return "Ошибка сети: " + t.getMessage();
        }
        // Например, JsonSyntaxException: пришёл JSON не того формата
        return "Не удалось разобрать ответ сервера";
    }
}
