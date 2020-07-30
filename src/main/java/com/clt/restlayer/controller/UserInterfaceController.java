package com.clt.restlayer.controller;

import com.clt.restlayer.dao.ContactMessageRepository;
import com.clt.restlayer.dao.InformationLink_Repository;
import com.clt.restlayer.model.ContactMessage;
import com.clt.restlayer.model.InformationLink;
import com.clt.restlayer.service.HibernateSearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
@RequestMapping(path="/")
public class UserInterfaceController {

    @Autowired
    private InformationLink_Repository InfoLinkRespository;

    @Autowired
    private ContactMessageRepository contactMessageRepository;


    @Autowired
    private HibernateSearchService searchService;

    HashMap<String, String> categoryConversionMap = new HashMap<>();

    public UserInterfaceController(){
        categoryConversionMap.put("market","Markets");
        categoryConversionMap.put("economics","Economics/Costs");
        categoryConversionMap.put("caseStudy","Case Study/Projects");
        categoryConversionMap.put("commercial","Commercial/Company Information");
        categoryConversionMap.put("tallBuildings","Tall Buildings");
        categoryConversionMap.put("design","Design/Architectural aspects");
        categoryConversionMap.put("standards","Standards/Building code");
        categoryConversionMap.put("seismic","Seismic Performance");
        categoryConversionMap.put("firePerformance","Fire Performance");
        categoryConversionMap.put("mechanicalPerformance","Mechanical Performance");
        categoryConversionMap.put("bonding","Bonding/Adhesives");
        categoryConversionMap.put("vibration","Vibration/Acoustic Performance");
        categoryConversionMap.put("moisture","Moisture/Durability");
        categoryConversionMap.put("rawMaterials","Raw Materials");
        categoryConversionMap.put("alternative","Alternative/Hybrid Configurations");
        categoryConversionMap.put("general","General Information");
        categoryConversionMap.put("environmental","Environmental Performance");
        categoryConversionMap.put("other","Other");
        categoryConversionMap.put("connectors","Connectors");
    }

    @GetMapping(path="/")
    public String search(@RequestParam(value = "search", required = false)  String query,
                         @RequestParam(value = "category", required = false)  String [] category,
                         @RequestParam(value = "linktype", required = false)  String [] linktype,
                         Pageable pageable, Model model){
        String[] defCategoryArray = {};
        category = (category == null? defCategoryArray : category);
        linktype = (linktype == null? defCategoryArray : linktype);
        List<InformationLink> searchResults;
        Page<InformationLink> page = null;
        if(query==null || query==""){
            if(category.length >0 && linktype.length>0){
                page = InfoLinkRespository.AllPapers_bothFilters(pageable, linktype, category);
            }else if(category.length>0 && linktype.length==0){
                page = InfoLinkRespository.AllPapers_category(pageable, category);
            }else if(category.length==0 && linktype.length>0){
                page = InfoLinkRespository.AllPapers_linkType(pageable, linktype);
            }else{
                if(pageable.getSort()!=null){
                    page = InfoLinkRespository.AllPapers(pageable);
                }else{
                    page = InfoLinkRespository.AllPapers_SortByLastExplored(pageable);
                }
            }
        }else{
            try{
                /*searchResults = searchService.sentenceSearch(query, category, linktype, pageable);
                page = toPage(searchResults, pageable);*/
                String categoryArray = (category.length!=0)? String.join(" ", category) : "all";
                String linkArray = (linktype.length!=0)? String.join(" ", linktype): "all";
                page = searchService.sentenceSearch(query, categoryArray, linkArray, pageable);
            }catch(Exception ex){
                ex.printStackTrace();
            }
        }

        int totalPages = page.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages)
                    .boxed()
                    .collect(Collectors.toList());
            model.addAttribute("pageNumbers", pageNumbers);
        }

        model.addAttribute("prevSearch", query);
        model.addAttribute("prevCategory", category);
        model.addAttribute("prevLinkType", linktype);
        model.addAttribute("totallinks", page.getTotalElements());
        page.forEach(link -> {
            link.setCategory(categoryConversionMap.get(link.getCategory()));
        });
        model.addAttribute("page", page);

        String sortString = "";
        if(pageable.getSort()!=null){
            for(Sort.Order sort : pageable.getSort()){
                String direction = sort.getDirection().isAscending()? "asc" : "desc";
                if(!sort.getProperty().equalsIgnoreCase("lastExplored")){
                    sortString = sort.getProperty()+","+direction;
                }
                break;
            }
        }
        model.addAttribute("prevSort", sortString);
        return "live";
    }

    private Page toPage(List list, Pageable pageable) {
        if (pageable.getOffset() >= list.size()) {
            // return page;
        }
        int startIndex = (int)pageable.getOffset();
        int endIndex = (int) ((pageable.getOffset() + pageable.getPageSize()) > list.size() ?
                list.size() :
                pageable.getOffset() + pageable.getPageSize());
        List subList = list.subList(startIndex, endIndex);
        return new PageImpl(subList, pageable, list.size());
    }

    @RequestMapping(value = "/submitMessage", method = RequestMethod.POST)
    public ResponseEntity<?> submitMessage(@RequestBody ContactMessage contactMessage){
        contactMessage.setDate(convertUtilToSql(new java.util.Date()));
        try{
            if(contactMessage.getMessage()!=null){
                contactMessageRepository.save(contactMessage);
            }
        }catch(Exception e){
            return new ResponseEntity(HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return new ResponseEntity<>(contactMessage, HttpStatus.OK);
    }

    private java.sql.Date convertUtilToSql(java.util.Date uDate) {
        java.sql.Date sDate = new java.sql.Date(uDate.getTime());
        return sDate;
    }
}

//http://localhost:8080/demo/startCrawler?mode=1&option=3