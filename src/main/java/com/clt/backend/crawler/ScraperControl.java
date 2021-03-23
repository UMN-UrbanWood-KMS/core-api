package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 * Controller class for Integrating URL Scraper methods
 * <p>
 * ScraperControl employs two different methods of downloading the web page from
 * a URL. JSoup returns a Document containing the webpage in html format.  Chrome
 * returns a text conversion of a pdf rendering of the webpage.  Both formats
 * contain links.  The Document is parseable via JSoup to recover the links. The
 * chrome text document is not searchable via JSoup for links, and must be
 * processed differently within the CLT_Spider main class.
 * </p>
 * @version 1.0 20-Dec-2018
 * @author Ed Thomas
 */

import org.jsoup.nodes.Document;



public class ScraperControl {
    Document doc;
    String pdfdoc;
    jsScraper jsScraperThread;
    chromeScraper chromeScraperThread;
    String ErrorMessage = "ScraperControl: Unknown Error";
    private static int TimeOut = 60; // timeout in  2 second Intervals (60 seconds total)
    boolean jsScraper_TO_Error = false, chromeScraper_TO_Error = false;
    boolean chromeDownload;

    ScraperControl(UW_Knowledgebase link, boolean chromeOnly){
        boolean done;
        chromeDownload = false;
        int count, jsoupBodyLength=0;
        this.doc=null;
        this.ErrorMessage = null;

        if (!link.getURL().isSSL() && !chromeOnly && !link.getURL().isPHP()) {
            try {
                jsScraperThread = new jsScraper(link);
                jsScraperThread.run();

                done = false;
                count = 0;
                while (!done) {  // wait/monitor the jsoup scraper thread
                    if (!jsScraperThread.isAlive()) {
                        done = true;
                        //System.out.println("jsScraper thread finished");
                    } else {
                        //System.out.println("jsScraper Tick: "+count);
                        if (count > TimeOut) {
                            jsScraperThread.stop();
                            jsScraper_TO_Error = true;
                            done = true;
                        } else {
                            TimeOut++;
                            Thread.sleep(2000L);
                        }
                    }
                } // done

                if (!jsScraper_TO_Error) {
                    if (jsScraperThread.isContentLoaded() && !jsScraperThread.isErrorCondition()) {
                        doc = jsScraperThread.getSoupDoc();
                    } else {
                        jsScraper_TO_Error = true;
                        //jsScraperThread = null;
                    }
                }
                jsoupBodyLength = doc.body().text().length();

            } catch (Exception e) {
                jsScraper_TO_Error = true;
            }
        }

        System.out.println("jsoupBodyLength "+jsoupBodyLength);

        if (jsoupBodyLength <1024) {
            System.out.println("JSOUP returned document body less than 512 bytes. Retrying with Chrome.");
        }

        /*
         * If document load via jsoup failed or uses https, then try to obtain the file using headless chrome.
         */
        if (jsScraper_TO_Error || link.getURL().isSSL() || chromeOnly
                || doc == null || jsoupBodyLength < 1024) {
            try {
                chromeScraperThread = new chromeScraper(link);
                chromeScraperThread.run();

                done = false;
                count = 0;
                while (!done) { // wait/monitor the jsoup scraper thread
                    //System.out.println("ChromeScraper elapsed Time: " + count*2);
                    if (!chromeScraperThread.isAlive()) {
                        done = true;
                        //System.out.println("chromeScraper thread finished");
                    } else {
                        if (count > TimeOut) {
                            //System.out.println("ChromeScraper TimeOut!");
                            chromeScraperThread.stop();
                            chromeScraper_TO_Error = true;
                            //System.out.println("ChromeScraper Stopped!");
                            done = true;
                        } else {
                            count++;
                            Thread.sleep(2000L);
                        }
                    }
                } // done

                if (!chromeScraper_TO_Error) {
                    if (chromeScraperThread.isContentLoaded() && !chromeScraperThread.isErrorCondition()) {
                        //System.out.println("Preparing to retrieve chromedoc! ...");
                        pdfdoc = chromeScraperThread.getChromeDoc();
                        chromeDownload = true;
                        //System.out.println("Success! http doc retreived from chromium Scraper!");
                    } else {
                        chromeScraper_TO_Error = true;
                        //System.out.println("ChromeScraper Error Set!!!!");
                        //chromeScraperThread = null;
                    }
                }

            } catch (Exception E) {
                //System.out.println("Unknown Exception thrown in chromeScraper control");
                chromeScraper_TO_Error = true;
            }
        } // jsScraper_TO_Error

        try {
            if (chromeScraper_TO_Error)
                this.ErrorMessage = chromeScraperThread.getErrorMessage();
            else if (jsScraper_TO_Error)
                this.ErrorMessage = jsScraperThread.getErrorMessage();
        } catch (Exception E) {
            this.ErrorMessage = "Unknown Error related to scraper thread failure: URL caused multiple failures!";
        }
    } // ScraperControl


    /*
     * modified: 27-November-2018
     *     Note: A true error condition exists only when both the jsoup and the chrome scraper attempts
     *           failed to accomplish the download.
     */
    boolean isErrorCondition() {
        if (this.chromeScraper_TO_Error == true && this.jsScraper_TO_Error == true)
            return true;
        return false;
    }


    public String getErrorMessage() {
        return this.ErrorMessage;
    }


    Document gethttpDoc() {
        return this.doc;
    }

    boolean isChromeDownload() {
        return chromeDownload;
    }

    String getpdfDoc() {
        return this.pdfdoc;
    }
}
