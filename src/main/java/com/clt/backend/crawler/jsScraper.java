/*
 *    class: jsScraper
 * modified: 15-November-2018
 *  authors: Ed Thomas
 *  purpose: Runs the jsoup document retrieval operation in a separate thread.  This thread is
 *           then monitored to see if the download stalls.  The jsoup methods seem to frequently
 *           stall and hang the entire crawler process. This method was developed to prevent
 *           hanging of the entire crawler thread.
 */

package com.clt.backend.crawler;


import java.io.IOException;
import java.io.File;
import java.lang.ProcessBuilder.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;


public class jsScraper extends Thread {
    private boolean contentLoaded;
    private boolean errorCondition;
    String ErrorMessage;
    private Document soupDoc;
    spiderURL URL;
    int LinkID;

    public jsScraper(spiderURL url, int linkID) {
        this.soupDoc = null;
        this.contentLoaded = false;
        this.errorCondition = false;
        this.URL = url;
        this.LinkID = linkID;
    }

    public jsScraper() {
        this.soupDoc = null;
        this.contentLoaded = false;
        this.errorCondition = false;
        this.URL = null;
        this.LinkID = 0;
    }


    @Override
    public void run() {
        try {
            //System.out.println("Attempting download of page using JSoup");
            soupDoc = Jsoup
                    .connect(this.URL.path())
                    .maxBodySize(0)
                    .userAgent("Mozilla/5.0 (compatible; CLTbot/0.5; +http://cfans-oaespino-prd-web-01.oit.umn.edu/clt/)")
                    .timeout(15000)  // 15 second timeout  this seems to do nothing!
                    .get();
            this.contentLoaded = true;
            //System.out.println("jsScraper: Content downloaded!");
            //System.out.println("JSoup Done!");
        } catch (IOException e) {
            this.ErrorMessage =  "jsScraper(Warning) IOException encountered retrieving web document from "+
                    URL.path();
            this.errorCondition = true;

            //     storeInformationLink(url.path(), url, " ", " ", null, null,
            //                         discoverDate, todaysDate,null, 0, STATUS_WEB_ERROR,
            //                         level, null, null, linkID,  null, false, false);
        } catch (Exception e) {
            this.ErrorMessage =  "jsScraper(Warning) Exception encountered retrieving web document from "+
                    URL.path();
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
