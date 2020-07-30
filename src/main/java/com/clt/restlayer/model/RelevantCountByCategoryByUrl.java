package com.clt.restlayer.model;

import javax.persistence.*;

@Entity
@Table(name = "relevantcountbycategorybyurl")
public class RelevantCountByCategoryByUrl {
    @Column(name="mainURL")
    private String mainURL;
    @Column(name="category")
    @Id
    private String Category;
    @Column(name="relevantCount")
    private String relevantCount;

    public String getMainURL() {
        return mainURL;
    }

    public void setMainURL(String mainURL) {
        this.mainURL = mainURL;
    }

    public String getCategory() {
        return Category;
    }

    public void setCategory(String category) {
        Category = category;
    }

    public String getRelevantCount() {
        return relevantCount;
    }

    public void setRelevantCount(String relevantCount) {
        this.relevantCount = relevantCount;
    }

}
