package com.example.spacenews.data.api;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Создаёт и хранит единственный экземпляр Retrofit-клиента (паттерн Singleton).
 * Создавать OkHttpClient на каждый запрос нельзя: у него свой пул соединений и потоков.
 */
public final class ApiClient {

    public static final String BASE_URL = "https://api.spaceflightnewsapi.net/";

    private static SpaceflightNewsApi api;

    private ApiClient() {
    }

    public static synchronized SpaceflightNewsApi getApi() {
        if (api == null) {
            api = create(BASE_URL);
        }
        return api;
    }

    /** baseUrl вынесен в параметр, чтобы в тестах подставить адрес локального тестового сервера. */
    public static SpaceflightNewsApi create(String baseUrl) {
        // Перехватчик OkHttp: пишет в Logcat строку на каждый запрос и ответ (метод, URL, код, время)
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

        // OkHttp — HTTP-клиент: соединения, таймауты, перехватчики
        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build();

        // Retrofit — надстройка над OkHttp: превращает интерфейс SpaceflightNewsApi в HTTP-запросы,
        // а GsonConverterFactory превращает JSON-ответ в Java-объекты (Article, ArticlesResponse)
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        return retrofit.create(SpaceflightNewsApi.class);
    }
}
