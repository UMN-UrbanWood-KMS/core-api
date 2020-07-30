package com.clt.restlayer.controller;

import com.clt.restlayer.model.ErrorLog;
import com.clt.restlayer.dao.ErrorLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping(path="/rest/errorlogs")
public class ErrorLogController extends MainController {
    @Autowired
    private ErrorLogRepository errorLogRepositoy;

    @GetMapping(path="")
    public @ResponseBody
    Iterable<ErrorLog> getAllLinks(){
        return errorLogRepositoy.getErrorLogs();
    }

}
