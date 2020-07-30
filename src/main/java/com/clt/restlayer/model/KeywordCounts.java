package com.clt.restlayer.model;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "keywordcounts")
public class KeywordCounts {

    private String occurence;
    @Id
    private String keyword;

    public String getOccurence() {
        return occurence;
    }

    public void setOccurence(String occurence) {
        occurence = occurence;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        keyword = keyword;
    }

}
