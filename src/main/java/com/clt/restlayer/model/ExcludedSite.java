package com.clt.restlayer.model;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "excludedsites")
public class ExcludedSite {

    @Id
    private String MainURL;

    public ExcludedSite(){

    }
    public ExcludedSite(String MainURL){
        this.MainURL = MainURL;
    }
    public String getMainUrl() {
        return MainURL;
    }

    public void setMainUrl(String MainURL) {
        this.MainURL = MainURL;
    }

}
