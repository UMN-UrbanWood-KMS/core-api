package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 * Spider: the main controller class for the crawler processes that seed and crawl
 *  the web for web for information related to urban wood.
 * <p>
 * Note, references to the dataInjector have been commented out in this source code.
 * The dataInjector class is used to update the running springboot framework with
 * new data as it is found.  Assume that Springboot will be used as the layer
 * between react/javascript and mysql, but it is not certain at project start.
 * </p><p>
 * Also commented out are uses of the CLTFilteredClassifier & BinaryFilteredClassifier
 * Code Last Modified: 31-October-2019
 * </p>
 * @// TODO: 10/31/19 in processURL, the type of link, the information category, and the extraction of the links
 * @// TODO: 10/31/19 synopsis, title, and author list is not currently being performed.
 * @class Spider
 * @author Ed Thomas
 * @version 1.5, 31-August-2021
 *
 */

//import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.apache.tika.parser.html.HtmlParser;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

//import org.xml.sax.SAXException;
import com.clt.backend.ClassifyService.ClassifyService;
import com.clt.backend.ClassifyService.Predict.Prediction;
import com.clt.backend.ClassifyService.Predict.Response;
import com.clt.backend.ClassifyService.Util;

import java.io.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;

import java.net.URL;
import java.net.HttpURLConnection;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.clt.restlayer.dao.KnowledgeBase_Repository;
import com.clt.restlayer.model.KnowledgeBase;
//import org.springframework.beans.factory.annotation.Autowired;

//import javax.swing.text.Document;

public class Spider extends Thread {
    private mysqlConnect dBase;
    private Connection connection;
    private ErrorLogger ErrorLog = null;
    private DB_Interface crawlerDB = null;
    private StatusMonitor statusMonitor;
    private int runMode, crawlOption, threadID;
    private String Path; //path to file or URL to be processed and loaded
    private  HibernateDataInjector dataInjector;


    //private static final int STATUS_EXPLORED_F   =  0; // no product keywords found
    //private static final int STATUS_EXPLORED_J   =  5; // Junk/exclusion keyword found
    private static final int STATUS_EXPLORED_A   = 10; // CLT Product/species keywords found
    private static final int STATUS_UNEXPLORED   = 30;
    //private static final int STATUS_INCOMPLETE   = 35;
    //private static final int STATUS_DISALLOWED   = 40;
    //private static final int STATUS_NOT_FOUND    = 44;
    private static final int STATUS_WEB_ERROR    = 50;

    private FileWriter write;
    private PrintWriter excelOutput;
    private spiderData spiderLib;
    private CrawlerControl control;


    public Spider(int mode, int option, String path, HibernateDataInjector di) {
        control = new CrawlerControl();
        control.setLINK_LIMIT(10000);
        control.setDataInjector(di);

        this.runMode = mode;
        this.crawlOption = option;
        this.Path = path;
        this.statusMonitor = null;
        this.dataInjector = di;
        this.threadID = 999;
    }

    /**
     * Depending on operating mode, Path can be one of the following
     *      1) Path to an html file to be loaded for seeding/link initialization
     *      2) Path to an excel file containing links and data to be loaded
     *      3) A URL to be explored and loaded immediately.
     *
     * @param mode int specifying the processing mode, defined in CrawlerControl
     * @param option int specifying the optional setting for the processing mode, defined in CrawlerControl
     * @param path String, used to either specify a URL, an excel file, or a file of seed links to be processed.
     * @param monitorThread pointer to the StatusMonitor thread used to monitor the health of each crawler thread.
     */
    public Spider(int mode, int option, String path, StatusMonitor monitorThread, HibernateDataInjector di) {
        this.statusMonitor = monitorThread;
        this.statusMonitor.setCrawlerMode(mode);
        this.statusMonitor.setProcessingOption(option);
        this.statusMonitor.reportAliveStatus();

        this.control = new CrawlerControl(monitorThread);
        this.control.setLINK_LIMIT(10000);
        this.control.setDataInjector(di);

        this.statusMonitor.reportAliveStatus();
        this.runMode = mode;
        this.crawlOption = option;
        this.Path = path;
        this.dataInjector = di;
        this.threadID = monitorThread.getThreadID();
    }

    /**
     * getControl: provides access to the controller class used to specify run time options and limits.
     *
     * @return instance of controller setting for a crawler instantiation.
     */
    public CrawlerControl getControl() {
        return control;
    }


    @Override
    public void run() {

        System.out.println("RUN method");

        switch(this.runMode) {
            case CrawlerControl.CRAWL:
                crawlInformationLinks(this.crawlOption);
                break;
            case CrawlerControl.LINK_FILE:
                fileExplore(this.Path);
                break;
            case CrawlerControl.EXCEL_FILE:
                crawlExcel(this.Path);
                break;
            case CrawlerControl.LOAD_URL:
                addLink(this.Path);
                break;
        /*
            case CrawlerStatus.UPDATE:
                Update_CrawlerDB updateDB = new Update_CrawlerDB(this.dataInjector, statusMonitor);
                updateDB.RemoveUNCrawledDuplicates();
                updateDB.finish();
                break;
            case CrawlerStatus.CLEAN:
                Clean_CrawlerDB RoomService = new Clean_CrawlerDB(this.dataInjector, statusMonitor);
                RoomService.RemoveInvalidResourceLinks();
                RoomService.URL_Exclude_Search();
                RoomService.keyword_subURL_Exclude_Search();
                RoomService.finish();
                break;
            case CrawlerStatus.STATS:
                DB_Stats stats = new DB_Stats();
                break;
        */
            default:
        }
        this.stop();
    } // run



    /**
     * method allows an admin supplied URL to be directly passed to the crawler and processed immediately.
     *
     * @since version 1.0, Modified 16-October-2019
     * @param URL_Path string containing url to be processed
     */
    private void addLink(String URL_Path) {
        int addedLinks;

        dBase = new mysqlConnect();
        dBase.dbConnect();
        this.control.setErrorLogger(StartErrorLog());
        this.control.setMySQLConnect(dBase);
        spiderLib = new spiderData(control);
        crawlerDB = new DB_Interface(control);

        System.out.println("addLink:: Processing URL " + URL_Path);

        crawlerURL url = new crawlerURL(URL_Path, spiderLib, control);
        //System.out.println("addLink:: "+url.getURL());

        UW_Knowledgebase link = new UW_Knowledgebase(url, control, spiderLib);
        //System.out.println("addLink:: link: " + link.getURL().getURL());
        //System.out.println("addLink:: link: " + link.getLinkID());

        if (!link.isDuplicateLink()) {  // link doesn't exist in the database
            link.getNewLinkID();
            link.setSeededLink(true);
            addedLinks = processURL(link, null, true);
            this.statusMonitor.incrementExploredLinkCount(1);
            this.statusMonitor.incrementUnexploredLinkDiscoveredCount(addedLinks - 1);
            System.out.print("Specified URL processed. Additional Links found: " + addedLinks + "\r\n");
        } else { // link exists in the database
            link.findLinkID(); // load the linkID associated with the URL
            link.load();
            System.out.println("addLink:: Link exist! Loading existing information");
            System.out.println("addLink:: link: " + link.getURL().getURL());
            System.out.println("addLink:: link: " + link.getLinkID());
            System.out.print("addlink:: Link was previously explored on " + link.getLastExplored()  + "\r\n");
            System.out.print("addlink:: Re-processing link due to admin request\r\n");

            addedLinks = processURL(link, null, true);
            this.statusMonitor.incrementExploredLinkCount(1);
            this.statusMonitor.incrementUnexploredLinkDiscoveredCount(addedLinks - 1);
            System.out.print("Specified URL processed. Additional Links found: " + addedLinks + "\r\n");
        } // duplicate

        dBase.dbClose();
    } //addLink
    

    /**
     * Interface method that facilitates the loading of an excel .XLS or .CSV file into the crawler.  The links and
     * information contained in the file are loaded immediately into the database.  Any information present in the
     * excel file is given preference over any information that the crawler determines from an examination of the
     * content at the URL.
     * @since version 1.0, Modified 16-October-2019
     * @param filePath absolute path to an excel or csv file containing an URL and associated information that
     *                 the administrator wants to load into the database.
     */
    private void crawlExcel(String filePath) {
        int addedLinks;
        boolean fatalError = false;
        String excelURL;

        dBase = new mysqlConnect();
        dBase.dbConnect();
        control.setErrorLogger(StartErrorLog());
        control.setMySQLConnect(dBase);
        crawlerDB = new DB_Interface(control);
        spiderLib= new spiderData(control);

        try {
            write = new FileWriter("Excel-Upload-Output.txt" , false);
            excelOutput = new PrintWriter( write );

            printToExcelLog("CLT Crawler Excel Upload Started\r\n");
            printToExcelLog("upload file: "+filePath+"\r\n");
        } catch (IOException E) {
            System.out.print("IO Exception thrown on Excel upload log!\r\n");
        }

        ExcelImport excelData = new ExcelImport(filePath, ErrorLog);

        while(excelData.next() && !fatalError){
            excelURL = excelData.getLinkURL();

            if (excelURL != null) {
                crawlerURL url = new crawlerURL(excelURL, spiderLib, control);
                UW_Knowledgebase link = new UW_Knowledgebase(url, control, spiderLib);
                link.setSeededLink(true);

                /*
                 * If the link is a duplicate link, then we want to load the link's stored information
                 * and overlay the admin's supplied information from the excel file onto the existing
                 * data. This is performed by the DataArbitration method in UW_Knowledgebase.
                 */
                if (link.isDuplicateLink()) {
                    link.findLinkID();
                    link.load();
                } else {
                    link.getNewLinkID();
                }
                excelData.printRow(excelOutput);
                excelData.printRow();
                addedLinks = processURL(link, excelData, true);

                if (addedLinks >= 1) {
                    printToExcelLog("| Record successfully added to CLT Database\r\n");
                    this.statusMonitor.incrementExploredLinkCount(1);
                    if (addedLinks > 1) {
                        this.statusMonitor.incrementUnexploredLinkDiscoveredCount(addedLinks - 1);
                        printToExcelLog("| " + (addedLinks - 1) + " additional link(s) found and added to the Database\r\n\r\n");
                    }
                } else {
                    printToExcelLog("Errors prevented addition of record to CLT Database\r\n");
                    this.statusMonitor.reportAliveStatus();
                }

                printToExcelLog("\r\n");
                control.CourtesyPause();
                excelOutput.flush();
            } else {
                fatalError = true;
                printToExcelLog("Fatal Error: Null or emptly link encountered in excel file uploaded to server!\r\n");
                this.statusMonitor.appendToErrorLog("Fatal Error: Null or emptly link encountered in excel file uploaded to server!");
            }
        } // while;

        excelData.finish();
        excelOutput.close();
    } // crawlExcel


    /**
     * Reads the data seeding information from an initialization html file. Each URL is passed to processURL
     * where it reads the web page, searches for keywords and stores links for future examination by the spider.
     * Note: While this isn't a true search engine approach, it gives the database a set of high-yield links
     * that can be explored to rapidly build the database.  Once we get database initialized, we will want
     * to pursue a more tradition web crawl approach.
     * @since Version 1. Modified 16-October-2019
     * @param Path String contain an absolute file path to an html file containing a set of links.
     */
    private void fileExplore(String Path) {
        Document doc=null;
        int linkCount=0, addedLinks;
        Elements urls;

        System.out.print("Exploring Local file: "+ Path+"\r\n");

        dBase = new mysqlConnect();
        dBase.dbConnect();
        control.setMySQLConnect(dBase);
        control.setErrorLogger(StartErrorLog());
        spiderLib = new spiderData(control);
        crawlerDB = new DB_Interface(control);

        try {
            File in = new File(Path);
            doc = Jsoup.parse(in, null);
        } catch (Exception e) {
            System.out.print("ERROR Unable to open and read URL seed file!\r\n");
            System.out.print("General Exception: " + e.getMessage()+"\r\n");

            ErrorLog.WriteErrMsg(e, "N/A", 0, "FileExplore (ERROR) Exception encountered opening and reading",
                    "URL seed file: "+Path, true);
        }

        if (doc != null) {
            try {
                urls = doc.select("a[href]");

                System.out.print("\nLinks to Scan: ("+urls.size()+")\r\n");
                for (Element url : urls) {  // loop through each link in the file.
                    crawlerURL linkURL = new crawlerURL(url.attr("abs:href"), spiderLib, control);
                    UW_Knowledgebase link = new UW_Knowledgebase(linkURL, control, spiderLib);


                    System.out.println("Scanning: "+linkURL.getURL());
                    if (!linkURL.isMalformed() &&
                            !linkURL.isMailTo() &&
                            !linkURL.isInvalidResource() &&
                            !linkURL.isExcludedSite() &&
                            !linkURL.isExcludedURL()) {

                        link.getURL().updateRedirection();
                        link.getURL().standardizeURL();

                        if (!link.isDuplicateLink()) {
                            link.setURL(linkURL);
                            link.setSeededLink(true);
                            link.setLevel(1);  // level for all new links is 1

                            if (!linkURL.isMalformed() &&
                                    !linkURL.isMailTo() &&
                                    !linkURL.isInvalidResource() &&
                                    !linkURL.isExcludedSite() &&
                                    !linkURL.isExcludedURL()) {
                                link.getNewLinkID();
                                addedLinks = processURL(link, null, false);

                                System.out.print(addedLinks + " additional links found.\r\n");
                                linkCount++;

                                if (addedLinks >= 1) {
                                    this.statusMonitor.incrementExploredLinkCount(1);
                                    if (addedLinks > 1)
                                        this.statusMonitor.incrementUnexploredLinkDiscoveredCount(addedLinks - 1);
                                }
                            }
                        }
                    }
                    this.statusMonitor.reportAliveStatus();
                } // links loop

            } catch (NullPointerException npe) {
                System.out.print("doc body read error"+"\r\n");
                System.out.print(npe.getMessage());
                npe.printStackTrace();
            } catch (Exception e) {
                System.out.print("Generic Exception encountered while processing Seeding links.");
                System.out.print(e.getMessage());
                e.printStackTrace();
            }

            System.out.print("CLT Database seeded with "+linkCount+" unique links from file!\r\n");
        } // doc !null

        dBase.dbClose();
    } // fileExplore



    /**
     * Searches the database of existing links and locates links that need to be crawled and processed
     * based on the operation mode specified.  Two most commonly used modes HIGH_YIELD_MODE and
     * UNEXPLORED_MODE.The mode variables are defined in the CrawlerControl class.
     * @since version 1, modified 16-October-2-2019
     * @param mode integer specifying operation mode. Valid options are: UPDATE_MODE, UNEXPLORED_MODE,
     * EXPIRED_MODE, and HIGH_YIELD_MODE
     */
    private void crawlInformationLinks(int mode) {
        int linkID,  count, queryCount=0, addedLinks;
        int updateDB_Counter;
        Statement st = null;
        PreparedStatement pt;
        ResultSet rs = null;
        String prevRootURL;
        crawlerURL url;

        String UnexploredQuery = "select linkID, linkURL, level from KnowledgeBase " +
                "where status = 30 and mainURL not like \"%.gov\" and mainURL not like \"%.us\"" + // added gov site exclusion
                " ORDER BY RAND() LIMIT ?";

        String ExpiredQuery = "select linkID, linkURL, level from KnowledgeBase " +
                "where to_days(now())- to_days(discovered) > 30 ORDER BY RAND() LIMIT ?";

        String HighYieldQuery = "select linkID, linkURL, level from KnowledgeBase "+
                "where status = 30 and mainURL in "+
                "(select mainURL from KnowledgeBase where goLive is true) "+
                " and mainURL not like \"%.gov\" and mainURL not like \"%.us\" " + // added gov site exclusion
                " ORDER BY RAND() LIMIT ?";

        String GovSiteQuery = "select linkID, linkURL, level from KnowledgeBase "+
                "where status = 30 and (mainurl like \"%.us\" or mainurl like \"%.gov\")" +
                " ORDER BY RAND() LIMIT ? ";

        String UpdateQuery = "select linkID, linkURL, level from KnowledgeBase " +
                "where to_days(now())- to_days(discovered) > 30  and " +
                "isRelevant is true ORDER BY RAND() LIMIT ?";

        String ErrorCorrectQuery = "select linkID, linkURL, level from KnowledgeBase " +
                "where status = 50 ORDER BY RAND() LIMIT ?";

        String ErrorCorrectCountQuery = "select count(*) from KnowledgeBase " +
                "where status = 50";

        String UnexploredCountQuery = "select count(*) from KnowledgeBase where status = 30" +
                " and mainURL not like \"%.gov\" and mainURL not like \"%.us\""; // added gov site exclusion

        String ExpiredCountQuery = "select count(*) from KnowledgeBase " +
                "where to_days(now()) - to_days(discovered) > 30";

        String HighYieldCountQuery = "select count(linkID) from KnowledgeBase "+
                "where status = 30 and mainURL in "+
                "(select mainURL from KnowledgeBase where golive is true)" +
                " and mainURL not like \"%.gov\" and mainURL not like \"%.us\" "; // added gov site exclusion


        String GovSiteCountQuery = "Select count(linkID) from KnowledgeBase "+
                "where status = 30 and (mainurl like \"%.us\" or mainurl like \"%.gov\")";

        String UpdateQueryCount = "select count(linkID) from KnowledgeBase " +
                "where to_days(now())- to_days(discovered) > 30  and " +
                "isRelevant is true";

        dBase = new mysqlConnect();
        dBase.dbConnect();
        Connection connection = dBase.getConnection();
        control.setErrorLogger(StartErrorLog());
        control.setMySQLConnect(dBase);
        spiderLib = new spiderData(control);
        crawlerDB = new DB_Interface(control);

        System.out.println("crawlInformationLinks!");

        try {
            switch (mode) {
                case CrawlerControl.UPDATE_MODE:
                    st = connection.createStatement();
                    rs = st.executeQuery(UpdateQueryCount);
                    rs.next();
                    queryCount = rs.getInt(1);
                    st.close();

                    if (queryCount > 0) {
                        pt = connection.prepareStatement(UpdateQuery);
                        pt.setInt (1, control.getLINK_LIMIT());
                        rs = pt.executeQuery();
                    }// queryCount > 0
                    break;
                case CrawlerControl.UNEXPLORED_MODE:
                    st = connection.createStatement();
                    rs = st.executeQuery(UnexploredCountQuery);
                    rs.next();
                    queryCount = rs.getInt(1);
                    st.close();

                    if (queryCount > 0) {
                        pt = connection.prepareStatement(UnexploredQuery);
                        pt.setInt (1, control.getLINK_LIMIT());
                        rs = pt.executeQuery();
                    } // queryCount > 0
                    break;
                case CrawlerControl.EXPIRED_MODE:
                    st = connection.createStatement();
                    rs = st.executeQuery(ExpiredCountQuery);
                    rs.next();
                    queryCount = rs.getInt(1);
                    st.close();

                    if (queryCount > 0) {
                        pt = connection.prepareStatement(ExpiredQuery);
                        pt.setInt (1, control.getLINK_LIMIT());
                        rs = pt.executeQuery();
                    } // queryCount > 0
                    break;
                case  CrawlerControl.HIGH_YIELD_MODE:
                    st = connection.createStatement();
                    rs = st.executeQuery(HighYieldCountQuery);
                    rs.next();
                    queryCount = rs.getInt(1);
                    st.close();

                    if (queryCount > 0) {
                        pt = connection.prepareStatement(HighYieldQuery);
                        pt.setInt (1, control.getLINK_LIMIT());
                        rs = pt.executeQuery();
                    } // queryCount > 0
                    break;
                case CrawlerControl.GOV_LINK_MODE:
                    st = connection.createStatement();
                    rs = st.executeQuery(GovSiteCountQuery);
                    rs.next();
                    queryCount = rs.getInt(1);
                    st.close();

                    if (queryCount > 0) {
                        pt = connection.prepareStatement(GovSiteQuery);
                        pt.setInt (1, control.getLINK_LIMIT());
                        rs = pt.executeQuery();
                    } // queryCount > 0
                    break;
                case CrawlerControl.ERROR_CORRECT_MODE:
                    st = connection.createStatement();
                    rs = st.executeQuery(ErrorCorrectCountQuery);
                    rs.next();
                    queryCount = rs.getInt(1);
                    st.close();

                    if (queryCount > 0) {
                        pt = connection.prepareStatement(ErrorCorrectQuery);
                        pt.setInt (1, control.getLINK_LIMIT());
                        rs = pt.executeQuery();
                    } // queryCount > 0
                    break;
                default:
                    //System.out.println("---------Unrecognized Crawler Mode!!!-----------");
                    this.statusMonitor.appendToErrorLog("---------Unrecognized Crawler Mode!!!-----------");
            } // database exploration mode

            System.out.println("Number of links in database to crawl: " + queryCount+"\n");

            this.statusMonitor.appendToProcessLog("Number of links in database to crawl: " + queryCount+"\n");
            this.statusMonitor.appendToProcessLog("Maximum number of links this crawl: " + control.getLINK_LIMIT()+"\n");

            if (queryCount > 0) {
                count = 0;

                prevRootURL = " ";

                updateDB_Counter = 0;
                while (rs.next() && count < control.getLINK_LIMIT()) { // iterate through the java resultset
                    try {
                        linkID = rs.getInt("linkID");
                        this.statusMonitor.appendToProcessLog("processing: "+linkID+"\n");

                        UW_Knowledgebase link = new UW_Knowledgebase(linkID, control, spiderLib);
                        if (link.load()) { // link loaded successfully
                            url = link.getURL();

                            if (prevRootURL.compareTo(url.getRootURL()) == 0)
                                control.CourtesyPause();
                            prevRootURL = url.getRootURL();

                            addedLinks = processURL(link, null, false);

                            if (addedLinks >= 1) {
                                this.statusMonitor.appendToProcessLog(addedLinks + " Links added\n");
                                this.statusMonitor.incrementExploredLinkCount(1);
                                if (addedLinks > 1)
                                    this.statusMonitor.incrementUnexploredLinkDiscoveredCount(addedLinks - 1);
                            } else {
                                prevRootURL = " ";
                                this.statusMonitor.incrementExploredLinkCount(1);
                                this.statusMonitor.reportAliveStatus();
                            }

                            System.gc(); // Hint to the VM to run garbage collection
                            count++;

                            updateDB_Counter++;
                            if (updateDB_Counter >= 100) {
                                spiderLib.updateLibary(statusMonitor);
                                updateDB_Counter = 0;
                            }
                        }
                    } catch (Exception e) {
                        System.out.println("Thread# "+this.threadID+" Exception trapped during processing. Continuing\n");
                        System.out.println("Thread# "+this.threadID+" "+e.getMessage());
                        e.printStackTrace();
                        spiderLib.updateLibary(statusMonitor);
                        prevRootURL = " ";
                    }
                } // rs.next()
                st.close();
            } else {
                if (mode == CrawlerControl.UNEXPLORED_MODE)
                    System.out.print("No unexplored links exist in database!+\r\n");
                else
                    System.out.print("No expired links exist in database!");

                System.out.print("Please ensure system is working correctly. This condition\r\n");
                System.out.print("should rarely, if ever, exist.\r\n");
                System.out.print("Database update crawl halting!\r\n");
            } // query returned results?
        } catch (Exception e) {
            System.out.print("ERROR during crawl Database unexplored URL query!"+"\r\n");
            System.out.print("General Exception: " + e.getMessage()+"\r\n");


            e.printStackTrace(System.out);

            ErrorLog.WriteErrMsg(e, "N/A", 0, "CrawlInformationLinks (ERROR) Exception encountered during mysql query for",
                    "links to explore / update!", true);
        }

        dBase.dbClose();
    } // crawlInformationLinks



    /**
     *  Crawls the the UW_Knowledgebase link specified in the parameter list and stores all
     *  keyword and sub-url links.
     *
     * @since  Version 1, modified: 24-November-2020
     * @param link UW_Knowledgebase link to be explored.
     * @param excelData optional excel data element containg admin supplied data to supplant the crawled link data.
     * @param adminOveride Indicated if this link is being directly supplied by the admin for addition to the database.
     *
     * @// TODO: 10/31/19 Incorporate text extraction call/methods to extract synopsis of the link.
     */
    private int processURL(UW_Knowledgebase link, ExcelImport excelData, boolean adminOveride)
    {
        int matchKeywordCount=0, linkCount=0;
        Document doc;
        String linkTitle = "";
        String category="undetermined", bodyText="", synopsis="";
        Elements doclinks = null;
        List<String> pdfLinks = null;
        FindKeywords finder;
        FindExclusionKeywords excluder;
        boolean junkLink = false, cannedSearch = false;
        //ObjectMapper mapper = new ObjectMapper();

        if (excelData !=null)
            adminOveride = true;

        this.statusMonitor.appendToProcessLog("Processing: " + link.getURL().getURL()+"  linkID="+link.getLinkID()+"\n");

        if (link.getURL().isMailTo() ||
                link.getURL().getURL() == null ||
                link.getURL().isCaptcha() ||
                link.getURL().isInvalidResource() ||
                link.getURL().isMalformed() ||
                link.getURL().isExcludedSite() ||
                link.getURL().isExcludedURL()) {
            this.statusMonitor.appendToProcessLog("Deleting malformed, excluded, or invalid link!\n");
            if (excelData != null) {
                printToExcelLog("Malformed or admin excluded URL/Site link specified.\n");
                printToExcelLog("Link not processed to maintain database integrity.\n");
            }

            if (!adminOveride) {
                if (link.getLinkID() > 0)
                    link.delete();

                return -1;
            }
        } // invalid or excluded URL

        /*
         * see if the link's information is still up to date.  if so, halt processing of the link.
         */
        if (!adminOveride || excelData != null) {
            if (link.isExpired())
                return 0;
        }

        //link.getURL().updateRedirection();
        //link.getURL().standardizeURL();

        if (link.getURL().accessErrorEncountered()) {
            if (excelData != null) {
                printToExcelLog("| Server ACCESS Error encountered when crawling specified link!\r\n");

                // Crawl of excel link failed, add generic keywords to xref entry in database
                link.getKeywords().addKeyword(100); // URBAN FOREST
                link.getKeywords().addKeyword(104); // COMMUNITY FORESTRY
                link.getKeywords().addKeyword(200); // BENEFITS
                link.getKeywords().addKeyword(9099); // Hardwood
                link.getKeywords().addKeyword(9199); // Softwood
                link.getKeywords().setExtendedMatch();
                link.buildKeywordList();
                link.DataArbitration(excelData, null); // infomap is null because of access error
                link.setStatus(STATUS_EXPLORED_A);
                link.setDiscovered();
                link.updateLastExplored();
                link.save(true);
                System.out.println("Back from save 721");
                return 0;
            } else {
                this.statusMonitor.appendToProcessLog("Error encountered when accessing URL!\r\n");
                link.setStatus(STATUS_WEB_ERROR);
                link.setDiscovered();
                link.updateLastExplored();
                link.save();
                System.out.println("Back from save 729");
                return 0;
            }
        } // accessError

        if (link.getURL().isNotLocatable()) {
            /*
             * link is 404, so delete the link.
             */
            this.statusMonitor.appendToProcessLog("Network Error link not locatable/n");

            if (link.getLinkID() > -1)
                link.updateFailureStatus();

            // if excel or admin overide, need to notify user that the URL was invalid
            if (excelData != null) {
                printToExcelLog("The URL: "+ link.getURL().getURL() + "is not valid");
                printToExcelLog("Either the link URL is incorrect, or the server name is invalid!");
                printToExcelLog("Link not stored to preserve database integrity!");
            }

            if (adminOveride) {
                this.statusMonitor.appendToProcessLog("The URL: "+ link.getURL().getURL() + "is not valid/n");
                this.statusMonitor.appendToProcessLog("Either the link URL is incorrect, or the server name is invalid!/n");
                this.statusMonitor.appendToProcessLog("Link not stored to preserve database integrity!/n");
            }
            return 0;
        } // url not locatable (404 error)

        this.statusMonitor.appendToProcessLog("rootURL: " + link.getURL().getRootURL()+"\n");
        this.statusMonitor.appendToProcessLog("mainURL: " + link.getURL().getMainURL()+"\n");


        Robots botCheck = new Robots(link.getURL().getRootURL(), this.spiderLib,  this.control);
        //botCheck.printDisallows();

        // see if rootURL probe is allowed.  If so, add it to queue.
        if (!botCheck.isOffLimits(link.getURL().getRootURL())) {
            crawlerURL rootURL = new crawlerURL(link.getURL().getRootURL(), this.spiderLib, this.control);

            if (!rootURL.getURL().equals(link.getURL().getURL())) { // make sure rootlink is not the same as the link being processed,
                UW_Knowledgebase rootLink = new UW_Knowledgebase(rootURL, this.control, this.spiderLib);
                if (!rootLink.isDuplicateLink()) {
                    rootLink.setDiscovered();
                    rootLink.setStatus(STATUS_UNEXPLORED);
                    rootLink.setLevel(1); // set level to 1 for root link
                    rootLink.getNewLinkID();
                    rootLink.save();
                    System.out.println("Back from save 777");
                    if (link.getLinkID() > 1 && rootLink.getLinkID() > 1)  // both links have valid ID's
                        crawlerDB.storeReferrerLink(link.getURL().getMainURL(), rootLink.getLinkID());
                }
            }
        } // rootURL okay to probe


        if (excelData == null) {
            if (botCheck.isOffLimits(link.getURL().getURL())) { // not permitted to crawl this URL
                System.out.println("Link listed as off limits in robots.txt!");
                return 0;
            }
        }

        /*
         * Intercept links to web documents, download and index them to the link
         * in the database. if the URL host reports 301: moved permanently error or
         * a 303 redirection request.  Don't use the resource interceptor. let the
         * resource fall through and let the chromium browser attempt to handle the
         * resource
         */
        if (link.getURL().isResource() &&
                !(link.getURL().getURLStatusCode() == 301 ||
                        link.getURL().getURLStatusCode() == 303)) {
            this.statusMonitor.appendToProcessLog("Starting resource interceptor...\n");
            if (!resourceInterceptor(link, excelData, adminOveride, null,0)) {
                this.statusMonitor.appendToErrorLog("Error encountered in resourceInterceptor!\n");
                this.statusMonitor.appendToErrorLog("Processing continuing...\n");

                if (excelData != null) {
                    printToExcelLog("| Resource Interceptor failure during download and parse of web resource.\r\n");
                    printToExcelLog("| Over-riding Error Condition. Storing Admin supplied data...\r\n");

                    link.getKeywords().addKeyword(100); // URBAN FOREST
                    link.getKeywords().addKeyword(104); // COMMUNITY FORESTRY
                    link.getKeywords().addKeyword(200); // BENEFITS
                    link.getKeywords().addSpecies(9099); // Hardwood
                    link.getKeywords().addSpecies(9199); // Softwood
                    link.getKeywords().setExtendedMatch();
                    link.buildKeywordList();
                    link.updateLastExplored();
                    link.DataArbitration(excelData, null);
                    link.setStatus(control.STATUS_EXPLORED_A);
                    link.setGoLive(true);
                    link.setLevel(1);
                    link.save();
                    System.out.println("Back from save 824");
                    return 1;
                } else { // Excel data upload
                    link.updateFailureStatus();
                }
                return 0;
            }
            return 1;  // Resource file is a terminate, so no further links were added.
        } // trap pdf and other content files of interest


        try {
            doc = null;
            bodyText = null;

            ScraperControl scraper = new ScraperControl(link, adminOveride, this.threadID);
            if (scraper.isErrorCondition()) {
                System.out.println("Scraper encountered an error! throwing local exception");
                throw new URL_ProcessException("Scraper Control failed to connect and download link!");
            }

            /*
             * The explored link was actually a 'hidden' link to a resource (.pdf, .ppt, doc, etc.). Need to
             * pass the link object and the path to the downloaded file off the to resource interceptor.
             */
            if (scraper.isResourceFileDownloaded()) {
                Path resourceFile = scraper.getResourceFilePath();
                resourceInterceptor(link, excelData, adminOveride, resourceFile, 1);
                return 1;
            }

            if (scraper.isChromeDownload()) {
                bodyText = scraper.getBodyText();
                pdfLinks = scraper.getLinks();
                linkTitle = scraper.getPageTitle();
            } else {
                doc = scraper.gethttpDoc();
                if (doc != null) {
                   doclinks = doc.select("a[href]");
                   linkTitle = doc.title();
                   bodyText = doc.body().text();

                   if (bodyText.contains("Abstract"))
                       bodyText= bodyText.substring(bodyText.indexOf("Abstract", bodyText.length()));
                }
            }

            if (linkTitle != null) {
                if (linkTitle.contains(". com /") || linkTitle.contains(". org /") ||
                    linkTitle.contains("<lastBuildDate>") || linkTitle.contains("<description>") ||
                    linkTitle.contains("<pubDate>"))
                    return 0;
            }

            if (bodyText == null)
                throw new URL_ProcessException("Scraper Control returned null documents, download failure!");

            excluder = new FindExclusionKeywords(bodyText, spiderLib);
            junkLink = excluder.find();

            // see if the link is a permanent search / canned results/search page
            if (linkTitle.toLowerCase().contains(" search") ||
                    linkTitle.toLowerCase().contains("search results") ||
                    linkTitle.equalsIgnoreCase("search") ||
                    link.getURL().getURL().toLowerCase().contains("dosearch"))
                cannedSearch = true;

            if (adminOveride) {// for admin supplied links all links are assumed good...
                junkLink = false;
                cannedSearch = false;
            }

            if (junkLink) {
                link.setStatus(control.STATUS_EXPLORED_J);
                link.updateLastExplored();
                link.save();
                System.out.println("Back from save 893");
                return(1);
            }

            finder = new FindKeywords(bodyText, spiderLib, link.getKeywords());
            matchKeywordCount = finder.find();

            //System.out.println("body text=<<"+bodyText+">>");
            System.out.println("Keyword count "+link.getKeywords().getKeywordCount());
            System.out.println("Species count "+link.getKeywords().getSpeciesCount());

            if (excelData != null) {
                finder.setSearchText(excelData.getKeywords());
                matchKeywordCount = finder.find2();
            }

            if (adminOveride && matchKeywordCount == 0) {
                matchKeywordCount = 5;
                link.getKeywords().addKeyword(100);     // urban forest
                link.getKeywords().addKeyword(110);     // urban tree
                link.getKeywords().addKeyword(210);     // ecosystem services
                link.getKeywords().addSpecies(9099); // Hardwood
                link.getKeywords().addSpecies(9199); // Softwood
                link.getKeywords().setExtendedMatch();
            }
            this.statusMonitor.appendToProcessLog("keyword Count: "+ matchKeywordCount + "\n");

            /* Typically, the bodyText has html menu/header text at the beginning. Attempt to
             * Remove this by stripping away all text up to the first period. Note, this will
             * remove the first sentence, but results in overall a clean synopsis.
             */
            if (bodyText.length() > 1) {
                int periodPos = bodyText.indexOf('.');
                if (periodPos < 0) periodPos = 0;
                String strippedBodyText = bodyText.substring(periodPos, bodyText.length());

                // See if there is potentially enough information in the stripped text body...
                if (strippedBodyText.length() > 128)
                    bodyText = strippedBodyText;
            }

            SynopsisExtraction extractor = new SynopsisExtraction(control, link.getURL());
            synopsis = extractor.process(bodyText, 1024);
            synopsis = synopsis.substring(0, Math.min(1024, synopsis.length()));
            link.setLinkTitle(linkTitle);
            link.setSynopsis(synopsis);

            //control.getMonitor().appendToProcessLog("SynopsisExtraction:");
            //control.getMonitor().appendToProcessLog(synopsis);

            if (matchKeywordCount > 0) {
                link.buildKeywordList();
                link.setStatus(control.STATUS_EXPLORED_A);

                /*
                 * If at least one keyword was found, then attempt classification.
                 */
                if (bodyText != null) {
                    ClassifyService cs = new ClassifyService();
                    Response response = new Response();
                    try {
                        response = cs.predict(bodyText);
                    } catch (Exception e){
                        this.statusMonitor.appendToProcessLog("Error occurred while calling predict API:\n");
                        this.statusMonitor.appendToProcessLog(e.getMessage() + "\n");
                    }
                    ArrayList<Prediction> predictions = response.getCategories();
                    ArrayList<String> mostProbableClasses = Util.getMostProbableClasses(predictions);
                    if (mostProbableClasses.size() > 0) {
                        link.setCategory(mostProbableClasses.get(0));
                        JSONObject metadata = new JSONObject();
                        JSONArray savePredictions = new JSONArray();
                        for (Prediction p: predictions) {
                            savePredictions.add(p);
                        }
                        metadata.put("predictions", savePredictions);
                        link.setMetadata(metadata);
                        if (mostProbableClasses.size() == 2) {
                            link.setSecondaryCategory(mostProbableClasses.get(1));
                        }
                    }
                } else {
                    link.setCategory(category);
                }

                statusMonitor.appendToProcessLog("Predicted resource category:"+link.getCategory()+"\n");
                if (excelData != null)
                    printToExcelLog("| Crawler determined category: "+link.getCategory()+"\r\n");
            } else { // no keywords found
                link.setStatus(control.STATUS_EXPLORED_F);
                link.setCategory(category);
            }

            link.updateLastExplored();
            link.save(adminOveride); // keyword storage is handled by the save operation in the UW_Knowledgebase class
            System.out.println("Back from save 987");
        }

        catch (URL_ProcessException | NullPointerException E) {
            this.statusMonitor.appendToErrorLog("ScraperControl failed to download: " + link.getURL().getURL() + "\n");

            System.out.println(E.getMessage());
            E.printStackTrace();

            ErrorLog.WriteErrMsg(null, link.getURL().getURL(), link.getLinkID(),
                    "ProcessURL (Warning) Exception encountered retrieving web document.",
                    "Scraper control failed to download, multiple failures for path.", false);

            if (excelData != null) {
                printToExcelLog("Error: Exception encountered retrieving web document. Document not stored!");
                link.DataArbitration(excelData, null);
                link.setStatus(control.STATUS_EXPLORED_A);
            } else {
                link.setStatus(control.STATUS_WEB_ERROR);
            }
            link.updateLastExplored();
            link.save(adminOveride);
            System.out.println("Back from save 1009");
            return 0;
        }

        try {
            if (matchKeywordCount < 1 && link.getLevel() >= control.getNO_KEYWORD_SEARCH_DEPTH())
                return 1; // we have reached max traverse depth for links that have no relevant keywords

            /*
             * Convert the JSoup Element list to a proper String ArrayList -- the same storage container
             * as used for links discovered in the chrome pdf file. Allows use of same code to process
             * the list of links, below.
             */
            if (doclinks != null) {
                String tempLink;
                pdfLinks = new ArrayList<String>();
                for (Element dlink : doclinks) {
                    tempLink = dlink.attr("abs:href");
                    if (tempLink.length() > 8) // exclude too short, erroneous links
                        pdfLinks.add(tempLink);
                }
            }

            /*
             *  examine any links found at the current URL
             */
            if (pdfLinks == null)  // no additional links to examine
                return(1);

            this.statusMonitor.appendToProcessLog("Processing pdfLinks...\n");
            this.statusMonitor.appendToProcessLog(pdfLinks.size() + " links to process\n");

            /*
             * After the main link has been explored. AdminOveride is no longer in effect.
             */
            adminOveride = false;

            for (String dlink : pdfLinks) {
                crawlerURL subLinkURL = new crawlerURL(dlink, spiderLib, control);
                UW_Knowledgebase subLink = new UW_Knowledgebase(subLinkURL, control, spiderLib);
                excluder = new FindExclusionKeywords(subLink.getURL().getURL(), spiderLib);

                this.statusMonitor.appendToProcessLog("<<"+subLink.getURL().getURL()+">>\n");

                if (!subLink.getURL().isMalformed() &&
                        !excluder.find() &&
                        !subLink.getURL().isMailTo() &&
                        !botCheck.isOffLimits(subLink.getURL().getURL()) &&
                        !subLink.getURL().isExcludedSite() &&
                        !subLink.getURL().isExcludedURL() &&
                        !subLink.getURL().isInvalidResource() &&
                        !subLink.getURL().isCaptcha())
                {
                    if (!subLink.isDuplicateLink()) {
                        if (subLink.getURL().isResource()) {     // PDF or other information resource
                            this.statusMonitor.appendToProcessLog("Link is a resource file!");
                            control.CourtesyPause();
                            if (!resourceInterceptor(subLink, excelData, adminOveride, null, 1)) {
                                //System.out.print("Error handling resource at: " + linkURL+"\r\n");
                                this.statusMonitor.appendToProcessLog("Error handling resource at: " + subLink.getURL().getURL() + "\n");
                                ErrorLog.WriteErrMsg(null, subLink.getURL().getURL(), subLink.getLinkID(),
                                        "ProcessURL (Error) Problems encountered handling resource at URL!", "", true);
                            } else {
                                linkCount++;
                            }
                        } else {  // Standard web page link
                            //this.statusMonitor.appendToProcessLog(" * a: <" + subLink.getURL().getURL() + "> \n");
                            //isRelevant is set to false as they are unexplored child links
                            subLink.setDiscovered();
                            subLink.setStatus(control.STATUS_UNEXPLORED);
                            subLink.getNewLinkID();
                            if (subLink.getURL().getURL().equals(link.getURL().getURL()))
                                subLink.setLevel(link.getLevel());
                            else
                                subLink.setLevel(link.getLevel() + 1);
                            subLink.save();
                            System.out.println("Back from save 1085");
                            if (subLink.isValidLink())
                                crawlerDB.storeReferrerLink(link.getURL().getMainURL(), subLink.getLinkID()); // source, Destination
                            linkCount++;
                        } // Internal/External referenced link
                    } else { // duplicate link
                        /*
                         * If the link the page is pointing to is already in the database, then we need to store a
                         * reference to the link to show that an additional page/site is referencing the link.
                         */
                        subLink.findLinkID();
                        if (subLink.getLinkID() >= 100)
                            crawlerDB.storeReferrerLink(link.getURL().getMainURL(), subLink.getLinkID());
                    }
                } // malformed & Valid URL test
                this.statusMonitor.reportAliveStatus();
            } // link
        } catch ( NullPointerException E) {
            this.statusMonitor.appendToProcessLog(E.getMessage()+"\n");
            E.printStackTrace();
        }catch (Exception e) {
            this.statusMonitor.appendToProcessLog(e.getMessage()+"\n");
            e.printStackTrace();
        }

        return linkCount;
    } // process method


    /**
     * Searches the resourceText passed in for http and https links. Builds a list from the links discovered
     * and returns them
     *
     * @since 21-December-2018
     * @modified 10-June-2021; revised method to more efficient regular expresssion approach.
     * @param resourceText
     * @return String list of links
     */
    private List extractLinks(String resourceText) {
        String regex = "href\\s?=\\s?\"([^\"]+)\">";
    	Pattern pattern = Pattern.compile(regex);
    	Matcher matcher = pattern.matcher(resourceText);
        List<String> linkList = new ArrayList<String>();

    	int index = 0;
    	while (matcher.find(index)) {
        	String link = matcher.group(1); // just the link
            if (link.length() > 10) // exclude short, erroneous links
                linkList.add(link);
        	index = matcher.end();
    	} // while

        return linkList;
    } // extractLinks


    /**
     * Removes incomplete sentences at the top of a web document. Including, menu text, titles, and slogans. This
     * results in a much cleaner text body. This also removes keywords that are present in the menu text that can
     * cause false positives and mis categorization of the web page.
     * @since 11, June 2021
     * @return String contents of website

    public String extractBody(String resourceText) {
        String htmlBody =null;

        try {
            Metadata metadata = new Metadata();
            BodyContentHandler handler = new BodyContentHandler();
            ParseContext pcontext = new ParseContext();

            InputStream is = new ByteArrayInputStream(resourceText.getBytes(StandardCharsets.UTF_8));

            HtmlParser htmlparser = new HtmlParser();
            htmlparser.parse(is, handler, metadata, pcontext);
            htmlBody = handler.toString();
            is.close();
        } catch (Exception e) {
            System.out.println("extraction of html body failed!");
        }

        //remove incomplete sentences
        int i = 0;
        int wordCount = 0;
        int wordlength = 0;
        int whitespaceCount = 0;

        StringBuilder paragraph = new StringBuilder();
        StringBuilder sentence = new StringBuilder();
        StringBuilder word = new StringBuilder();

        while (i < htmlBody.length()) {
            char c = htmlBody.charAt(i);
            if (c > 32 && c < 127) { // valid character;
                if (wordlength == 0)
                    word = new StringBuilder();
                word.append(c);
                whitespaceCount = 0;
                wordlength++;
            } else {				// whitespace
                if (whitespaceCount == 0) {
                    // first whitespace
                    if (wordlength >= 1) {
                        // whitespace marks the end of a word.
                        sentence.append(" ");
                        sentence.append(word);
                        wordlength = 0;
                        wordCount++;
                    }
                } else if (whitespaceCount >=1) {
                    // > 1 consecutive whitespace
                    if (wordCount > 5) {  // min of 4 words needed to make a sentence
                        String tempSentence = sentence.toString();
                        if (!(tempSentence.equalsIgnoreCase(" Caring for the land and serving people"))) { // filter out the FS slogan
                            paragraph.append(" ");
                            paragraph.append(sentence);
                        } // Not the FS slogan.  Will other common slogans be added.
                    }
                    sentence.delete(0, sentence.length());
                    wordCount = 0;
                }
                whitespaceCount++;
            }
            i++;
            //System.out.println("[["+c+"]] <"+word.toString()+"> <"+sentence.toString()+">");
        } // while
        if (wordCount > 5) {
            paragraph.append(" ");
            paragraph.append(sentence);
        }

		System.out.println("========================================================================================");
		System.out.println("- - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - ");
		System.out.println(paragraph.toString().trim());
		System.out.println("- - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - ");
		System.out.println("========================================================================================");

        return paragraph.toString().trim();
    } // extractBody

 */


    /**
     * Download Web Resource and Data Files
     * <p>
     *    Connects to the website using the httpURLConnection class and downloads the file at the URL.
     * </p>
     * @since Version 1 5-February-2018
     * @return boolean true upon success, false upon failure/error
     */
    private boolean ResourceDownloader(String strURL, String path)
    {
        InputStream input = null;
        OutputStream output = null;
        HttpURLConnection connection = null;

        try {
            if (!Files.exists(Paths.get("Download")))
                Files.createDirectory(Paths.get("Download"));

            URL url = new URL(strURL);

            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(5000); //set timeout to 5 seconds
            connection.setInstanceFollowRedirects(true);
            connection.connect();

            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                this.statusMonitor.appendToProcessLog("Server returned HTTP " + connection.getResponseCode()
                        + " " + connection.getResponseMessage() +"\n");
                return false;
            }

            input = connection.getInputStream();
            output = new FileOutputStream(path);

            byte data[] = new byte[4096];
            int count;
            while ((count = input.read(data)) != -1) {
                output.write(data, 0, count);
            }
        } catch (java.net.SocketTimeoutException e) {
            this.statusMonitor.appendToProcessLog("Connection timeout error: "+e.toString()+"\n");
            ErrorLog.WriteErrMsg(e, strURL, 0, "ResourceDownloader (ERROR) Connection timeout while",
                    "attempting to download resource file!", true);

            return false;
        } catch (Exception e) {
            System.out.print("Download error: "+e.toString()+"\r\n");
            this.statusMonitor.appendToProcessLog("Download error: "+e.toString()+"\n");
            ErrorLog.WriteErrMsg(null, strURL, 0, "ResourceDownloader (ERROR) Download error encountered while" +
                    "attempting to download resource file!","", true);

            return false;
        } finally {
            try {
                if (output != null)
                    output.close();
                if (input != null)
                    input.close();
            } catch (IOException ignored) {
            }

            if (connection != null)
                connection.disconnect();
        }

        return true;
    } // ResourceDownloader


    /**
     *  Processes web resources when found and determines if they are related to the
     *  subject areas of Urban wood or Urban Forestry.  Note, this version  deletes
     *  the downloaded PDF regardless of whether keywords are found or not.  This
     *  prevents the crawler from running the UMN VM out of disk.
     * @// TODO: 04/24/20 Remove echo of infomap data to stdout once proper grobid operation confirmed.
     *
     * @since  22-October-2019
     * @version 1.1  modified 11, June 2021
     * @param  link (UW_Knowledegbase)
     * @param excelData (ExcelImport)
     * @param adminOveride (boolean)
     * @param resourcePath (Path) file path to resource file discovered by the chromedriver
     * @param level (int) link depth of the current search/scrape tree.
     * @return  boolean true if resource downloaded and processed successfully, false if any operation failed
     */
    boolean resourceInterceptor(UW_Knowledgebase link, ExcelImport excelData, boolean adminOveride,
                                Path resourcePath, int level) {
        FindKeywords finder;
        String category = "undetermined";
        boolean junk = false, isRelevant = false;
        TikaParse tikaparser;
        String resourceText = "";
        Keywords keywords = link.getKeywords();
        Map<String, String> infoMap = new HashMap<String, String>();
        String fileTitle, filePath = "";

        System.out.println("ResourceInterceptor starting...");

        /*
         * Some PDFs contain links to other PDFS, which then back to the first pdf. This pdf link chain
         * will create an infinite loop.  To avoid this, resourceInterceptor recursion is limited to 5
         * levels deep.
         */
        if (level > 5)
            return true;

        if (link.getLinkID() == -1)
            link.getNewLinkID();

        if (resourcePath == null) {
            fileTitle = link.getURL().getURL().substring(link.getURL().getURL().lastIndexOf("/") + 1);
            fileTitle = link.getURL().stripWebArgs(fileTitle);
            filePath = "Download/" + fileTitle;

            this.statusMonitor.appendToProcessLog("Downloading: " + link.getURL().getURL() + "\n");
            this.statusMonitor.appendToProcessLog("         to: " + filePath + "\n");

            if (link.isExistingLink() && link.getLastExplored() != null && excelData == null
                    && !adminOveride ) { //&& link.getKeywordCount() < 3) {
                if (ResourceDownloader(link.getURL().getURL(), filePath)) {
                    /*
                     * If the resource still exists under the same name, it likely has not been
                     * changed, therefore update the explore date of the resource and return.
                     * However, if excelData is set, then the user is wanting to update an
                     * existing record in the database, with user-supplied info.
                     */
                    link.updateLastExplored();
                    link.save();
                    System.out.println("Back from save 1353");

                    control.removeResourceFile(filePath);

                    return true;
                } else { // resource Download failed
                    this.statusMonitor.appendToProcessLog("Failure to download resource file at: " + link.getURL().getURL());
                    control.removeResourceFile(filePath);
                    return false;
                }
            }  // Existing link and ! ExcelData

            if (!ResourceDownloader(link.getURL().getURL(), filePath)) {
                this.statusMonitor.appendToProcessLog("Failure to download resource file at: " + link.getURL().getURL());
                return false;
            }
        } else {
            filePath = resourcePath.toString();
        }

        try {
            tikaparser = new TikaParse();
            resourceText = tikaparser.parseStream(filePath);

            if (!adminOveride) {
                FindExclusionKeywords excluder = new FindExclusionKeywords(resourceText, spiderLib);
                junk = excluder.find();
            }
        } catch (NoClassDefFoundError | NoSuchMethodError E) {
            ErrorLog.WriteErrMsg(null, link.getURL().getURL(), link.getLinkID(),
                        "ResourceInterceptor (FATAL Error): TikaParse reports NoSuchMethodError!",
                        "Error terminated processing of Resource!", true);
            this.statusMonitor.appendToProcessLog("ResourceInterceptor TikaParse failure: NoSuchMethodError\n");
            this.statusMonitor.appendToProcessLog("   was processing URL: "+link.getURL().getURL()+"\n");
            this.statusMonitor.appendToProcessLog(E.getMessage());
            resourceText = "TIKA Error processing resource. No such method for resource type!";
        } catch (Exception E) {
            ErrorLog.WriteErrMsg(null, link.getURL().getURL(), link.getLinkID(),
                        "ResourceInterceptor (FATAL Error): TikaParse failure for specified URL and linkID",
                        "Error terminated processing of Resource!", true);
            this.statusMonitor.appendToProcessLog("ResourceInterceptor TikaParse failure for specified URL and linkID\n");
            this.statusMonitor.appendToProcessLog("   was processing URL: "+link.getURL().getURL()+"\n");
            this.statusMonitor.appendToProcessLog(E.getMessage());
            resourceText = "";
        }

        this.statusMonitor.appendToProcessLog("ResourceInterceptor::Junk = "+junk);
        this.statusMonitor.appendToProcessLog("ResourceInterceptor::excelData = "+excelData);
        this.statusMonitor.appendToProcessLog("ResourceInterceptor::adminOveride = "+adminOveride);

        /*
         * if not an admin supplied link, and junk or exclusionary keywords found,
         * store the link and its status in the database
         */
        if (!adminOveride && excelData == null && junk==true) {
            link.setStatus(control.STATUS_EXPLORED_J);
            link.updateLastExplored();
            link.save();
            System.out.println("Back from save 1404");
            control.removeResourceFile(filePath);
            return true;
        }

        finder = new FindKeywords(resourceText, spiderLib, link.getKeywords());
        int matchKeywordCount = finder.find();

        this.statusMonitor.appendToProcessLog("ResourceInterceptor::KeywordMatchCount = "+matchKeywordCount);
        this.statusMonitor.appendToProcessLog("ResourceInterceptor::isExtendedMatch = "+link.getKeywords().isExtendedMatch());

        if (excelData != null) { // Search Admin supplied fields for addition keywords
            finder.setSearchText(excelData.getKeywords());
            matchKeywordCount = finder.find2();
        }

        if (adminOveride == true || excelData != null) {
            link.setGoLive(true);
            if (matchKeywordCount == 0) {
                matchKeywordCount = 5;
                keywords.addKeyword(100);     // urban forest
                keywords.addKeyword(110);     // urban tree
                keywords.addKeyword(210);     // ecosystem services
                keywords.addSpecies(9099); // Hardwood
                keywords.addSpecies(9199); // Softwood
                keywords.setExtendedMatch();
            }
        } // excel upload additional search of admin supplied keyword set


        if (matchKeywordCount > 0) {
            link.buildKeywordList();
            link.setStatus(control.STATUS_EXPLORED_A);
            if (link.getKeywords().isExtendedMatch()) {
                statusMonitor.appendToProcessLog("---> Keyword matches: " + matchKeywordCount + "\n");

                ClassifyService cs = new ClassifyService();
                Response response = new Response();
                try {
                    response = cs.predict(resourceText);
                } catch (Exception e){
                    this.statusMonitor.appendToProcessLog("Error occurred while calling predict API:\n");
                    this.statusMonitor.appendToProcessLog(e.getMessage() + "\n");
                }
                ArrayList<Prediction> predictions = response.getCategories();
                ArrayList<String> mostProbableClasses = Util.getMostProbableClasses(predictions);
                if (mostProbableClasses.size() > 0) {
                    link.setCategory(mostProbableClasses.get(0));
                    JSONObject metadata = new JSONObject();
                    JSONArray savePredictions = new JSONArray();
                    for (Prediction p: predictions) {
                        savePredictions.add(p);
                    }
                    metadata.put("predictions", savePredictions);
                    link.setMetadata(metadata);
                    if (mostProbableClasses.size() == 2) {
                        link.setSecondaryCategory(mostProbableClasses.get(1));
                    }
                }

                infoMap = extractInfo(filePath);

                /*
                 * Echo the text fields reported by grobid to stdout.
                 * Remove when operation of grobid is confirmed.
                 */
                boolean emptyAbstract = true;
                if (infoMap != null) {
                    System.out.println("GROBID results available for "+filePath);

                    if (infoMap.containsKey("Title"))
                        System.out.println("GROBID: Title = " + infoMap.get("Title"));
                    if (infoMap.containsKey("Abstract")) {
                        System.out.println("GROBID: Abstract " + infoMap.get("Abstract"));
                        emptyAbstract = false;
                    } else {
                        emptyAbstract = true;
                    }
                    if (infoMap.containsKey("Keywords"))
                        System.out.println("GROBID: Keywords = " + infoMap.get("Keywords"));
                    if (infoMap.containsKey("Authors"))
                        System.out.println("GROBID: Authors = " + infoMap.get("Authors"));
                } else {
                    emptyAbstract = true;
                }

                if (emptyAbstract) {
                    System.out.println("ERROR:: GROBID results not available for "+filePath);

                    /*
                     * Just in case the grobid synopsis extraction fails, attempt to do a pure
                     * text synopsis extraction and save the results to the Link synopsis element.
                     */
                    SynopsisExtraction extractor = new SynopsisExtraction(control, link.getURL());
                    String tempSynopsis = extractor.process(resourceText, 1024);
                    tempSynopsis = tempSynopsis.substring(0, Math.min(1024, tempSynopsis.length()));

                    link.setSynopsis(tempSynopsis);
                }
            }
        } else {
            link.setStatus(control.STATUS_EXPLORED_F);
            link.setCategory(category);
        }

        link.updateLastExplored();
        link.DataArbitration(excelData, infoMap);
        link.save(adminOveride);
        System.out.println("Back from save 1507");

        /*
         * Store the downloaded document in the Downloads Table. Note, the document is added to the
         * Downloads table if it contains keywords.

        try {
            Connection connection = control.getMySQLConnect().getConnection();
            String UploadDocument = "insert into Downloads (linkID, filename, document) values (?, ?, ?)";
            PreparedStatement ps =  connection.prepareStatement(UploadDocument);
            ps.setInt(1, link.getLinkID());
            ps.setString(2, filePath);
            ps.setString(3, resourceText);
            ps.executeUpdate();
            ps.close();

            statusMonitor.appendToProcessLog("File: "+filePath+" Stored in UrbanWoodDN.Downloads\n");

        } catch (Exception e) {
            statusMonitor.appendToProcessLog(e.getMessage());
            e.printStackTrace();
        }
        */

        if (excelData != null) {
            printToExcelLog("| Keywords found:" + matchKeywordCount + "\r\n");
            printToExcelLog("| Crawler determined Category: " + link.getCategory() + "\r\n");
            if (link.getLinkID() > 100)
                printToExcelLog("| Database Record ID:"+link.getLinkID()+"\r\n");
        }

        statusMonitor.appendToProcessLog("---> Predicted category: "+ link.getCategory()+"\n");

        if (adminOveride || matchKeywordCount > 0 || link.getLevel() + 1 < control.MAX_TRAVERSE_DEPTH) {
            /*
             *  Search the text for web links and store them if any are found.
             */

            List<String> Links = extractLinks(resourceText);
            for (String pdfLink : Links) {
                System.out.println("ResourceInterceptor:: found link="+pdfLink);
                FindExclusionKeywords excluder = new FindExclusionKeywords(pdfLink, spiderLib);
                if (!excluder.find()) { // see if the URL contains junk keywords
                    crawlerURL linkURL = new crawlerURL(pdfLink, spiderLib, control);
                    UW_Knowledgebase subLink = new UW_Knowledgebase(linkURL, control, spiderLib );

                    subLink.getURL().updateRedirection();  // added to catch redirection on new link discoveries within the resource file.
                    subLink.getURL().standardizeURL();

                    if (!linkURL.isMalformed() &&
                            !linkURL.isMailTo() &&
                            !subLink.isDuplicateLink(linkURL.getURL()) &&
                            !linkURL.isExcludedSite() &&
                            !linkURL.isExcludedURL() &&
                            !linkURL.isInvalidResource() &&
                            !linkURL.isCaptcha())
                    {
                        System.out.println("--->Link Validated!");
                        /*
                         * Valid new link found
                         */
                        subLink.getNewLinkID();
                        this.statusMonitor.appendToProcessLog(" * a: <" +  linkURL.getURL() +"> \n");
                        subLink.setDiscovered();
                        subLink.setLevel(link.getLevel()+1);

                        if (linkURL.isResource()) {     // PDF or other information resource
                            control.CourtesyPause();
                            resourceInterceptor(subLink, null, false, null,level+1);
                        } else {                       // Standard web page link
                            subLink.setStatus(control.STATUS_UNEXPLORED);
                            subLink.save();
                            System.out.println("Back from save 1574");
                        } // link type

                        crawlerDB.storeReferrerLink(link.getURL().getMainURL(), subLink.getLinkID());
                    }
                } // URL contained no Junk Keywords
                this.statusMonitor.reportAliveStatus();
            } // pdfLinks iterator
        } // keywords found, or if no keywords found, max traverse level not reached

        // no longer need the resource file
        control.removeResourceFile(filePath);

        return true; // No Error condition
    } // ResourceInterceptor


    private ErrorLogger StartErrorLog() {
        ErrorLog = new ErrorLogger(this.dataInjector, this.statusMonitor);
        return ErrorLog;
    }


    private void printToExcelLog(String text) {
        if (excelOutput != null) {
            try {
                excelOutput.print(text);
            } catch (Exception e) {
                System.out.print("IO Exception thrown on Excel upload log!\r\n");
                System.out.print(e.getMessage() + "\r\n");
                e.printStackTrace();
            }
        }
    } // printToExcelLog


    private static Map<String, String> extractInfo(String fileName) {
        final BodyContentHandler handler = new BodyContentHandler(-1);
        System.out.println("Connecting to grobid....");
        return new GrobidRESTParser().parse(new File(fileName).getAbsolutePath(), handler, new Metadata(), new ParseContext());
    }
} // Spider