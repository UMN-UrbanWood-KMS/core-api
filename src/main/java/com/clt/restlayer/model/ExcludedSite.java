package com.clt.restlayer.model;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "excludedsites")
public class ExcludedSite {

    @Id
    private String URL;

    public ExcludedSite(){

    }
    public ExcludedSite(String URL){
        this.URL = URL;
    }
    public String getUrl() {
        return this.URL;
    }

    public void setUrl(String URL) {
        this.URL = URL;
    }

}
