package com.clt.restlayer.controller;

import com.clt.restlayer.model.ExcludedSite;
import com.clt.restlayer.dao.ExcludedSiteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping(path="/rest/excludedsites")
public class ExcludedSiteController extends MainController {
    @Autowired
    private ExcludedSiteRepository excludedSiteRepository;

    @GetMapping(path="")
    public @ResponseBody
    Iterable<ExcludedSite> getAllLinks(){
        return excludedSiteRepository.getExcludedSites();
    }

}
