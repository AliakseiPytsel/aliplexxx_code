package com.example.spacenews.ui.list;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.spacenews.R;
import com.example.spacenews.data.model.Article;
import com.example.spacenews.ui.detail.ArticleDetailFragment;
import com.google.android.material.divider.MaterialDividerItemDecoration;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * Первый экран: список статей (RecyclerView) с поиском, обновлением свайпом и подгрузкой при прокрутке.
 * Фрагмент — это View-слой в MVVM: он не ходит в сеть, а только показывает состояние из ViewModel
 * и передаёт ей действия пользователя.
 */
public class ArticleListFragment extends Fragment {

    /** За сколько строк до конца списка начинать грузить следующую страницу. */
    private static final int LOAD_MORE_THRESHOLD = 5;

    private ArticleListViewModel viewModel;
    private ArticleAdapter adapter;

    private EditText searchInput;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private ProgressBar progress;
    private ProgressBar progressMore;
    private View messageContainer;
    private TextView messageText;
    private Button retryButton;

    public ArticleListFragment() {
        super(R.layout.fragment_article_list); // разметку надует (inflate) сам Fragment
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        requireActivity().setTitle(R.string.app_name);

        // ViewModelProvider вернёт ту же ViewModel, что и до поворота экрана, или создаст новую
        viewModel = new ViewModelProvider(this).get(ArticleListViewModel.class);

        searchInput = view.findViewById(R.id.search_input);
        swipeRefresh = view.findViewById(R.id.swipe_refresh);
        recyclerView = view.findViewById(R.id.recycler_view);
        progress = view.findViewById(R.id.progress);
        progressMore = view.findViewById(R.id.progress_more);
        messageContainer = view.findViewById(R.id.message_container);
        messageText = view.findViewById(R.id.message_text);
        retryButton = view.findViewById(R.id.retry_button);

        setupRecyclerView();
        setupSearch();
        swipeRefresh.setOnRefreshListener(() -> viewModel.refresh());
        retryButton.setOnClickListener(v -> viewModel.retry());

        // Подписка на LiveData. getViewLifecycleOwner() — подписка живёт, пока существует View фрагмента
        viewModel.getArticles().observe(getViewLifecycleOwner(), articles -> {
            adapter.submitList(articles);
            render();
        });
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> render());
        viewModel.getLoadingMore().observe(getViewLifecycleOwner(), isLoadingMore -> render());
        viewModel.getError().observe(getViewLifecycleOwner(), message -> render());
    }

    private void setupRecyclerView() {
        adapter = new ArticleAdapter(this::openArticle);
        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        MaterialDividerItemDecoration divider =
                new MaterialDividerItemDecoration(requireContext(), LinearLayoutManager.VERTICAL);
        divider.setLastItemDecorated(false);
        recyclerView.addItemDecoration(divider);

        // Бесконечная прокрутка: почти дошли до конца — просим следующую страницу
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy <= 0) {
                    return; // листают вверх
                }
                int lastVisible = layoutManager.findLastVisibleItemPosition();
                if (lastVisible >= adapter.getItemCount() - LOAD_MORE_THRESHOLD) {
                    viewModel.onListEndReached();
                }
            }
        });
    }

    private void setupSearch() {
        // Поиск запускается кнопкой «Найти» на клавиатуре
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                viewModel.search(searchInput.getText().toString());
                hideKeyboard();
                recyclerView.scrollToPosition(0);
                return true;
            }
            return false;
        });
        // Поле очистили (крестиком или вручную) — показываем все статьи без поиска
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (s.toString().trim().isEmpty()) {
                    viewModel.search(null);
                }
            }
        });
    }

    /** Рисует экран по текущему состоянию ViewModel. Вызывается при любом изменении любой LiveData. */
    private void render() {
        List<Article> articles = viewModel.getArticles().getValue();
        boolean isEmpty = articles == null || articles.isEmpty();
        boolean isLoading = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        boolean isLoadingMore = Boolean.TRUE.equals(viewModel.getLoadingMore().getValue());
        String error = viewModel.getError().getValue();

        // Первая загрузка — крутилка по центру; обновление непустого списка — крутилка SwipeRefreshLayout
        progress.setVisibility(isLoading && isEmpty ? View.VISIBLE : View.GONE);
        swipeRefresh.setRefreshing(isLoading && !isEmpty);
        progressMore.setVisibility(isLoadingMore ? View.VISIBLE : View.GONE);

        if (isEmpty && !isLoading && error != null) {
            // Список пуст из-за ошибки: текст ошибки и кнопка «Повторить»
            messageContainer.setVisibility(View.VISIBLE);
            messageText.setText(error);
            retryButton.setVisibility(View.VISIBLE);
        } else if (isEmpty && !isLoading) {
            // Запрос прошёл, но статей нет (например, ничего не нашлось)
            messageContainer.setVisibility(View.VISIBLE);
            messageText.setText(R.string.nothing_found);
            retryButton.setVisibility(View.GONE);
        } else {
            messageContainer.setVisibility(View.GONE);
        }

        if (!isEmpty && error != null) {
            // Список уже есть, а обновление или подгрузка не удались: сообщение внизу экрана
            Snackbar.make(requireView(), error, Snackbar.LENGTH_LONG)
                    .setAction(R.string.retry, v -> viewModel.retry())
                    .show();
            viewModel.onErrorShown();
        }
    }

    /** Переход на второй экран: заменяем фрагмент в контейнере и кладём транзакцию в back stack. */
    private void openArticle(Article article) {
        hideKeyboard();
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                .replace(R.id.fragment_container, ArticleDetailFragment.class,
                        ArticleDetailFragment.createArguments(article.getId()))
                .addToBackStack(null) // кнопка «Назад» вернёт список
                .commit();
    }

    private void hideKeyboard() {
        InputMethodManager imm =
                (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        }
        searchInput.clearFocus();
    }
}
