package com.clt.restlayer.model;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

@Entity
@Table(name = "excludedurl")
public class ExcludedUrl {

    @Id
    private String URL;

    private Date timestamp;

    public ExcludedUrl() {}

    public ExcludedUrl(String URL) {
        this.URL = URL;
    }

    public Date getTimestamp() {
        return this.timestamp;
    }

    public void setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
    }


    public String getURL() {
        return this.URL;
    }

    public void setURL(String URL) {
        this.URL = URL;
    }

}
