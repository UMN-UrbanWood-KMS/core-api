package com.clt.backend.crawler;

import java.util.HashMap;

public class CrawlExcel {

    private String linkURL;
    private String linkTitle;
    private String category;
    private String authors;
    private String summary;
    private String keywords;

    public CrawlExcel(HashMap<String, String> rowValues) {
        this.linkURL = rowValues.get("linkURL");
        this.linkTitle = rowValues.get("linkTitle");
        this.category = rowValues.get("category");
        this.authors = rowValues.get("authors");
        this.summary = rowValues.get("summary");
        this.keywords = rowValues.get("keywords");
    }

    public String getLinkURL() {
        return linkURL;
    }

    public void setLinkURL(String linkURL) {
        this.linkURL = linkURL;
    }

    public String getLinkTitle() {
        return linkTitle;
    }

    public void setLinkTitle(String linkTitle) {
        this.linkTitle = linkTitle;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        category = category;
    }

    public String getAuthors() {
        return authors;
    }

    public void setAuthors(String authors) {
        this.authors = authors;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getKeywords() {
        return keywords;
    }

    public void setKeywords(String keywords) {
        this.keywords = keywords;
    }


}
