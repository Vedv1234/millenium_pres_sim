package com.millenium.presidentsim.domain.model;

public class NewsItem {
    public int month;
    public String text;

    public NewsItem() {}
    public NewsItem(int month, String text) {
        this.month = month;
        this.text = text;
    }
}
