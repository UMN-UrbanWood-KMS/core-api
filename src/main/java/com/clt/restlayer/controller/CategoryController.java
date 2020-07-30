package com.clt.restlayer.controller;

import com.clt.restlayer.model.Categories;
import com.clt.restlayer.dao.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping(path="/rest/categories")
public class CategoryController extends MainController {
    @Autowired
    private CategoryRepository categoryRepository;

    @GetMapping(path="")
    public @ResponseBody
    Iterable<Categories> getAllLinks(){
        return categoryRepository.getErrorLogs();
    }

}
