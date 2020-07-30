package com.clt.restlayer.controller;

import com.clt.restlayer.model.Keywords;
import com.clt.restlayer.dao.KeywordsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping(path="/rest/keywords")
public class KeywordsController {
    @Autowired
    private KeywordsRepository keywordsRepository;

    @GetMapping(path="")
    public @ResponseBody
    Iterable<Keywords> getAllLinks(){
        return keywordsRepository.getCLTKeywords();
    }

}
