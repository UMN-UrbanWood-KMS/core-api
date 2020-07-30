/**
 * CrawlerControl sets and stores the configuration variables and settings that control various aspects
 * of the CLT Crawler.
 *
 * @author  Ed Thomas
 * @version 0.5
 * @since   26-September-2018
 */

package com.clt.backend.crawler;

import java.io.File;

public class CrawlerControl {
    int MAX_TRAVERSE_DEPTH = 10;    // Note: link depth numbering starts at (top level) and ends
                                    // at MAX_TRAVERSE_DEPTH, ie: the lowest level. Root level
                                    // urls have a "0" level.

    int DAYS_TO_LIVE = 30;          // Maximum number of days a web page link lives before it
                                    // must be updated.

    int LINK_LIMIT = 500000;        // Limits the number of links traversed during web crawl. Set to
                                    // arbitrary high number to traverse a large number of links in
                                    // a for a production session. Or, to a low number for testing

    int NO_KEYWORD_SEARCH_DEPTH = 5;// Limits the search depth of links which have no keywords
                                    // found to the number specified.  Intent is that this will
                                    // allow the spider to trawl more deeply on sites that
                                    // may have resources.

    int MAX_KEYWORDS = 100;         // maximum number of keywords found at a link before keyword
                                    // searching terminates

    /**
     * CrawlerControl constructor. Initializes the control variables to default values.
     */
    public CrawlerControl() {
        this.MAX_TRAVERSE_DEPTH = 10;
        this.DAYS_TO_LIVE = 30;
        this.LINK_LIMIT = 500000;
        this.NO_KEYWORD_SEARCH_DEPTH = 5;
        this.MAX_KEYWORDS = 100;
    } // CrawlerControl


    public int getDAYS_TO_LIVE() {
        return DAYS_TO_LIVE;
    }

    public int getLINK_LIMIT() {
        return LINK_LIMIT;
    }

    public int getMAX_KEYWORDS() {
        return MAX_KEYWORDS;
    }

    public int getMAX_TRAVERSE_DEPTH() {
        return MAX_TRAVERSE_DEPTH;
    }

    public int getNO_KEYWORD_SEARCH_DEPTH() {
        return NO_KEYWORD_SEARCH_DEPTH;
    }

    public void setDAYS_TO_LIVE(int DAYS_TO_LIVE) {
        this.DAYS_TO_LIVE = DAYS_TO_LIVE;
    }

    public void setLINK_LIMIT(int LINK_LIMIT) {
        this.LINK_LIMIT = LINK_LIMIT;
    }

    public void setMAX_KEYWORDS(int MAX_KEYWORDS) {
        this.MAX_KEYWORDS = MAX_KEYWORDS;
    }

    public void setMAX_TRAVERSE_DEPTH(int MAX_TRAVERSE_DEPTH) {
        this.MAX_TRAVERSE_DEPTH = MAX_TRAVERSE_DEPTH;
    }

    public void setNO_KEYWORD_SEARCH_DEPTH(int NO_KEYWORD_SEARCH_DEPTH) {
        this.NO_KEYWORD_SEARCH_DEPTH = NO_KEYWORD_SEARCH_DEPTH;
    }

    /**
     * Delete downloaded web resource file
     * @param path String path of file to be deleted
     * @return true if file deletion successful, false otherwise.
     */
    boolean removeResourceFile(String path) {
        try {
            File purgeFile = new File(path);

            if (purgeFile.delete())
               System.out.println("Deleted: "+ purgeFile.getPath()+"\n");
            else
               System.out.println("Deletion FAILED: "+ purgeFile.getPath()+"\n");

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("ResourceInterceptor (ERROR) Unable to delete temporary storage file at path:" +
                    path);
        } // try/catch block
        return true;
    } // removeResourceFile
} // CrawlerControl
