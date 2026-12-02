package com.example.spacenews.ui.list;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.spacenews.R;
import com.example.spacenews.data.model.Article;
import com.example.spacenews.util.DateFormatter;

import java.util.Objects;

/**
 * Адаптер RecyclerView: создаёт строки списка (onCreateViewHolder) и заполняет их данными (onBindViewHolder).
 * ListAdapter сам сравнивает старый и новый список (DiffUtil) и обновляет только изменившиеся строки.
 */
public class ArticleAdapter extends ListAdapter<Article, ArticleAdapter.ArticleViewHolder> {

    /** Что делать при нажатии на статью — передаёт фрагмент. */
    public interface OnArticleClickListener {
        void onArticleClick(Article article);
    }

    private final OnArticleClickListener clickListener;

    public ArticleAdapter(OnArticleClickListener clickListener) {
        super(DIFF_CALLBACK);
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public ArticleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_article, parent, false);
        return new ArticleViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ArticleViewHolder holder, int position) {
        holder.bind(getItem(position), clickListener);
    }

    /** ViewHolder хранит ссылки на View одной строки, чтобы не вызывать findViewById при каждой прокрутке. */
    static class ArticleViewHolder extends RecyclerView.ViewHolder {

        private final ImageView image;
        private final TextView title;
        private final TextView summary;
        private final TextView meta;

        ArticleViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.article_image);
            title = itemView.findViewById(R.id.article_title);
            summary = itemView.findViewById(R.id.article_summary);
            meta = itemView.findViewById(R.id.article_meta);
        }

        void bind(Article article, OnArticleClickListener clickListener) {
            title.setText(article.getTitle());
            summary.setText(article.getSummary());
            summary.setVisibility(isEmpty(article.getSummary()) ? View.GONE : View.VISIBLE);
            meta.setText(itemView.getContext().getString(R.string.article_meta,
                    article.getNewsSite(), DateFormatter.formatDate(article.getPublishedAt())));

            // Glide скачивает картинку в фоновом потоке, кэширует и ставит в ImageView
            Glide.with(image)
                    .load(article.getImageUrl())
                    .placeholder(R.drawable.image_placeholder)
                    .error(R.drawable.image_placeholder)
                    .centerCrop()
                    .into(image);

            itemView.setOnClickListener(v -> clickListener.onArticleClick(article));
        }

        private static boolean isEmpty(String text) {
            return text == null || text.trim().isEmpty();
        }
    }

    /** Правила сравнения для DiffUtil: одна ли это статья и изменилось ли её содержимое. */
    private static final DiffUtil.ItemCallback<Article> DIFF_CALLBACK = new DiffUtil.ItemCallback<Article>() {
        @Override
        public boolean areItemsTheSame(@NonNull Article oldItem, @NonNull Article newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Article oldItem, @NonNull Article newItem) {
            return Objects.equals(oldItem.getTitle(), newItem.getTitle())
                    && Objects.equals(oldItem.getSummary(), newItem.getSummary())
                    && Objects.equals(oldItem.getImageUrl(), newItem.getImageUrl())
                    && Objects.equals(oldItem.getNewsSite(), newItem.getNewsSite())
                    && Objects.equals(oldItem.getPublishedAt(), newItem.getPublishedAt());
        }
    };
}
