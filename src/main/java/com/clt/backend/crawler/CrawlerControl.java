package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

import java.io.File;

/**
 * CrawlerControl sets and stores the configuration variables and settings that control various aspects
 * of the Crawler.
 *
 * @author  Ed Thomas
 * @version 1.0
 * @since   26-September-2018
 */



public class CrawlerControl {
    int MAX_TRAVERSE_DEPTH = 10;     // Note: link depth numbering starts at (top level) and ends
    // at MAX_TRAVERSE_DEPTH, ie: the lowest level. Root level
    // urls have a "0" level.

    private int DAYS_TO_LIVE = 90;   // Maximum number of days a web page link lives before it
    // must be updated.

    private int LINK_LIMIT = 1000;  // Limits the number of links traversed during web crawl. Set to
    // arbitrary high number to traverse a large number of links in
    // a for a production session. Or, to a low number for testing

    private int NO_KEYWORD_SEARCH_DEPTH = 5;// Limits the search depth of links which have no keywords
    // found to the number specified.  Intent is that this will
    // allow the spider to trawl more deeply on sites that
    // may have resources.

    private int MAX_KEYWORDS = 100; // maximum number of keywords found at a link before keyword
    // searching terminates


    // Crawler Operation Modes
    public static final int CRAWL        =  1;
    public static final int LINK_FILE    =  2;
    public static final int EXCEL_FILE   =  3;
    public static final int LOAD_URL     =  4;
    public static final int UPDATE       =  5;
    public static final int CLEAN        =  6;
    public static final int STATS        =  7;
    public static final int URL          =  8;
    public static final int UNKNOWN_MODE = 10;

    // Crawling options
    public static final int UNDEFINED          = 0;
    public static final int EXPIRED_MODE       = 1;
    public static final int UNEXPLORED_MODE    = 2;
    public static final int HIGH_YIELD_MODE    = 3;
    public static final int ERROR_CORRECT_MODE = 4;
    public static final int GOV_LINK_MODE      = 6;
    public static final int UPDATE_MODE        = 8;
    public static final int UNKNOWN            = 5;

    // link status
    public static final int STATUS_EXPLORED_F    =  0; // no product keywords found
    public static final int STATUS_EXPLORED_J    =  5; // Junk/exclusion keyword found
    public static final int STATUS_EXPLORED_A    = 10; // Urban wood and species keywords found
    public static final int STATUS_UNEXPLORED    = 30;
    public static final int STATUS_INCOMPLETE    = 35;
    public static final int STATUS_DISALLOWED    = 40;
    public static final int STATUS_NOT_FOUND     = 44;
    public static final int STATUS_WEB_ERROR     = 50;
    public static final int REDIRECTED_DUPLICATE = 60;

    // link failure management settings
    public static final int EXPIRED_LIVE_LINK = 888;
    public static final int MIN_STATUS_FAIL_CHECK_DAYS = 3;

    ErrorLogger logger;
    StatusMonitor monitor;
    mysqlConnect myconnection;
    HibernateDataInjector DataInjector;


    /**
     * CrawlerControl constructor. Initializes the control variables to default values.
     */
    public CrawlerControl() {
        this.logger = null;
        this.monitor = null;
        this.myconnection = null;
        this.DataInjector = null;
    } // CrawlerControl


    public CrawlerControl(StatusMonitor s) {
        this.logger = null;
        this.monitor = s;
        this.myconnection = null;
        this.DataInjector = null;
    }

    public CrawlerControl(mysqlConnect m){
        this.myconnection = m;
        this.logger = null;
        this.monitor = null;
        this.DataInjector = null;
    }

    public CrawlerControl(mysqlConnect m, StatusMonitor s){
        this.myconnection = m;
        this.logger = null;
        this.monitor = s;
        this.DataInjector = null;
    }

    void setDataInjector(HibernateDataInjector di) {
        this.DataInjector = di;
    }

     HibernateDataInjector getDataInjector() {
        return this.DataInjector;
    }

    void setMySQLConnect(mysqlConnect m) {
        this.myconnection = m;
    }

    void setErrorLogger(ErrorLogger e) {
        this.logger = e;
    }

    mysqlConnect getMySQLConnect() {
        return this.myconnection;
    }

    ErrorLogger getLogger() {
        return logger;
    }

    StatusMonitor getMonitor() {
        return monitor;
    }

    int getDAYS_TO_LIVE() {
        return DAYS_TO_LIVE;
    }

    int getLINK_LIMIT() {
        return LINK_LIMIT;
    }

    int getMAX_KEYWORDS() {
        return MAX_KEYWORDS;
    }

    int getMAX_TRAVERSE_DEPTH() {
        return MAX_TRAVERSE_DEPTH;
    }

    int getNO_KEYWORD_SEARCH_DEPTH() {
        return NO_KEYWORD_SEARCH_DEPTH;
    }

    void setDAYS_TO_LIVE(int DAYS_TO_LIVE) {
        this.DAYS_TO_LIVE = DAYS_TO_LIVE;
    }

    void setLINK_LIMIT(int LINK_LIMIT) {
        this.LINK_LIMIT = LINK_LIMIT;
    }

    void setMAX_KEYWORDS(int MAX_KEYWORDS) {
        this.MAX_KEYWORDS = MAX_KEYWORDS;
    }

    void setMAX_TRAVERSE_DEPTH(int MAX_TRAVERSE_DEPTH) {
        this.MAX_TRAVERSE_DEPTH = MAX_TRAVERSE_DEPTH;
    }

    void setNO_KEYWORD_SEARCH_DEPTH(int NO_KEYWORD_SEARCH_DEPTH) {
        this.NO_KEYWORD_SEARCH_DEPTH = NO_KEYWORD_SEARCH_DEPTH;
    }

    /**
     *
     */
    void CourtesyPause() {
        try {
            Thread.sleep(5000L);// courtesy pause before attempting download
        } catch(Exception e) {
            System.out.print("courtesy thread sleep exception thrown.\r\n");
        }
    } // CourtesyPause


    /**
     * Delete downloaded web resource file
     * @param path String path of file to be deleted
     * @return true if file deletion successful, false otherwise.
     */
    boolean removeResourceFile(String path) {
        try {
            File purgeFile = new File(path);

            if (purgeFile.delete())
                monitor.appendToProcessLog("Deleted: "+ purgeFile.getPath()+"\n");
            else
                monitor.appendToProcessLog("Deletion FAILED: "+ purgeFile.getPath()+"\n");

        } catch (Exception e) {
            e.printStackTrace();
            logger.WriteErrMsg(e, null, 0, "CrawlerControl::removeResourceFile (ERROR) Unable to delete temporary storage file at path:",
                    path, true);
        } // try/catch block
        return true;
    } // removeResourceFile

} // CrawlerControl
