/**
 * CrawlerStatus extends java.lang.Thread
 *
 * Note: This class will need to be run as a separate thread, with each crawler instance
 *       requiring a separate monitoring/status thread. It should be created by the crawler
 *       thread as soon as the crawler thread is started.
 *
 * This method could also be used a conduit to handle general process and error logging.
 *
 *
 * @author Ed Thomas
 * @since 19-January-2019
 * @version 0.5
 */
package com.clt.backend.crawler;

import java.time.Instant;
import java.time.Duration;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

public class CrawlerStatus extends Thread {

    /*
     * the mode and options below are duplicated from CLT_Spider. Ideally, these should be in a separate
     * "definitions" class to be proper.
     */

    // Crawler Operation Modes
    public static final int CRAWL        =  1;
    public static final int LINK_FILE    =  2;
    public static final int EXCEL_FILE   =  3;
    public static final int LOAD_URL     =  4;
    //public static final int UPDATE       =  5;
    public static final int CLEAN        =  6;
    public static final int STATS        =  7;
    public static final int UNKNOWN_MODE = 10;

    // Crawling options
    public static final int UNDEFINED          = 0;
    public static final int EXPIRED_MODE       = 1;
    public static final int UNEXPLORED_MODE    = 2;
    public static final int HIGH_YIELD_MODE    = 3;
    public static final int ERROR_CORRECT_MODE = 4;
    public static final int UPDATE_MODE        = 8;
    public static final int UNKNOWN            = 5;


    public static final int MAX_LOG_SIZE = 2097152; // 2MB max log buffer size


    int CrawlerMode;
    int ProcessingOption;
    int LinksExplored;
    int UnexploredLinksFound;
    int LinksUpdated;
    int threadID;
    String Path_to_Process;
    Instant start;
    Instant lastUpdated;

    StringBuilder ErrorLog;
    StringBuilder ProcessLog;


    public CrawlerStatus(int mode, int option, int ID) {
        this.CrawlerMode = mode;
        this.ProcessingOption = option;
        this.threadID = ID; // ID specifies the # of the thread and is used to tag log messages by the source thread
        this.LinksUpdated = 0;
        this.LinksExplored = 0;
        this.UnexploredLinksFound = 0;
        this.ErrorLog = new StringBuilder();
        this.ProcessLog = new StringBuilder();

        start = Instant.now(); // set a timestamp to indicate when the thread started processing
    }


     public CrawlerStatus() {
        this.CrawlerMode = UNKNOWN_MODE;
        this.ProcessingOption = UNKNOWN;
        this.threadID = 0;
        this.LinksUpdated = 0;
        this.LinksExplored = 0;
        this.UnexploredLinksFound = 0;

        this.ErrorLog = new StringBuilder();
        this.ProcessLog = new StringBuilder();

        start = Instant.now(); // set a timestamp to indicate when the thread started processing
    }


    public void setPath_to_Process(String path) {
        Path_to_Process = path;
    }

    public String getPath_to_Process() {
        return Path_to_Process;
    }



    /**
     * getProcessingTime
     *
     * @since 26-September-2016
     * @return long: Number of minutes the crawler thread has been running
     */
    public long getProcessingTime() {
        Duration runTime;

        Instant currentTimeStamp = Instant.now();

        runTime = Duration.between(start, currentTimeStamp);

        return runTime.toMinutes();
    } // getProcessingTime

    public Instant getStart() {
        return start;
    }

    public int getCrawlerMode() {
        return CrawlerMode;
    }

    public int getProcessingOption() {
        return ProcessingOption;
    }

    public void setCrawlerMode(int crawlerMode) {
        CrawlerMode = crawlerMode;
    }

    public void setProcessingOption(int processingOption) {
        ProcessingOption = processingOption;
    }

    public int getLinksExplored() {
        return LinksExplored;
    }

    public int getLinksUpdated() {
        return LinksUpdated;
    }

    public int getUnexploredLinksFound() {
        return UnexploredLinksFound;
    }


    void reportAliveStatus() {
        lastUpdated = Instant.now();
    }

    String getLastUpdateTime(){
        return lastUpdated.toString();
    }

    /*
     * returns time elapsed since last update in minutes
     */
    String getElapsedUpdateTime() {
        long elapsedTime; // time since crawler started

        elapsedTime = Duration.between(this.lastUpdated, Instant.now()).toMinutes();

        return String.valueOf(elapsedTime);
    }

     /*
     * returns time elapsed since crawler was started in minutes
     */
    String getElapsedRunTime() {
        long elapsedTime; // time since crawler started

        elapsedTime = Duration.between(this.start, Instant.now()).toMinutes();

        return String.valueOf(elapsedTime);
    }


    public int getThreadID(){
        return this.threadID;
    }


    void incrementUpdatedLinkCount(int incr) {
        this.LinksUpdated += incr;
        lastUpdated = Instant.now();
    }


    void incrementUnexploredLinkDiscoveredCount(int incr) {
        this.UnexploredLinksFound += incr;
        lastUpdated = Instant.now();
    }


    void incrementExploredLinkCount(int incr) {
        this.LinksExplored += incr;
        lastUpdated = Instant.now();
    }


    /**
     * statusReport generates a formatted report listing the runtime and numbers of links discovered
     * and crawled
     *
     * @return String formatted in html that details the current operating counts of the crawler thread
     */
    String statusReport() {
        StringBuilder report = new StringBuilder();
        long elapsedTime; // time since last status update in minutes

        elapsedTime = Duration.between(lastUpdated, Instant.now()).toMinutes();

        report.append("<h2>CLT-Crawler: Operating for ");
        report.append(getProcessingTime());
        report.append(" minutes.</h2><br>");

        report.append("<h3>Links Explored:");
        report.append(LinksExplored);
        report.append("</h3><br>");

        report.append("<h3>Links Updated:");
        report.append(LinksUpdated);
        report.append("</h3><br>");

        report.append("<h3>Unexplored Links Discovered:");
        report.append(UnexploredLinksFound);
        report.append("</h3><br>");

        report.append("</h3>The crawler status was updated ");
        report.append(elapsedTime);
        report.append(" minutes ago</h3><br>");

        return report.toString();
    }

    public String getCrawlModeDescription() {
        switch (this.CrawlerMode) {
            case CRAWL:
                return "Crawl";
            case LINK_FILE:
                return "Seed";
            case EXCEL_FILE:
                return "Excel";
            case LOAD_URL:
                return "URL Load";
            //case UPDATE:
            //    return "Update";
            case CLEAN:
                return "Clean";
            case STATS:
                return "Statistics";
            case UNKNOWN_MODE:
                return "Crawler Operating Mode Not Set!";
        }
        return "Undefined Mode";
    }

    public String getProcessingOptionDescription(){
        switch (this.ProcessingOption) {
            case UNDEFINED:
                return "---";
            case EXPIRED_MODE:
                return "Expire Search";
            case UNEXPLORED_MODE:
                return "General Purpose";
            case HIGH_YIELD_MODE:
                return "High Yield";
            case UPDATE_MODE:
                return "High Yield Update";
            case ERROR_CORRECT_MODE:
                return "Error Correct";
        }
        return "---";
    }

    public String getErrorLog(){
        return this.ErrorLog.toString();
    }

    public String getProcessLog(){
        return this.ProcessLog.toString();
    }

    public String getErrorLogTail() {
        int start, end;

        end = this.ErrorLog.length();
        start = end - 1024;
        if (start < 0)
            start = 0;
        return this.ErrorLog.substring(start,end);
    }

    public String getProcessLogTail() {
        int start, end;

        end = this.ProcessLog.length();
        start = end - 1024;
        if (start < 0)
            start = 0;
        return this.ProcessLog.substring(start,end);
    }

    public void appendToErrorLog(String Message){
        int logLength;

        System.out.println("Thread: "+this.threadID+" "+ Message);

        this.ErrorLog.append(Message);
        logLength = this.ErrorLog.length();

        if (logLength > MAX_LOG_SIZE) {
            this.ErrorLog.replace(0, logLength - MAX_LOG_SIZE, ".\n.\n.\n");
        }
    } //appendToErrorLog;


    public void appendToProcessLog(String Message){
        int logLength;

        //System.out.println("Thread: "+this.threadID+" "+ Message);

        this.ProcessLog.append(Message);
        logLength = this.ProcessLog.length();
        if (logLength > MAX_LOG_SIZE) {
            this.ProcessLog.replace(0, logLength - MAX_LOG_SIZE, ".\n.\n.\n");
        }
    } // appendToProcessLog


    public String stringToHTML(String string) {
        StringBuilder builder = new StringBuilder();
        boolean previousWasASpace = false;
        for (char c : string.toCharArray()) {
            if (c == ' ') {
                if (previousWasASpace) {
                    builder.append("&nbsp;");
                    previousWasASpace = false;
                    continue;
                }
                previousWasASpace = true;
            } else {
                previousWasASpace = false;
            }
            switch (c) {
                case '<':
                    builder.append("&lt;");
                    break;
                case '>':
                    builder.append("&gt;");
                    break;
                case '&':
                    builder.append("&amp;");
                    break;
                case '"':
                    builder.append("&quot;");
                    break;
                case '\n':
                    builder.append("<br>");
                    break;
                // We need Tab support here, because we print StackTraces as HTML
                case '\t':
                    builder.append("&nbsp; &nbsp; &nbsp;");
                    break;
                default:
                    builder.append(c);

            }
        }
        String converted = builder.toString();
        String str = "(?i)\\b((?:https?://|www\\d{0,3}[.]|[a-z0-9.\\-]+[.][a-z]{2,4}/)(?:[^\\s()<>]+|\\(([^\\s()<>]+|(\\([^\\s()<>]+\\)))*\\))+(?:\\(([^\\s()<>]+|(\\([^\\s()<>]+\\)))*\\)|[^\\s`!()\\[\\]{};:\'\".,<>?«»“”‘’]))";
        Pattern patt = Pattern.compile(str);
        Matcher matcher = patt.matcher(converted);
        converted = matcher.replaceAll("<a href="+"\\"+"\"$1"+"\\"+"\">$1</a>");
        return converted;
    } // stringToHtml

}
