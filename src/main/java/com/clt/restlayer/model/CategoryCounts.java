package com.clt.restlayer.model;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "categorycounts")
public class CategoryCounts {

    private String Occurence;
    @Id
    private String Category;

    public String getOccurence() {
        return Occurence;
    }

    public void setOccurence(String occurence) {
        Occurence = occurence;
    }

    public String getCategory() {
        return Category;
    }

    public void setCategory(String category) {
        Category = category;
    }

}
