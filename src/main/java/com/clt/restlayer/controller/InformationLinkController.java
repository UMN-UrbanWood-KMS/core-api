package com.clt.restlayer.controller;

import com.clt.restlayer.model.KnowledgeBase;
import com.clt.restlayer.dao.KnowledgeBase_Repository;
import com.clt.restlayer.service.HibernateSearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping(path="/rest/informationlink")
public class InformationLinkController extends MainController {
    @Autowired
    private KnowledgeBase_Repository InfoLinkRepositoy;

    @Autowired
    private HibernateSearchService searchService;

    @GetMapping(path="")
    public @ResponseBody
    Page<KnowledgeBase> getAllLinks(Pageable pageable){
        return InfoLinkRepositoy.AllPapers(pageable);
    }

 /*   @GetMapping(path="/test")
    public @ResponseBody
    List<KnowledgeBase> testSearch(@RequestParam(value = "search", required = false) String query,  Model model){
        List<KnowledgeBase> searchResults = null;
        try{
            searchResults = searchService.sentenceSearch(query, "all", "all", pageable);
        }catch(Exception ex){
            ex.printStackTrace();
        }
        model.addAttribute("search", searchResults);
        return searchResults;
    }
*/
}
