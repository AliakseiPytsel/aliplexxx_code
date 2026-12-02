package com.example.spacenews.data.model;

import com.google.gson.annotations.SerializedName;

/** Автор статьи. В JSON: {"name": "...", "socials": {...}}. Поле socials нам не нужно, поэтому его нет. */
public class Author {

    @SerializedName("name")
    private String name;

    public String getName() {
        return name;
    }
}
