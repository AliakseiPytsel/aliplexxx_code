package com.example.spacenews;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.spacenews.data.api.ApiClient;
import com.example.spacenews.data.api.SpaceflightNewsApi;
import com.example.spacenews.data.model.Article;
import com.example.spacenews.data.model.ArticlesResponse;
import com.example.spacenews.data.repository.ArticleRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import retrofit2.Response;

/**
 * Проверка сетевого слоя без интернета: MockWebServer — локальный HTTP-сервер,
 * который отдаёт заранее заданный JSON. Так проверяем URL запросов и разбор ответа в Java-объекты.
 */
public class SpaceflightNewsApiTest {

    private static final String ARTICLE_JSON = "{"
            + "\"id\": 28451,"
            + "\"title\": \"Starship completes orbital refueling test\","
            + "\"authors\": [{\"name\": \"Jeff Foust\", \"socials\": null}, {\"name\": \"Anna Smith\"}],"
            + "\"url\": \"https://spacenews.com/starship-refueling/\","
            + "\"image_url\": \"https://spacenews.com/wp-content/uploads/starship.jpg\","
            + "\"news_site\": \"SpaceNews\","
            + "\"summary\": \"SpaceX transferred propellant between two Starships in orbit.\","
            + "\"published_at\": \"2026-11-30T18:05:00Z\","
            + "\"updated_at\": \"2026-11-30T18:20:11.512000Z\","
            + "\"featured\": true,"
            + "\"launches\": [],"
            + "\"events\": []"
            + "}";

    private static final String LIST_JSON = "{"
            + "\"count\": 31250,"
            + "\"next\": \"https://api.spaceflightnewsapi.net/v4/articles/?limit=20&offset=20\","
            + "\"previous\": null,"
            + "\"results\": [" + ARTICLE_JSON + "]"
            + "}";

    private MockWebServer server;
    private SpaceflightNewsApi api;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        api = ApiClient.create(server.url("/").toString());
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    public void getArticles_buildsUrlAndParsesJson() throws Exception {
        server.enqueue(new MockResponse().setBody(LIST_JSON));

        Response<ArticlesResponse> response = api.getArticles(20, 0, null).execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        // search = null — параметра в URL нет
        assertEquals("/v4/articles/?limit=20&offset=0", request.getPath());

        assertTrue(response.isSuccessful());
        ArticlesResponse body = response.body();
        assertEquals(31250, body.getCount());
        assertTrue(body.hasMore());
        assertNull(body.getPrevious());
        assertEquals(1, body.getResults().size());

        Article article = body.getResults().get(0);
        assertEquals(28451, article.getId());
        assertEquals("Starship completes orbital refueling test", article.getTitle());
        assertEquals("https://spacenews.com/wp-content/uploads/starship.jpg", article.getImageUrl());
        assertEquals("SpaceNews", article.getNewsSite());
        assertEquals("2026-11-30T18:05:00Z", article.getPublishedAt());
        assertEquals("Jeff Foust, Anna Smith", article.getAuthorNames());
        assertTrue(article.isFeatured());
    }

    @Test
    public void getArticles_addsSearchQuery() throws Exception {
        server.enqueue(new MockResponse().setBody(LIST_JSON));

        api.getArticles(20, 40, "mars rover").execute();

        assertEquals("/v4/articles/?limit=20&offset=40&search=mars%20rover", server.takeRequest().getPath());
    }

    @Test
    public void getArticle_requestsArticleById() throws Exception {
        server.enqueue(new MockResponse().setBody(ARTICLE_JSON));

        Article article = api.getArticle(28451).execute().body();

        assertEquals("/v4/articles/28451/", server.takeRequest().getPath());
        assertEquals("SpaceX transferred propellant between two Starships in orbit.", article.getSummary());
    }

    @Test
    public void lastPage_hasNoMore() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"count\": 0, \"next\": null, \"previous\": null, \"results\": []}"));

        ArticlesResponse body = api.getArticles(20, 0, "nothing").execute().body();

        assertFalse(body.hasMore());
        assertTrue(body.getResults().isEmpty());
    }

    @Test
    public void repository_deliversData() throws Exception {
        server.enqueue(new MockResponse().setBody(LIST_JSON));

        Result<ArticlesResponse> result = new Result<>();
        new ArticleRepository(api).loadArticles(0, null, result);

        assertTrue(result.await());
        assertEquals(1, result.data.get().getResults().size());
        assertNull(result.error.get());
    }

    @Test
    public void repository_reportsHttpError() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(500));

        Result<ArticlesResponse> result = new Result<>();
        new ArticleRepository(api).loadArticles(0, null, result);

        assertTrue(result.await());
        assertEquals("Сервер вернул ошибку (код 500)", result.error.get());
    }

    @Test
    public void repository_reportsNotFound() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(404).setBody("{\"detail\": \"Not found.\"}"));

        Result<Article> result = new Result<>();
        new ArticleRepository(api).loadArticle(1, result);

        assertTrue(result.await());
        assertEquals("Статья не найдена (код 404)", result.error.get());
    }

    @Test
    public void repository_reportsBrokenJson() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"results\": \"не массив\"}"));

        Result<ArticlesResponse> result = new Result<>();
        new ArticleRepository(api).loadArticles(0, null, result);

        assertTrue(result.await());
        assertEquals("Не удалось разобрать ответ сервера", result.error.get());
    }

    /** Ждёт асинхронный ответ репозитория (enqueue отвечает в другом потоке). */
    private static class Result<T> implements ArticleRepository.ResultCallback<T> {
        final AtomicReference<T> data = new AtomicReference<>();
        final AtomicReference<String> error = new AtomicReference<>();
        private final CountDownLatch latch = new CountDownLatch(1);

        @Override
        public void onSuccess(T value) {
            data.set(value);
            latch.countDown();
        }

        @Override
        public void onError(String message) {
            error.set(message);
            latch.countDown();
        }

        boolean await() throws InterruptedException {
            return latch.await(5, TimeUnit.SECONDS);
        }
    }
}
