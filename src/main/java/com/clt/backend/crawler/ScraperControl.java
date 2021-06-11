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
 * @version 1.1 11, June 2021
 * @author Ed Thomas
 */

import org.jsoup.nodes.Document;
import java.nio.file.Path;


public class ScraperControl {
    Document doc;
    String pdfdoc;
    jsScraper jsScraperThread;
    chromeScraper chromeProcess;
    int threadID;
    String ErrorMessage = "ScraperControl: Unknown Error";
    private static int TimeOut = 60; // timeout in  2 second Intervals (60 seconds total)
    private boolean jsScraperError, chromeScraperError;
    private boolean chromeDownload, resourceFileDownloaded;
    private Path resourceFilePath;
    private String pageTitle;

    ScraperControl(UW_Knowledgebase link, boolean chromeOnly, int threadID){
        boolean done;
        chromeDownload = false;
        resourceFileDownloaded = false;
        int count, jsoupBodyLength=0;
        this.doc=null;
        this.threadID = threadID;
        this.ErrorMessage = null;
        jsScraperError = false;
        chromeScraperError = false;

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
                            jsScraperError = true;
                            done = true;
                        } else {
                            TimeOut++;
                            Thread.sleep(2000L);
                        }
                    }
                } // done

                if (!jsScraperError) {
                    if (jsScraperThread.isContentLoaded() && !jsScraperThread.isErrorCondition()) {
                        doc = jsScraperThread.getSoupDoc();
                    } else {
                        jsScraperError = true;
                    }
                }
                jsoupBodyLength = doc.body().text().length();

            } catch (Exception e) {
                jsScraperError = true;
            }
        }

        System.out.println("jsoupBodyLength "+jsoupBodyLength);

        /*
         * If document load via jsoup failed or uses https, then try to obtain the file using headless chrome.
         */
        if (jsScraperError || link.getURL().isSSL() || chromeOnly || doc == null || jsoupBodyLength < 1024) {
            try {
                chromeProcess = new chromeScraper(link, threadID);

                if (!chromeProcess.isErrorCondition()) {
                    if (chromeProcess.isContentLoaded()) {
                        pdfdoc = chromeProcess.getPageContent();
                        pageTitle = chromeProcess.getPageTitle();
                    }
                    if (chromeProcess.isResourceFileDownloaded()) {
                        this.resourceFilePath = chromeProcess.getResourceFilePath();
                        this.resourceFileDownloaded = true;
                    }
                    chromeDownload = true;
                } else { // Error Condition
                    chromeDownload = false;
                    chromeScraperError = true;
                    this.ErrorMessage = chromeProcess.getErrorMessage();
                }

            } catch (Exception E) {
                this.ErrorMessage = "Unknown Error related to scraper thread failure: URL caused multiple failures!";
                chromeScraperError = true;
            }
        }

        if (jsScraperError) {
            if (this.ErrorMessage.length() > 1)
                this.ErrorMessage += jsScraperThread.getErrorMessage();
            else
                this.ErrorMessage = jsScraperThread.getErrorMessage();
        }
    } // ScraperControl


    /**
     * A true error condition exists only when both the jsoup and the chrome scraper attempts
     * failed to accomplish the download.
     * @modified 11, June 2021
     * @return boolean true if error condition, false if scrape was successful.
     */
    public boolean isErrorCondition() {
        return (this.chromeScraperError && this.jsScraperError);
    }

    public String getErrorMessage() {
        return this.ErrorMessage;
    }

    public Document gethttpDoc() {
        return this.doc;
    }

    public boolean isChromeDownload() {
        return chromeDownload;
    }

    public String getpdfDoc() {
        return this.pdfdoc;
    }

    public String getPageTitle() {
        return this.pageTitle;
    }

    /**
     * Used to determine if the chromedriver downloaded a web resource file.
     * @return boolean true if a web resource file was successfully downloaded and saved.
     */
    public boolean isResourceFileDownloaded() {
        return this.resourceFileDownloaded;
    }

    /**
     * When a web resource file downloaded, this method is used to obtain the download path to the stored
     * file. Note, for some web links, the type of the content at the link is not known.  It is becomming
     * more common to provide a url path with the end source being served not being disclosed.
     * @since 11, June 2021
     * @return Path to stored downloaded resource file.
     */
    public Path getResourceFilePath() {
        return this.resourceFilePath;
    }
}
