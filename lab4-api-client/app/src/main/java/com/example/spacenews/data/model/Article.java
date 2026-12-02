package com.example.spacenews.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Модель одной статьи из Spaceflight News API.
 * Gson сам заполняет поля по именам из JSON: имя ключа указано в @SerializedName,
 * поэтому в Java можно писать imageUrl вместо image_url.
 *
 * Пример JSON:
 * {
 *   "id": 12345,
 *   "title": "...",
 *   "authors": [{"name": "..."}],
 *   "url": "https://...",
 *   "image_url": "https://.../photo.jpg",
 *   "news_site": "SpaceNews",
 *   "summary": "...",
 *   "published_at": "2026-12-01T10:15:00Z",
 *   "updated_at": "2026-12-01T10:20:00Z",
 *   "featured": false
 * }
 */
public class Article {

    @SerializedName("id")
    private int id;

    @SerializedName("title")
    private String title;

    @SerializedName("authors")
    private List<Author> authors;

    @SerializedName("url")
    private String url;

    @SerializedName("image_url")
    private String imageUrl;

    @SerializedName("news_site")
    private String newsSite;

    @SerializedName("summary")
    private String summary;

    @SerializedName("published_at")
    private String publishedAt;

    @SerializedName("updated_at")
    private String updatedAt;

    @SerializedName("featured")
    private boolean featured;

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public List<Author> getAuthors() {
        return authors != null ? authors : new ArrayList<>();
    }

    /** Имена авторов через запятую или пустая строка, если авторов нет. */
    public String getAuthorNames() {
        StringBuilder names = new StringBuilder();
        for (Author author : getAuthors()) {
            if (author == null || author.getName() == null || author.getName().trim().isEmpty()) {
                continue;
            }
            if (names.length() > 0) {
                names.append(", ");
            }
            names.append(author.getName().trim());
        }
        return names.toString();
    }

    public String getUrl() {
        return url;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getNewsSite() {
        return newsSite;
    }

    public String getSummary() {
        return summary;
    }

    public String getPublishedAt() {
        return publishedAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public boolean isFeatured() {
        return featured;
    }
}
