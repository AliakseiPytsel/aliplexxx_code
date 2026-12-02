package com.example.spacenews.ui.detail;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.spacenews.data.model.Article;
import com.example.spacenews.data.repository.ArticleRepository;

import retrofit2.Call;

/** ViewModel экрана с подробной информацией о статье. */
public class ArticleDetailViewModel extends ViewModel {

    private final ArticleRepository repository = ArticleRepository.getInstance();

    private final MutableLiveData<Article> article = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);

    private int articleId = -1;
    private Call<Article> currentCall;

    public LiveData<Article> getArticle() {
        return article;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<String> getError() {
        return error;
    }

    /**
     * Фрагмент вызывает этот метод при каждом создании своего View, в том числе после поворота экрана.
     * Если эта статья уже загружена или загружается, повторного запроса не будет.
     */
    public void loadArticle(int id) {
        if (id == articleId) {
            return;
        }
        articleId = id;
        fetch();
    }

    public void retry() {
        fetch();
    }

    private void fetch() {
        if (currentCall != null) {
            currentCall.cancel();
        }
        loading.setValue(true);
        error.setValue(null);

        currentCall = repository.loadArticle(articleId, new ArticleRepository.ResultCallback<Article>() {
            @Override
            public void onSuccess(Article data) {
                article.setValue(data);
                loading.setValue(false);
            }

            @Override
            public void onError(String message) {
                loading.setValue(false);
                error.setValue(message);
            }
        });
    }

    @Override
    protected void onCleared() {
        if (currentCall != null) {
            currentCall.cancel();
        }
    }
}
