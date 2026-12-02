package com.example.spacenews.ui.detail;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.spacenews.R;
import com.example.spacenews.data.model.Article;
import com.example.spacenews.util.DateFormatter;

/** Второй экран: подробная информация о статье. Получает id статьи через аргументы фрагмента. */
public class ArticleDetailFragment extends Fragment {

    private static final String ARG_ARTICLE_ID = "article_id";

    private ArticleDetailViewModel viewModel;

    private View content;
    private ImageView image;
    private TextView newsSite;
    private TextView title;
    private TextView published;
    private TextView authors;
    private TextView featured;
    private TextView summary;
    private TextView updated;
    private Button openButton;
    private ProgressBar progress;
    private View errorContainer;
    private TextView errorText;

    public ArticleDetailFragment() {
        super(R.layout.fragment_article_detail);
    }

    /**
     * Аргументы для фрагмента. Данные передаём через Bundle, а не через конструктор:
     * после поворота экрана система пересоздаёт фрагмент пустым конструктором и возвращает ему этот Bundle.
     */
    public static Bundle createArguments(int articleId) {
        Bundle args = new Bundle();
        args.putInt(ARG_ARTICLE_ID, articleId);
        return args;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        requireActivity().setTitle(R.string.details_title);

        content = view.findViewById(R.id.content);
        image = view.findViewById(R.id.detail_image);
        newsSite = view.findViewById(R.id.detail_news_site);
        title = view.findViewById(R.id.detail_title);
        published = view.findViewById(R.id.detail_published);
        authors = view.findViewById(R.id.detail_authors);
        featured = view.findViewById(R.id.detail_featured);
        summary = view.findViewById(R.id.detail_summary);
        updated = view.findViewById(R.id.detail_updated);
        openButton = view.findViewById(R.id.open_button);
        progress = view.findViewById(R.id.progress);
        errorContainer = view.findViewById(R.id.error_container);
        errorText = view.findViewById(R.id.error_text);
        Button retryButton = view.findViewById(R.id.retry_button);
        retryButton.setOnClickListener(v -> viewModel.retry());

        int articleId = requireArguments().getInt(ARG_ARTICLE_ID);
        viewModel = new ViewModelProvider(this).get(ArticleDetailViewModel.class);
        viewModel.loadArticle(articleId);

        viewModel.getArticle().observe(getViewLifecycleOwner(), article -> {
            if (article != null) {
                bind(article);
            }
            render();
        });
        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> render());
        viewModel.getError().observe(getViewLifecycleOwner(), message -> render());
    }

    private void render() {
        boolean hasArticle = viewModel.getArticle().getValue() != null;
        boolean isLoading = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        String error = viewModel.getError().getValue();

        content.setVisibility(hasArticle ? View.VISIBLE : View.GONE);
        progress.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        boolean showError = !hasArticle && !isLoading && error != null;
        errorContainer.setVisibility(showError ? View.VISIBLE : View.GONE);
        if (showError) {
            errorText.setText(error);
        }
    }

    private void bind(Article article) {
        Glide.with(this)
                .load(article.getImageUrl())
                .placeholder(R.drawable.image_placeholder)
                .error(R.drawable.image_placeholder)
                .centerCrop()
                .into(image);

        newsSite.setText(article.getNewsSite());
        title.setText(article.getTitle());
        published.setText(getString(R.string.published_at,
                DateFormatter.formatDateTime(article.getPublishedAt())));

        String authorNames = article.getAuthorNames();
        authors.setVisibility(authorNames.isEmpty() ? View.GONE : View.VISIBLE);
        authors.setText(getString(R.string.authors, authorNames));

        featured.setVisibility(article.isFeatured() ? View.VISIBLE : View.GONE);
        summary.setText(article.getSummary());

        boolean wasUpdated = article.getUpdatedAt() != null
                && !article.getUpdatedAt().equals(article.getPublishedAt());
        updated.setVisibility(wasUpdated ? View.VISIBLE : View.GONE);
        updated.setText(getString(R.string.updated_at, DateFormatter.formatDateTime(article.getUpdatedAt())));

        openButton.setOnClickListener(v -> openInBrowser(article.getUrl()));
        openButton.setEnabled(article.getUrl() != null);
    }

    /** Открывает полную статью в браузере через неявный Intent. */
    private void openInBrowser(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
    }
}
