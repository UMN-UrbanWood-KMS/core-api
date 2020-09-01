package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 * Runs the jsoup document retrieval operation in a separate thread.  This
 * thread is then monitored to see if the download stalls.  The jsoup methods
 * seem to frequently stall and hang the entire crawler process. This method
 * was developed to prevent hanging of the entire crawler thread.
 *
 * @Version 1.1  23-October-2019
 * @Author  Ed Thomas
 */

import java.io.IOException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;


public class jsScraper extends Thread {
    private boolean contentLoaded;
    private boolean errorCondition;
    private String ErrorMessage;
    private Document soupDoc;
    private UW_Knowledgebase link;


    public jsScraper(UW_Knowledgebase link) {
        this.soupDoc = null;
        this.contentLoaded = false;
        this.errorCondition = false;
        this.link = link;
    }


    @Override
    public void run() {
        try {
            //System.out.println("Attempting download of page using JSoup");
            soupDoc = Jsoup
                    .connect(link.getURL().getURL())
                    .maxBodySize(0)
                    .userAgent("Mozilla/5.0 (compatible; CLTbot/0.5; +http://cfans-oaespino-prd-web-01.oit.umn.edu/clt/)")
                    .timeout(15000)  // 15 second timeout  this seems to do nothing!
                    .get();
            this.contentLoaded = true;
        } catch (IOException e) {
            this.ErrorMessage =  "jsScraper(Warning) IOException encountered retrieving web document from "+
                    link.getURL().getURL();
            this.errorCondition = true;

            //     storeInformationLink(url.path(), url, " ", " ", null, null,
            //                         discoverDate, todaysDate,null, 0, STATUS_WEB_ERROR,
            //                         level, null, null, linkID,  null, false, false);
        } catch (Exception e) {
            this.ErrorMessage =  "jsScraper(Warning) Exception encountered retrieving web document from "+
                    link.getURL().getURL();
            this.errorCondition = true;
        }
    } // run



    public void close() {
        this.soupDoc = null;
        this.contentLoaded = false;
    }

    public boolean isContentLoaded() {
        return this.contentLoaded;
    }

    public Document getSoupDoc(){
        return this.soupDoc;
    }

    public boolean isErrorCondition() {
        return this.errorCondition;
    }

    public String getErrorMessage() {
        return this.ErrorMessage;
    }
} // jsScraper
