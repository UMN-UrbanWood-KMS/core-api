package com.clt.backend.crawler;

import com.clt.restlayer.dao.ExcludedSiteRepository;
import com.clt.restlayer.model.ExcludedSite;
import org.springframework.beans.factory.annotation.Autowired;

public class TestClass {


    private ExcludedSiteRepository excludedSiteRepository;

    @Autowired
    public TestClass(ExcludedSiteRepository excludedSiteRepository){
        this.excludedSiteRepository = excludedSiteRepository;
    }
    public void Persistance(){
        ExcludedSite excludedSite = new ExcludedSite();
        excludedSite.setMainUrl("TESTING_BOOM");
        excludedSiteRepository.save(excludedSite);
    }
}
