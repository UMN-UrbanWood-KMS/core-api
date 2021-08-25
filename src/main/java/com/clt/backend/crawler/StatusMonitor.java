package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

import java.time.Instant;
import java.time.Duration;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

/**
 * Status monitoring of running crawler processes.
 * <p>
 *   This class is ran as a separate thread, with each crawler instance requiring a
 *   separate monitoring/status thread. It should be created by the crawler thread
 *   as soon as the crawler thread is started.
 * </p>
 * <p>
 *   This method could also be used a conduit to handle general process and error logging.
 * </p>
 * @author Ed Thomas
 * @since 19-January-2019
 * @version 0.5
 */

public class StatusMonitor extends Thread {

    /*
     * the mode and options below are duplicated from CLT_Spider. Ideally, these should be in a separate
     * "definitions" class to be proper.
     */

    // Crawler Operation Modes
    private static final int CRAWL        =  1;
    private static final int LINK_FILE    =  2;
    private static final int EXCEL_FILE   =  3;
    private static final int LOAD_URL     =  4;
    //public static final int UPDATE       =  5;
    private static final int CLEAN        =  6;
    private static final int STATS        =  7;
    private static final int UNKNOWN_MODE = 10;

    // Crawling options
    private static final int UNDEFINED          = 0;
    private static final int EXPIRED_MODE       = 1;
    private static final int UNEXPLORED_MODE    = 2;
    private static final int HIGH_YIELD_MODE    = 3;
    private static final int ERROR_CORRECT_MODE = 4;
    private static final int GOV_LINK_MODE      = 6;
    private static final int UPDATE_MODE        = 8;
    //public static final int UNKNOWN            = 5;

    private static final int MAX_LOG_SIZE = 2097152; // 2MB max log buffer size

    private int CrawlerMode;
    private int ProcessingOption;
    private int LinksExplored;
    private int UnexploredLinksFound;
    private int LinksUpdated;
    private int threadID;
    private String Path_to_Process;
    private Instant start;
    private Instant lastUpdated;
    private StringBuilder ErrorLog;
    private StringBuilder ProcessLog;


    public StatusMonitor(int mode, int option, int ID) {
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
    long getProcessingTime() {
        Duration runTime;

        Instant currentTimeStamp = Instant.now();

        runTime = Duration.between(start, currentTimeStamp);

        return runTime.toMinutes();
    } // getProcessingTime

    Instant getStart() {
        return start;
    }

    public int getCrawlerMode() {
        return CrawlerMode;
    }

    public int getProcessingOption() {
        return ProcessingOption;
    }

    void setCrawlerMode(int crawlerMode) {
        CrawlerMode = crawlerMode;
    }

    void setProcessingOption(int processingOption) {
        ProcessingOption = processingOption;
    }

    int getLinksExplored() {
        return LinksExplored;
    }

    int getLinksUpdated() {
        return LinksUpdated;
    }

    int getUnexploredLinksFound() {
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


    int getThreadID(){
        return this.threadID;
    }


    void incrementUpdatedLinkCount(int incr) {
        this.LinksUpdated += incr;
        lastUpdated = Instant.now();
    }


    void incrementUnexploredLinkDiscoveredCount(int incr) {
        System.out.println("Incremented unexplored link discovery count "+incr);
        this.ProcessLog.append("Incremented unexplored link discovery count "+incr);
        this.UnexploredLinksFound += incr;
        lastUpdated = Instant.now();
    }


    void incrementExploredLinkCount(int incr) {
        System.out.println("Incremented explored link discovery count "+incr);
        this.ProcessLog.append("Incremented explored link discovery count "+incr);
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
            case GOV_LINK_MODE:
                return ".gov Site Search";
            case UPDATE_MODE:
                return "High Yield Update";
                case
            case ERROR_CORRECT_MODE:
                return "Error Correct";
        }
        return "---";
    }

    String getErrorLog(){
        return this.ErrorLog.toString();
    }

    String getProcessLog(){
        return this.ProcessLog.toString();
    }

    String getErrorLogTail() {
        int start, end;

        end = this.ErrorLog.length();
        start = end - 1024;
        if (start < 0)
            start = 0;
        return this.ErrorLog.substring(start,end);
    }

    String getProcessLogTail() {
        int start, end;

        end = this.ProcessLog.length();
        start = end - 1024;
        if (start < 0)
            start = 0;
        return this.ProcessLog.substring(start,end);
    }

    void appendToErrorLog(String Message){
        int logLength;

        // echo thread messages to stdout
        System.out.println("Thread: "+this.threadID+" " + Message);

        this.ErrorLog.append(Message);
        logLength = this.ErrorLog.length();

        if (logLength > MAX_LOG_SIZE) {
            this.ErrorLog.replace(0, logLength - MAX_LOG_SIZE, ".\n.\n.\n");
        }
    } //appendToErrorLog;


    void appendToProcessLog(String Message){
        int logLength;

        System.out.println("Thread: "+this.threadID+" " + Message);

        this.ProcessLog.append(Message);
        logLength = this.ProcessLog.length();
        if (logLength > MAX_LOG_SIZE) {
            this.ProcessLog.replace(0, logLength - MAX_LOG_SIZE, ".\n.\n.\n");
        }
    } // appendToProcessLog


    String stringToHTML(String string) {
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

