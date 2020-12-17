package com.clt.restlayer.model;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "excludedsuburls")
public class ExcludedSubUrl {

    @Id
    private String subURL;

    public String getSubURL() {
        return this.subURL;
    }

    public void setSubURL(String subURL) {
        this.subURL = subURL;
    }

}
