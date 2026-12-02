package com.example.spacenews.ui.list;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.spacenews.data.model.Article;
import com.example.spacenews.data.model.ArticlesResponse;
import com.example.spacenews.data.repository.ArticleRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;

/**
 * ViewModel экрана списка (буква VM в MVVM).
 * Хранит состояние экрана и переживает поворот: фрагмент пересоздаётся, а ViewModel и данные остаются,
 * поэтому повторного запроса в сеть не будет.
 * Фрагмент только подписывается на LiveData и рисует то, что в них лежит.
 */
public class ArticleListViewModel extends ViewModel {

    private final ArticleRepository repository = ArticleRepository.getInstance();

    // MutableLiveData меняем только здесь, а наружу отдаём LiveData (только для чтения)
    private final MutableLiveData<List<Article>> articles = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);     // первая страница / обновление
    private final MutableLiveData<Boolean> loadingMore = new MutableLiveData<>(false); // следующие страницы
    private final MutableLiveData<String> error = new MutableLiveData<>(null);

    private String query = null;         // текущий поисковый запрос (null — без поиска)
    private int nextOffset = 0;          // с какой статьи начинать следующую страницу
    private boolean hasMore = true;      // есть ли ещё страницы на сервере
    private boolean lastRequestWasReset = true;
    private boolean loadMoreFailed = false;
    private Call<ArticlesResponse> currentCall;

    public ArticleListViewModel() {
        // ViewModel создаётся один раз на экран, поэтому первая загрузка запускается здесь, а не во фрагменте
        refresh();
    }

    public LiveData<List<Article>> getArticles() {
        return articles;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<Boolean> getLoadingMore() {
        return loadingMore;
    }

    public LiveData<String> getError() {
        return error;
    }

    public String getQuery() {
        return query;
    }

    /** Загрузить список заново с первой страницы (свайп вниз). */
    public void refresh() {
        load(true);
    }

    /** Новый поиск. Пустая строка — сбросить поиск и показать все статьи. */
    public void search(String text) {
        String newQuery = text == null || text.trim().isEmpty() ? null : text.trim();
        boolean same = newQuery == null ? query == null : newQuery.equals(query);
        if (same) {
            return;
        }
        query = newQuery;
        load(true);
    }

    /** Пользователь долистал почти до конца списка — подгружаем следующую страницу. */
    public void onListEndReached() {
        if (loadMoreFailed) {
            return; // после ошибки ждём, пока пользователь сам нажмёт «Повторить»
        }
        loadMore();
    }

    /** Кнопка «Повторить» после ошибки. */
    public void retry() {
        List<Article> current = articles.getValue();
        if (lastRequestWasReset || current == null || current.isEmpty()) {
            load(true);
        } else {
            loadMore();
        }
    }

    /** Фрагмент показал ошибку во всплывающем сообщении — больше её показывать не нужно. */
    public void onErrorShown() {
        error.setValue(null);
    }

    private void loadMore() {
        if (Boolean.TRUE.equals(loading.getValue()) || Boolean.TRUE.equals(loadingMore.getValue()) || !hasMore) {
            return;
        }
        load(false);
    }

    /**
     * @param reset true — загрузить первую страницу и заменить список, false — дописать следующую страницу
     */
    private void load(boolean reset) {
        if (currentCall != null) {
            currentCall.cancel(); // старый запрос больше не нужен (например, начали новый поиск)
        }
        final int offset = reset ? 0 : nextOffset;
        lastRequestWasReset = reset;
        loadMoreFailed = false;
        loading.setValue(reset);
        loadingMore.setValue(!reset);
        error.setValue(null);

        currentCall = repository.loadArticles(offset, query,
                new ArticleRepository.ResultCallback<ArticlesResponse>() {
                    @Override
                    public void onSuccess(ArticlesResponse response) {
                        List<Article> updated = new ArrayList<>();
                        List<Article> current = articles.getValue();
                        if (!reset && current != null) {
                            updated.addAll(current);
                        }
                        updated.addAll(response.getResults());

                        nextOffset = offset + response.getResults().size();
                        hasMore = response.hasMore() && !response.getResults().isEmpty();
                        // setValue — потому что Retrofit вызывает callback в главном потоке.
                        // Из фонового потока нужно было бы вызывать postValue.
                        articles.setValue(updated);
                        loading.setValue(false);
                        loadingMore.setValue(false);
                    }

                    @Override
                    public void onError(String message) {
                        loadMoreFailed = !reset;
                        loading.setValue(false);
                        loadingMore.setValue(false);
                        error.setValue(message);
                    }
                });
    }

    /** Экран закрыт навсегда (не поворот) — отменяем незавершённый запрос. */
    @Override
    protected void onCleared() {
        if (currentCall != null) {
            currentCall.cancel();
        }
    }
}
