package com.clt.restlayer.controller;

import com.clt.restlayer.model.ExcludedSubUrl;
import com.clt.restlayer.dao.ExcludedSubUrlRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping(path="/rest/excludedsuburls")
public class ExcludedSubUrlController extends MainController {
    @Autowired
    private ExcludedSubUrlRepository excludedSubUrlRepository;

    @GetMapping(path="")
    public @ResponseBody
    Iterable<ExcludedSubUrl> getAllLinks(){
        return excludedSubUrlRepository.getExcludedSubUrls();
    }

}
