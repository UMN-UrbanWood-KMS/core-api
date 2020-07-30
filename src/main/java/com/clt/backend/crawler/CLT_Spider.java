/*
 *   Program: CLT_Spider
 *   Authors: Ed Thomas, Rahul Bora
 *  Modified: 8-November-2018
 *      Uses: FindKeywords (to search web documents for keywords)
 *            JSoup to handle http/html requests and parsing.
 *            MySQL (java.sql.*) for database
 *
 *     BootStrap instructions to get CLT-Spider system working. Note, the Download directory
 *                 contents should be deleted whenever the database is re-initialized.
 *            1) Follow instructions in mysql-Notes.txt to create the SpiderRoot mysql account
 *            2) Install build and run the Grobid server to extract bibliographical data
 *               from downloaded resources.
 *               a) wget https://github.com/kermitt2/grobid/archive/0.5.0.zip
 *               b) gradlew clean install
 *               c) gradlew run
 *               Note: default server port for the GROBID server is 8070.
 *            2) run the CLT-Spider-Revised.mysql script to create/initialize the database
 *                       mysql -u root -p <CLT-Spider-Revised.mysql
 *               OR, load the database from backup
 *                       mysql -u root -p <CLT-SQL-Backup.mysql
 *            3) compile the CLT-Spider
 *                       javac CLT_Spider.java
 *            4) seed the database with startup links
 *                       java CLT_Spider file CLT-Engineering.html
 *                       java CLT_Spider file CLT-Pine.html
 *                       java CLT_Spider file hardwood-CLT-Google-Search.html
 *            5) Start crawling to build/expand the database
 *                       java CLT-Spider crawl
 *
 *  Good Seed web site
 *   https://www.fpl.fs.fed.us/products/publications/featured_pubs.php
 *
 *  links below return a moved permanent status (HTTP 301):
 *    http://www.bcfii.ca/sites/default/files/2014-15-FPInnovations-Fire-Resistance-of-Long-Span-Composite-Wood-Concrete-Floor-Systems.pdf
 *    http://www.bcfii.ca/sites/default/files/fii413-summary-2014-15-fpinnovations-fire-performance-of-clt-panel-to-panel-joints.pdf
 *
 *
 *     Immediate Needs:
 *            1) Implement a check to track duplication of publications among sites and
 *               use it help weigh the comparitive value of the publication.
 *            2) Need method of handling re-direction of pdf of other information resources.
 *            3) Verify code that handles resource file re-direction and connection timeouts is
 *               operating correctly.
 *
 *     Long Term Needs:
 *            1) processURL implements only the explore mode -- creating new links/url. Need to
 *               implement code that will update existing information or delete links that no
 *               longer exist.
 *            2) Create webpage and suitable address for sysadmins to inquire/report behavior of
 *               of the CLT spider.  The link mentioned in the code is: http://bbe.umn.edu/bot.html.
 *               I made this link up for the testing phase, a real link should be put on the
 *               UMN website.
 */

package com.clt.backend.crawler;

import com.clt.backend.binaryClassifier.BinaryFilteredClassifer;
import com.clt.backend.classifier.CltFilteredClassifier;
import com.clt.backend.crawler.HibernateDataInjector;
import com.clt.backend.crawler.CrawlerStatus;
import com.clt.restlayer.model.InformationLink;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
//import org.apache.poi.extractor.POITextExtractor;

import org.jsoup.Jsoup;
import org.jsoup.Connection.Response;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import org.xml.sax.SAXException;

import java.io.FileWriter;
import java.io.PrintWriter;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.*;

import java.net.URL;
import java.net.HttpURLConnection;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Calendar;

import java.io.File;
import java.io.IOException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

import com.clt.restlayer.dao.InformationLink_Repository;
import com.clt.restlayer.model.InformationLink;
//import org.springframework.beans.factory.annotation.Autowired;


/*
 *    Class: CLT_Spider
 * Modified: 24-October-2018
 *  Purpose: Main web spider/crawler class.
 *
 */
public class CLT_Spider extends Thread {
    SpiderSQLConnect dBase;
    Connection connection;
    CrawlerErrorLogger ErrorLog = null;
    CrawlerDB_Interface crawlerDB = null;
    CrawlerStatus statusMonitor;
    int runMode, crawlOption;
    int threadID;
    String Path; //path to file or URL to be processed and loaded


    private  HibernateDataInjector dataInjector;

    private static final int STATUS_EXPLORED_F   =  0; // no product keywords found
    private static final int STATUS_EXPLORED_J   =  5; // Junk/exclusion keyword found
    private static final int STATUS_EXPLORED_A   = 10; // CLT Product/species keywords found
    private static final int STATUS_UNEXPLORED   = 30;
    private static final int STATUS_INCOMPLETE   = 35;
    private static final int STATUS_DISALLOWED   = 40;
    private static final int STATUS_NOT_FOUND    = 44;
    private static final int STATUS_WEB_ERROR    = 50;

    FileWriter write;
    PrintWriter excelOutput;
    spiderData spiderLib;
    CrawlerControl control;


    public CLT_Spider(int mode, int option, String path, HibernateDataInjector di) {
        control = new CrawlerControl();
        control.setLINK_LIMIT(100000);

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
     * @param mode
     * @param option
     * @param path
     * @param monitorThread
     */
    public CLT_Spider(int mode, int option, String path, CrawlerStatus monitorThread, HibernateDataInjector di) {
        this.statusMonitor = monitorThread;
        this.statusMonitor.setCrawlerMode(mode);
        this.statusMonitor.setProcessingOption(option);
        this.statusMonitor.reportAliveStatus();

        control = new CrawlerControl();
        control.setLINK_LIMIT(100000);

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
     * @return instance of controller setting for a craweler instantiation.
     */
    public CrawlerControl getControl() {
        return control;
    }


    @Override
    public void run() {
        switch(this.runMode) {
            case CrawlerStatus.CRAWL:
                crawlInformationLinks(this.crawlOption);
                break;
            case CrawlerStatus.LINK_FILE:
                fileExplore(this.Path);
                break;
            case CrawlerStatus.EXCEL_FILE:
                crawlExcel(this.Path);
                break;
            case CrawlerStatus.LOAD_URL:
                addLink(this.Path);
                break;
            //case CrawlerStatus.UPDATE:
            //    Update_CrawlerDB updateDB = new Update_CrawlerDB(this.dataInjector, statusMonitor);
            //    updateDB.RemoveUNCrawledDuplicates();
            //    updateDB.finish();
            //    break;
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
            default:
        }
        this.stop();
    } // run



    public void addLink(String URL_Path) {
        int addedLinks=0;
        boolean adminOveride = true;

        dBase = new SpiderSQLConnect();
        connection = dBase.dbConnect();

        StartErrorLog();

        spiderLib = new spiderData(ErrorLog, statusMonitor);
        crawlerDB = new CrawlerDB_Interface(dBase, connection, ErrorLog);
        spiderURL URL = new spiderURL(URL_Path, spiderLib, dBase, connection, ErrorLog);

        addedLinks = processURL(URL, -1, false, 1, true, null, adminOveride);

        this.statusMonitor.incrementExploredLinkCount(1);
        this.statusMonitor.incrementUnexploredLinkDiscoveredCount(addedLinks-1);

        System.out.print("Specified URL processed. Additional Links found: " + addedLinks + "\r\n");

        dBase.dbClose();
    } //addLink


    public void crawlExcel(String filePath) {
        int addedLinks=0;
        spiderURL url;
        boolean adminOveride = true, fatalError = false;
        String excelURL;

        dBase = new SpiderSQLConnect();
        connection = dBase.dbConnect();

        StartErrorLog();

        crawlerDB = new CrawlerDB_Interface(dBase, connection, ErrorLog);

        try {
            write = new FileWriter("Excel-Upload-Output.txt" , false);
            excelOutput = new PrintWriter( write );

            printToExcelLog("CLT Crawler Excel Upload Started\r\n");
            printToExcelLog("upload file: "+filePath+"\r\n");
        } catch (IOException E) {
            System.out.print("IO Exception thrown on Excel upload log!\r\n");
        }

        ExcelImport excelData = new ExcelImport(filePath, ErrorLog);

        this.spiderLib= new spiderData(ErrorLog, statusMonitor);
        //if (this.spiderLib == null)
        //    System.out.println("Warning spiderlib not initialized!");
        //else
        //    System.out.println("Warning spiderlib INITIALIZED!");

        while(excelData.next() && !fatalError){
            excelURL = excelData.getLinkURL();
            System.out.println("URL from excel file: "+ excelURL);
            if (excelURL != null) {

                //System.out.println("URL from excel file = "+ excelURL);
                //if (this.spiderLib != null)
                //    System.out.println("SpiderLib OKAY!");

                url = new spiderURL(excelURL, this.spiderLib, dBase, connection, ErrorLog);

                excelData.printRow(excelOutput);
                excelData.printRow();
                addedLinks = processURL(url, -1, false, 1, true, excelData, adminOveride);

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
                CourtesyPause();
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


    /*
     *   method: fileExplore
     * modified: 06-February-2018
     *   author: Ed Thomas
     *  purpose: Reads the data seeding information from an initialization html file. Each URL is
     *           passed to processURL where it reads the web page, searches for keywords and
     *           stores links for future examination by the spider.
     *     Note: While this isn't a true search engine approach, it gives the database a set of
     *           high-yield links that can be explored to rapidly build the database.  Once we get
     *           database initialized, we will want to pursue a more tradiation web crawl approach.
     */
    public void fileExplore(String Path) {
        Document doc=null;
        PreparedStatement st;
        int LinkSerialNumber, linkCount, addedLinks;
        Elements links=null, media, imports;
        linkCount = 0;
        spiderURL linkURL;
        boolean adminOveride=false;

        System.out.print("Exploring Local file: "+ Path+"\r\n");

        dBase = new SpiderSQLConnect();
        connection = dBase.dbConnect();

        StartErrorLog();
        spiderLib = new spiderData(ErrorLog, statusMonitor);
        crawlerDB = new CrawlerDB_Interface(dBase, connection, ErrorLog);

        Calendar calendar = Calendar.getInstance();
        Date exploreDate = new Date(calendar.getTime().getTime());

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
                links = doc.select("a[href]");
            } catch (NullPointerException npe) {
                System.out.print("doc body read error"+"\r\n");
            }

            System.out.print("\nLinks: ("+links.size()+")\r\n");
            for (Element link : links) {  // loop through each link in the file.
                linkURL = new spiderURL(link.attr("abs:href"), spiderLib, dBase, connection, ErrorLog);

                if (!linkURL.isMalformed() &&
                        !linkURL.isMailTo() &&
                        !linkURL.isInvalidResource() &&
                        !linkURL.isExcludedSite() &&
                        !linkURL.isExcludedURL()) {
                    addedLinks = processURL(linkURL, -1, false, 1, true, null, adminOveride); // level for all new links is 1

                    System.out.print(addedLinks + " additional links found.\r\n");
                    linkCount++;

                    if (addedLinks >= 1) {
                        this.statusMonitor.incrementExploredLinkCount(1);
                        if (addedLinks > 1)
                            this.statusMonitor.incrementUnexploredLinkDiscoveredCount(addedLinks - 1);
                    }  else {
                        this.statusMonitor.reportAliveStatus();
                    }
                } else {
                    this.statusMonitor.reportAliveStatus();
                    System.out.print("Malformed URL!  Skipping....\r\n");
                }
            } // links loop

            System.out.print("CLT Database seeded with "+linkCount+" unique links from file!\r\n");
        } // doc !null

        dBase.dbClose();
    } // fileExplore



    /*
     *   method: crawlInformationLinks
     * modified: 29-January-2019
     *  purpose: Crawls the database of existing links and crawl unexplored or
     *           out-of-date links. Current version only examines un-explored
     *           links.
     */
    public void crawlInformationLinks(int mode) {
        int linkID, level, count, referrer, queryCount=0, addedLinks;
        int updateDB_Counter;
        boolean update = true;
        Statement st = null;
        PreparedStatement pt;
        ResultSet rs = null;
        String rootURL, prevRootURL;
        spiderURL url;
        boolean adminOveride = false;

        String UnexploredQuery = "select linkID, linkURL, level from InformationLink " +
                "where status = 30 ORDER BY RAND() LIMIT ?";

        String ExpiredQuery = "select linkID, linkURL, level from InformationLink " +
                "where to_days(now())- to_days(discovered) > 30 ORDER BY RAND() LIMIT ?";

        String HighYieldQuery = "select linkID, linkURL, level from InformationLink "+
                "where status = 30 and mainURL !='academia.edu' and " +          // was 25
                "mainURL !='deepdyve.com' and mainURL != 'ascelibrary.org' and mainURL in "+
                "(select mainURL from InformationLink where keywordCount > 30 and goLive is true) "+
                "ORDER BY RAND() LIMIT ?";

        String UpdateQuery = "select linkID, linkURL, level from InformationLink " +
                "where to_days(now())- to_days(discovered) > 30  and " +
                "isRelevant is true ORDER BY RAND() LIMIT ?";

        String ErrorCorrectQuery = "select linkID, linkURL, level from InformationLink " +
                "where status = 50 ORDER BY RAND() LIMIT ?";

        String ErrorCorrectCountQuery = "select count(*) from InformationLink " +
                "where status = 50";

        String UnexploredCountQuery = "select count(*) from InformationLink " +
                "where status = 30";

        String ExpiredCountQuery = "select count(*) from InformationLink " +
                "where to_days(now()) - to_days(discovered) > 30";

        String HighYieldCountQuery = "select count(linkID) from InformationLink "+
                "where status = 30 and mainURL !='academia.edu' and " +
                "mainURL !='deepdyve.com' and mainURL != 'ascelibrary.org' and mainURL in "+
                "(select mainURL from InformationLink where keywordCount > 30)"; // was 25

        String UpdateQueryCount = "select count(linkID) from InformationLink " +
                "where to_days(now())- to_days(discovered) > 30  and " +
                "isRelevant is true";

        dBase = new SpiderSQLConnect();
        connection = dBase.dbConnect();

        StartErrorLog();
        spiderLib = new spiderData(ErrorLog, statusMonitor);
        crawlerDB = new CrawlerDB_Interface(dBase, connection, ErrorLog);


        Calendar calendar = Calendar.getInstance();
        Date discoverDate = new Date(calendar.getTime().getTime());
        Date todaysDate = new Date(calendar.getTime().getTime());

        try {
            switch (mode) {
                case CrawlerStatus.UPDATE_MODE:
                    update = true;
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
                case CrawlerStatus.UNEXPLORED_MODE:
                    update = false;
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
                case CrawlerStatus.EXPIRED_MODE:
                    update = true;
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
                case  CrawlerStatus.HIGH_YIELD_MODE:
                    update = false;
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
                case CrawlerStatus.ERROR_CORRECT_MODE:
                    update = false;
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

            this.statusMonitor.appendToProcessLog("Number of links in database to crawl: " + queryCount+"\n");
            this.statusMonitor.appendToProcessLog("Maximum number of links this crawl: " + control.getLINK_LIMIT()+"\n");

            if (queryCount > 0) {
                count = 0;

                prevRootURL = " ";

                updateDB_Counter = 0;
                while (rs.next() && count < control.getLINK_LIMIT()) { // iterate through the java resultset
                    try {
                        linkID = rs.getInt("linkID");
                        url = new spiderURL(rs.getString("linkURL"), spiderLib, dBase, connection, ErrorLog);
                        level = rs.getInt("level");

                        //System.out.println("this root URL: "+ url.root());
                        //System.out.println("prev root URL: "+ prevRootURL);
                        if (prevRootURL.compareTo(url.root()) == 0) {
                            //System.out.println("Pausing....");
                            CourtesyPause(); // only pause when current url root and previous url root are the same (ie: same site)
                        }

                        prevRootURL = url.root();

                        //CLTDataLink infoLink =  crawlerDB.LoadDataLink(linkID);
                        //infoLink.printDataLink();

                        addedLinks = processURL(url, linkID, update, level, false, null, adminOveride);

                        if (addedLinks >= 1) {
                            this.statusMonitor.appendToProcessLog(addedLinks + " Links added\r\n");
                            this.statusMonitor.incrementExploredLinkCount(1);
                            if (addedLinks > 1)
                                this.statusMonitor.incrementUnexploredLinkDiscoveredCount(addedLinks - 1);
                        } else {
                            this.statusMonitor.reportAliveStatus();
                        }

                        if (addedLinks < 0)  // processURL returns -1 when it has found and deleted a excluded or malformed URL
                            prevRootURL = " "; // when this occurs, no web connection has been made, and there is no need for a pause.

                        System.gc(); // Hint to the VM to run garbage collection
                        count++;

                        updateDB_Counter++;
                        if (updateDB_Counter >= 100) {
                            spiderLib.updateLibary(statusMonitor);
                            updateDB_Counter = 0;
                        }
                    } catch (Exception e) {
                         System.out.println("Thread# "+this.threadID+" Exception trapped during processing. Continuing\n");
                         System.out.println("Thread# "+this.threadID+e.getMessage());
                         spiderLib.updateLibary(statusMonitor);
                         prevRootURL = " ";
                    }
                } // rs.next()

                st.close();

            } else {
                if (mode == CrawlerStatus.UNEXPLORED_MODE)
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


    /*
     *    method: processURL
     *  modified: 16-November-2018
     *   purpose: Crawls the the URL specified in the argument and stores all
     *            keyword and sub-url links.
     * IMPORTANT: Currently, the method only performs the explore (update = false) operation.
     * arguments: (String)     url: web path to be exlplored
     *            (boolean) update: true  if method is being called to update expired information.
     *                              false if method is being used to store new or un-explored
     *                                    information.
     *            (int)      level: traverse or recursion level of this link
     *            (int) referrerID: LinkID of the referring URL.  -1 if manually
     *                  entered, or from a seed html file.
     *            (boolean) isSeededLink: Indicates
     *  returns:  (int) number of unexplored additional added from current link.
     */
    public int processURL(spiderURL url, int linkID, boolean update,
                          int level, boolean isSeededLink, ExcelImport excelData,
                          boolean adminOveride)
    {
        spiderURL linkURL;
        boolean junkLink=false;
        int matchKeywordCount=0, linkCount=0;
        int [] matchingKeywordID = new int[control.getMAX_KEYWORDS()];
        int storedLinkID=-20, referrerID;
        Document doc=null;
        String pdfBody;
        String title="", category=null, bodyText="", synopsis="";
        Elements doclinks = null;
        List<String> pdfLinks = null;
        FindKeywords finder = null;
        FindExclusionKeywords excluder = null;
        Date discoverDate=null, todaysDate=null;
        boolean isRelevant = false, cannedSearch = false, extendedMatch = false;
        CLTDataLink linkData = null;

        this.statusMonitor.appendToProcessLog("Processing: " + url.path()+"  linkID="+linkID+"\n");
        System.out.println("Thread# "+this.threadID+" Processing: " + url.path()+"  linkID="+linkID+"\n");

        if (url.isMailTo() ||
            url.path() == null ||
            url.isCaptcha() ||
            url.isInvalidResource() ||
            url.isMalformed() ||
            url.isExcludedSite() ||
            url.isExcludedURL()) {
                this.statusMonitor.appendToProcessLog("Deleting malformed, excluded, or invalid link!\n");
                if (excelData != null) {
                    printToExcelLog("Malformed or admin excluded URL/Site link specified.\n");
                    printToExcelLog("Link not processed to maintain database integrity.\n");
                }
                if (linkID > 0) crawlerDB.deleteInfoLink(linkID);
            return -1;
        }


        if (url.isRedirected()) {
            String newURL = url.path();
            crawlerDB.updateURL(linkID, newURL);
        }

        if (url.accessErrorEncountered()) {
           this.statusMonitor.appendToProcessLog("Error encountered when accessing URL!");
            crawlerDB.updateLinkStatus(linkID, STATUS_WEB_ERROR, url.path());

            if (excelData != null) {
                printToExcelLog("| Server ACCESS Error encountered when crawling specified link!\r\n");

                matchKeywordCount = 3;
                matchingKeywordID[0] = 100; // CLT
                matchingKeywordID[1] = 110; // CROSS-LAMINATED TIMBER
                matchingKeywordID[2] = 134; // MASSIVE TIMBER

                Calendar calendar = Calendar.getInstance();

                storedLinkID = storeInformationLink(url.path(), url, "", "", "", " ",
                        new Date(calendar.getTime().getTime()),
                        new Date(calendar.getTime().getTime()),
                        matchingKeywordID, matchKeywordCount,
                        STATUS_EXPLORED_A, 1, excelData, linkData, linkID,
                        null, isRelevant, adminOveride);

                return 0;
            }
        }


        if (url.isNotLocatable()) {
            /*
             * link is 404, so delete the link.
             */
            if (linkID > -1)
                crawlerDB.updateFailureStatus(linkID);

            // if excel or admin overide, need to notify user that the URL was invalid
            if (excelData != null) {
                printToExcelLog("The URL: "+ url.path() + "is not valid");
                printToExcelLog("Either the link URL is incorrect, or the server name is invalid!");
                printToExcelLog("Link not stored to preserve database integrity!");
            }

            if (adminOveride) {
                this.statusMonitor.appendToProcessLog("The URL: "+ url.path() + "is not valid/n");
                this.statusMonitor.appendToProcessLog("Either the link URL is incorrect, or the server name is invalid!/n");
                this.statusMonitor.appendToProcessLog("Link not stored to preserve database integrity!/n");
            }

            return 0;
        }

        //if (true) return 0; // debug short circuit

        this.statusMonitor.appendToProcessLog("rootURL: " + url.root()+"\n");
        this.statusMonitor.appendToProcessLog("mainURL: " + url.main()+"\n");

        Calendar calendar = Calendar.getInstance();
        todaysDate = new Date(calendar.getTime().getTime());

        Robots botCheck = new Robots(url.root(), this.spiderLib,  this.dBase,
                this.connection, this.ErrorLog, this.statusMonitor);

        //botCheck.printDisallows();

        // see if rootURL probe is allowed.  If so, add it to queue.
        if (!update && // if update mode, then the root url will already be catalogued.
                !botCheck.isOffLimits(url.root()) && !crawlerDB.isDuplicateLink(url.root())) {

            //System.out.println("Storing rooturl <<"+url.root()+">>");
            spiderURL rootURL = new spiderURL(url.root(), this.spiderLib, this.dBase, this.connection, this.ErrorLog);

            storedLinkID = storeInformationLink(rootURL.root(), rootURL, " ", " ", null, null,
                    todaysDate, null, null, 0, STATUS_UNEXPLORED,
                    0, null, null, -1, null, false, false);
            if (storedLinkID > 1 && !isSeededLink && linkID > 1) { // error condition is 0 or
                crawlerDB.storeReferrerLink(linkID, storedLinkID);
            } // Valid storedLinkID check
        } // rootURL okay to probe

        if (excelData == null) {
            if (botCheck.isOffLimits(url.path())) // not permitted to crawl this URL
                return 0;
        }


        /*
         * Trap duplicate links
         */
        if (crawlerDB.isDuplicateLink(url.path())) {

            this.statusMonitor.appendToProcessLog("Link exists in DB....\n");

            if (linkID == -1) {  // indicates seed, excel-file, or user-specified link.
                if (excelData != null){
                    linkID = crawlerDB.getLinkID(url.path());
                    this.statusMonitor.appendToProcessLog("Excel data update overide...\n");
                    printToExcelLog("| Link exists in DB....\r\n");
                    printToExcelLog("| Excel data update overide...\r\n");
                } else {
                    /*
                     * Duplicate link, and not an excel-based update.
                     * don't store link and return 0
                     */
                    return 0;
                }
            } // seed | excel source link

            url.setLinkID(linkID);

            if (excelData == null) {
                if (!url.getURLStatus()) {
                    ErrorLog.WriteErrMsg(null, url.path(), linkID, "ProcessURL: Query for status of known link failed!",
                            " ", true);
                    return 0;
                }

                if (!(url.status() == STATUS_UNEXPLORED || url.status() == STATUS_INCOMPLETE ||
                        url.status() == STATUS_WEB_ERROR  || url.age() >= control.getDAYS_TO_LIVE())) {
                    this.statusMonitor.appendToProcessLog("Link not updated because of status and age.\n");
                    return 0;
                } else { // link is unexplored or out of date
                    linkData =  crawlerDB.LoadDataLink(linkID);
                    discoverDate = linkData.getDiscovered();
                    update = true;

                    // trap current live,active links and validate that the link
                    // is still valid.
                    if (linkData.isLive()) {
                        /* at this point the link has been checked that it is reachable
                           and tested/updated with regard to redirection.  At this point,
                           All that is needed to update the records time-stamp.
                        */
                        crawlerDB.updateTimeStamp(linkID);
                        return 1;
                    } // link isLive?
                }
            }
        } else {
            discoverDate = todaysDate;
        }// isDuplicateLink

        if (discoverDate == null)
            discoverDate = todaysDate;

        /*
         * Intercept links to web documents, download and index them to the link
         * in the database.
         */
        if (url.isResource() ) {
            //System.out.println("Starting resource interceptor...");
            this.statusMonitor.appendToProcessLog("Starting resource interceptor...\n");
            if (!resourceInterceptor(url, linkID, level, isSeededLink, -1, update,
                    excelData, adminOveride)){
                this.statusMonitor.appendToErrorLog("Error encountered in resourceInterceptor!\n");
                this.statusMonitor.appendToErrorLog("Processing continuing...\n");


                if (excelData != null) {
                    printToExcelLog("| Resource Interceptor failure during download and parse of web resource.\r\n");
                    printToExcelLog("| Overiding Error Condition. Storing Admin supplied data...\r\n");

                    matchKeywordCount = 3;
                    matchingKeywordID[0] = 100; // CLT
                    matchingKeywordID[1] = 110; // CROSS-LAMINATED TIMBER
                    matchingKeywordID[2] = 134; // MASSIVE TIMBER

                    storedLinkID = storeInformationLink(url.path(), url, "", "", "", " ",
                        new Date(calendar.getTime().getTime()),
                        new Date(calendar.getTime().getTime()),
                        matchingKeywordID, matchKeywordCount,
                        STATUS_EXPLORED_A, 1, excelData, linkData, linkID,
                        null, isRelevant, adminOveride);

                    return 1;
                } // Excel data upload
                return 0;
            }
            return 1;  // Resource file is a terminate, so no further links were added.
        } // trap pdf's and other content files of interest


        /*  Note, because of the special nature and importance of admin supplied links, either
         *  singly, or in excel file uploads, these links will be processed using the chrome
         *  browser download approach.
         */
        boolean useChromeOnly = false;
        if (adminOveride || excelData != null)
            useChromeOnly = true;

        ScraperControl scraper = new ScraperControl(url, linkID, useChromeOnly);
        if (!scraper.isErrorCondition()) {
            // due to differences bewtween the pdf and html versions of the
            // web document, the versions need to be handle differently.
            if (scraper.isChromeDownload()) {
                pdfBody = scraper.getpdfDoc();
                doc = null;
            } else {
                doc = scraper.gethttpDoc();
                pdfBody = null;
            }
        } else {
            this.statusMonitor.appendToProcessLog("ScraperControl failed to download: "+url.path()+"\n");
            this.statusMonitor.appendToErrorLog("ScraperControl failed to download: "+url.path()+"\n");

            ErrorLog.WriteErrMsg(null, url.path(), linkID,
                    "ProcessURL (Warning) Exception encountered retrieving web document.",
                    "Scraper control failed to download, multiple failures for path.", false);
            if (excelData != null)
                printToExcelLog("Error: Exception encountered retrieving web document. Document not stored!");

            storeInformationLink(url.path(), url, " ", " ", null, null,
                    discoverDate, todaysDate,null, 0, STATUS_WEB_ERROR,
                    level, null, null, linkID,  null, false, false);
            return 0;
        }


        if (doc != null || pdfBody != null) {
            String titleText="";

            try {
                if (doc != null) {
                    doclinks = doc.select("a[href]");
                    titleText = doc.title();
                    bodyText = doc.body().text();
                }

                if (pdfBody != null) {
                    /*
                       Note, title is not available here unless we make a call to Aylien to
                       extract the title.  This is not worthwhile, till we know that the link
                       actually has CLT info and is relevant.
                     */
                    pdfLinks = extractLinks(pdfBody);
                    bodyText = pdfBody;
                }

                title = titleText.substring(0, Math.min(80, titleText.length()));

                if (!adminOveride) { // adminOveride means admin specified link is being processed
                    excluder = new FindExclusionKeywords(bodyText, spiderLib);
                    junkLink = excluder.find();
                    if (!junkLink){
                        if (titleText.toLowerCase().contains(" search") ||
                                titleText.toLowerCase().contains("search results") ||
                                titleText.equalsIgnoreCase("search") ||
                                titleText.toLowerCase().contains("records | research library | think wood") ||
                                titleText.toLowerCase().contains("record | research library | think wood") ||
                                url.path().toLowerCase().contains("dosearch")) // see if the link is a "search" link
                            cannedSearch = true;
                        else
                            cannedSearch = false;
                    }
                } else { // for admin supplied links all links are assumed good...
                    junkLink = false;
                    cannedSearch = false;
                } // !adminOveride

                if (!junkLink) {
                    finder = new FindKeywords(bodyText, spiderLib);
                    matchKeywordCount = finder.find();

                    if (excelData != null) {
                        finder.setSearchText(excelData.getKeywords());
                        matchKeywordCount = finder.find2();
                    }

                    extendedMatch = finder.isExtendedMatch();
                    matchingKeywordID = finder.getMatching();

                    if (excelData != null || adminOveride == true) {
                        if (matchKeywordCount == 0)
                            matchKeywordCount = 3; {
                                matchingKeywordID[0] = 100; // CLT
                                matchingKeywordID[1] = 110; // CROSS-LAMINATED TIMBER
                                matchingKeywordID[2] = 134; // MASSIVE TIMBER
                         }
                    } // excel upload additional search of admin supplied keyword set

                    if (matchKeywordCount >= 8 || excelData != null) {
                        synopsis = TextAnalyzer.extractSummaryFromText(bodyText, titleText);
                        synopsis = synopsis.substring(0, Math.min(1024, synopsis.length()));
                        isRelevant = BinaryFilteredClassifer.getBinaryRelevance(synopsis);
                    } else {
                        isRelevant = false;
                    }
                } else {
                    isRelevant = false;
                    matchKeywordCount  = 0;
                }

                this.statusMonitor.appendToProcessLog("keyword Count: "+ matchKeywordCount);

                if (cannedSearch)
                    isRelevant = false;
            } catch (NullPointerException npe) {
                this.statusMonitor.appendToProcessLog("ProcessURL: document body read error\r\n");

                if(excelData != null) {
                    printToExcelLog("| HTML Document Body Read Error: Processing of this URL ending.\r\n");
                    printToExcelLog("|      Contents from Excel Stored in DB for Record\r\n");
                }

                ErrorLog.WriteErrMsg(null, url.path(), linkID, "ProcessURL (Warning) Document body read error caused processing",
                        "of URL to terminate.", false);
                storeInformationLink(url.path(), url, " ", " ", null, null, discoverDate, todaysDate,null,0,
                        STATUS_WEB_ERROR, level, excelData, null, linkID, null, false, false);

                if (excelData != null)
                    return 1;
                else
                    return 0;
            } catch (Exception e) {

                this.statusMonitor.appendToProcessLog("GENERIC READ ERROR: " +e.getMessage()+"\r\n");
            }


            if (!junkLink || excelData != null || adminOveride) {
                if ((matchKeywordCount >= 8 && extendedMatch) ||  // has matching keywords,
                        level <= control.getNO_KEYWORD_SEARCH_DEPTH() || excelData != null ) {// so store this site and explore it

                    if (matchKeywordCount >=8 && !cannedSearch || excelData != null || adminOveride == true) {
                        category = CltFilteredClassifier.classifyCLT(bodyText);
                        //camel case in Database for fireperformance and rawmaterial
                        category = category.equals("fireperformance") ? "firePerformance" : category;
                        category = category.equals("rawmaterial") ? "rawMaterials" : category;
                        statusMonitor.appendToProcessLog("Predicted resource category:"+category);
                    } else {                // don't categorize canned search links.
                        category = null;
                        isRelevant = false;
                    }

                    if (excelData != null) {
                        isRelevant = true;

                        printToExcelLog("| Keywords found:"+matchKeywordCount+"\r\n");
                        if (category != null)
                            printToExcelLog("| Crawler determined category: "+category+"\r\n");
                    } // excelData != null

                    storedLinkID = storeInformationLink(url.path(), url, title, synopsis, category, " ",
                            discoverDate, todaysDate, matchingKeywordID, matchKeywordCount,
                            STATUS_EXPLORED_A, level, excelData, linkData, linkID,
                            null, isRelevant, adminOveride);

                    if (storedLinkID > 100 && excelData != null)
                        printToExcelLog("| Database Record ID:"+storedLinkID+"\r\n");

                    if (finder != null) {
                        if (storedLinkID < 100) {
                            ErrorLog.WriteErrMsg(null, url.path(), storedLinkID, "ProcessURL (DEBUG)Bad linkID trapped before call to storekeywords",
                                    " ", false);
                        } else {
                            crawlerDB.storeKeywords(matchingKeywordID, matchKeywordCount, storedLinkID);
                        }

                        if (doclinks != null) {
                            this.statusMonitor.appendToProcessLog("Links: (" + doclinks.size() + ")\n");
                        }
                        linkCount = 1; // starts at 1 to include storage of the parent link
                    } else {
                        this.statusMonitor.appendToProcessLog("Error: Finder not initialized in ProcessURL!\n");
                        this.statusMonitor.appendToProcessLog("Cascade error from Doc Body Read: Processing of this URL ending.\n");
                        printToExcelLog("| HTML Document Body Read Error: Processing of this URL ending.\r\n");
                        printToExcelLog("|      Contents from Excel Stored in DB for Record\r\n");

                        ErrorLog.WriteErrMsg(null, url.path(), storedLinkID, "ProcessURL (Warning) Finder not initialized in ProcessURL!",
                                "Cascade error from Doc Body Read: Processing of this URL ending!", false);

                        storedLinkID = storeInformationLink(url.path(), url, " ", " ", null, null,
                                discoverDate, todaysDate,null, 0, STATUS_WEB_ERROR,
                                level, excelData, null, storedLinkID, null, false, false);

                        if (excelData != null)
                            return 1;
                        else
                            return 0;
                    }

                    /*
                     * Loop through the links found on this web site.
                     */

                    referrerID = storedLinkID;

                    /*
                     * Convert the JSoup Element list to a proper String ArrayList -- the same storage container
                     * as used for links discovered in the chrome pdf file. Allows use of same code to process
                     * the list of links, below.
                     */
                    if (doclinks != null) {
                        String tempLink;
                        pdfLinks = new ArrayList<String>();
                        for (Element link : doclinks) {
                            tempLink = link.attr("abs:href");
                            if (tempLink.length() > 8) // exclude too short, erroroneous links
                                pdfLinks.add(tempLink);
                        }

                        //System.out.println("JSoup Converted links------------------------------");
                        //for (String link : pdfLinks)
                        //    System.out.println(link);
                        //System.out.println("---------------------------------------------------");
                    }


                    /*
                     *  Links discovered in PDF file from Chromium
                     */
                    if (pdfLinks != null) {
                        for (String link : pdfLinks) {
                            linkURL = new spiderURL(link, spiderLib, dBase, connection, ErrorLog);
                            excluder = new FindExclusionKeywords(linkURL.path(), spiderLib);

                            //System.out.println("Iterated link <<"+link+">>");

                            if (!linkURL.isMalformed() &&
                                !excluder.find() &&
                                !linkURL.isMailTo() &&
                                !crawlerDB.isDuplicateLink(linkURL.path()) &&
                                !botCheck.isOffLimits(linkURL.path()) &&
                                !linkURL.isExcludedSite() &&
                                !linkURL.isExcludedURL() &&
                                !linkURL.isInvalidResource() &&
                                !linkURL.isCaptcha())
                            {
                                if (linkURL.isResource()) {     // PDF or other information resource
                                   CourtesyPause();
                                   if (!resourceInterceptor(linkURL, -1, level+1,
                                           isSeededLink, referrerID, update, excelData, adminOveride)) {
                                       //System.out.print("Error handling resource at: " + linkURL+"\r\n");
                                       this.statusMonitor.appendToProcessLog("Error handling resource at: " + linkURL+"\n");
                                       ErrorLog.WriteErrMsg(null, linkURL.path(), linkID,
                                               "ProcessURL (Error) Problems encountered handling resource at URL!", "", true);
                                   } else {
                                       linkCount++;
                                   }
                                } else {                       // Standard web page link
                                   this.statusMonitor.appendToProcessLog(" * a: <" +  linkURL.path() +">  (" + trim(link, 35)+ "s)\n");
                                   //isRelevant is set to false as they are unexplored child links
                                   if (linkURL.main().equals(url.main()))  // Internal link
                                       storedLinkID = storeInformationLink(linkURL.path(), linkURL, " ", " ", null,
                                               null, todaysDate, null, null, 0, STATUS_UNEXPLORED,
                                               level+1, null, null, -1, null, false, false);
                                   else // external link
                                       storedLinkID = storeInformationLink(linkURL.path(), linkURL, " ", " ", null,
                                               null, todaysDate, null, null, 0, STATUS_UNEXPLORED,
                                               1, null, null, -1, null, false, false);

                                   if (storedLinkID > 1 && !isSeededLink && referrerID > 1) {// error condition is 0 or -1
                                       crawlerDB.storeReferrerLink(referrerID, storedLinkID); // source, Destination
                                   }

                                   linkCount++;
                                } // Internal/External referenced link
                            } // malformed & Valid URL test
                           this.statusMonitor.reportAliveStatus();

                       } // link
                    } // pdfLinks
                } else { // link has been explored and does not have any keywords
                    storedLinkID = storeInformationLink(url.path(), url, " ", " ", null, null,
                            discoverDate, todaysDate, null, 0,
                            STATUS_EXPLORED_F, level, null, null,
                            linkID, null, false, adminOveride);
                } // matchKeywordCount > 0

            } else { // link has been explored and contains junk keywords
                storedLinkID = storeInformationLink(url.path(), url, " ", " ", null, null,
                        discoverDate, todaysDate, null, 0,
                        STATUS_EXPLORED_J, level, null, null,
                        linkID, null, false, false);
            }
        } else {
            /*
             * doc is null, which means there was an error reading the website.
             * store the error condition in the database.
             */
            storedLinkID = storeInformationLink(url.path(), url, " ", " ", null, null,
                    discoverDate, todaysDate, null, 0,
                    STATUS_WEB_ERROR, level, null, null,
                    linkID, null, false, false);
        } // doc != null


        /*
         *  Cleanup resources at end of webpage read.
         */
        if (doc != null)
            doc = null;

        return linkCount;
    } // process method


    /**
     * Searches the resourceText passed in for http and https links. Builds a list from the links discovered
     * and returns them
     *
     * @since 21-December-2018
     *
     * @param resourceText
     * @return String list of links
     */
    private List extractLinks(String resourceText) {
        int pos, tail;
        List<String> pdfLinks = new ArrayList<String>();
        String link;

        try {
            /*
             * Extract the http links...
             */
            pos = resourceText.indexOf("http:");

            while (pos >= 0) {
                tail = resourceText.indexOf(" ", pos);
                if (tail == -1)
                    tail = resourceText.indexOf("\n", pos);
                if (tail ==-1)
                    tail = resourceText.indexOf(")", pos);
                if (tail ==-1)
                    tail = resourceText.indexOf("}", pos);

                link = resourceText.substring(pos, tail);
                if (link.length() > 10) // exclude short, erroneous links
                    pdfLinks.add(link);

                pos = resourceText.indexOf("http:", tail);
            } // while

            /*
             * and the https links...
             */
            pos = resourceText.indexOf("https:");

            while (pos >= 0) {
                tail = resourceText.indexOf(" ", pos);
                if (tail == -1)
                    tail = resourceText.indexOf("\n", pos);
                if (tail ==-1)
                    tail = resourceText.indexOf(")", pos);
                if (tail ==-1)
                    tail = resourceText.indexOf("}", pos);

                link = resourceText.substring(pos, tail);
                if (link.length() > 10) // exclude short, erroneous links
                    pdfLinks.add(link);

                pos = resourceText.indexOf("https:", tail);
            } // while

        } catch (Exception E) {
            this.statusMonitor.appendToProcessLog("ERROR: Exception thrown while extracting "+
                    " links from pdf conversion, via chromium of web page");
            this.statusMonitor.appendToProcessLog(E.getMessage());
            this.statusMonitor.appendToErrorLog("ERROR: Exception thrown while extracting "+
                    " links from pdf conversion, via chromium of web page");
            this.statusMonitor.appendToErrorLog(E.getMessage());
            // exception not regarded as serious, returns all links discovered up until
            // the exception was thrown.
        }

        return pdfLinks;
    } // extractLinks

    /*
     *     method: storeInformationLink
     *   modified: 25-January-2019
     *    purpose: Stores the information for a data or information link.  If the
     *             URL already exists, then the method updates the existing data.
     *    returns: linkID (INT) identification of data link.
     *             0  if it was passed an invalid link type.
     *             -1 if error encountered
     */
    private int storeInformationLink(String urlToStore, spiderURL url, String title, String synopsis,
                                     String category, String resourcePath, Date discoverDate, Date exploreDate,
                                     int [] matchingKeywordID, int keywordCount, int status, int level,
                                     ExcelImport excelData, CLTDataLink linkData, int linkID,
                                     Map<String, String> infoMap, boolean isRelevant, boolean adminOveride)
    {   String keywordList, authors;
        boolean goLive = false;

        if (urlToStore.length() > 1024) {
             ErrorLog.WriteErrMsg(null, truncateString(urlToStore, 256), linkID, "StoreInformationLink URL too long, exceeds 512 characters.",
                    "This URL record was not stored!", false);
             return -1;
        }

        if (discoverDate == null) {
            this.statusMonitor.appendToProcessLog("ERROR: discoverDate is null! Internal logic error!\n");
            ErrorLog.WriteErrMsg(null, urlToStore, linkID, "StoreInformationLink (ERROR) discoverDate is null! Internal logic error!",
                    "This URL record was not stored!", true);
            return -1;
        }

        if (level > control.getMAX_TRAVERSE_DEPTH() ||
                url.isInvalidResource() || url.isMailTo() ||
                url.path().contains("@"))
            return 0;

        if (linkID > 0)
            this.statusMonitor.appendToProcessLog("Updating linkID: "+linkID+"\n");

        //System.out.println("Storing linkID: "+linkID+"\n");

        try {
            if (excelData != null || adminOveride == true) { // default relevancy & goLive to true for user-supplied data
                isRelevant = true;
                goLive = true;
            }

            if (keywordCount > 0)
                keywordList = spiderLib.buildKeywordList(matchingKeywordID, keywordCount);
            else
                keywordList = null;

            DataArbitration arbitration = new DataArbitration(excelData, linkData,
                    infoMap, title, synopsis, category, keywordList);

            title = truncateString(arbitration.title(), 256);
            title = removeQuotes(title);
            synopsis = truncateString(arbitration.summary(), 1024);
            synopsis = removeQuotes(synopsis);
            keywordList =  truncateString(arbitration.keywords(), 256);
            authors =  truncateString(arbitration.authors(), 256);
            category = truncateString(arbitration.category(), 256);
            String year = truncateString(arbitration.year(), 256);
            String type = truncateString(arbitration.type(), 256);


            if (crawlerDB.isDuplicateLink(urlToStore) || // link is already in the CLT_KB
                    (crawlerDB.isDuplicateLink(linkID) && linkID != -1)) {
                if (linkID == -1) { // if we don't have the linkID, query for it
                    linkID = crawlerDB.getLinkID(urlToStore);

                    if (linkID == -1) {
                        ErrorLog.WriteErrMsg(null, urlToStore, linkID, "StoreInformationLink (DB Internal Error):: Query for existing URL to aquire linkID",
                                "failed and resulted in linkID = -1", true);
                        this.statusMonitor.appendToProcessLog("StoreInformationLink: Query for existing URL to aquire linkID"+
                                "failed and resulted in linkID = -1");
                        this.statusMonitor.appendToProcessLog("URL="+urlToStore);

                        return -1;
                    }
                }
            } else {    // Link is new, and is NOT in the CLT_KB
                if (linkID == -1)
                    linkID = crawlerDB.getNewLinkID();  // Get a linkID if not pre-fetched for a downloaded resource
            }

            this.dataInjector.saveLink(linkID, url.main(), url.path(), title,synopsis, level,
                    resourcePath, discoverDate,  exploreDate, keywordCount, status,
                    keywordList, authors, category, goLive, isRelevant,type, year);

        } catch (Exception e) {
            this.statusMonitor.appendToProcessLog("ERROR during InformationLink data insert!\n");
            this.statusMonitor.appendToProcessLog("General Exception: " + e.getMessage()+"\n");

            e.printStackTrace();

            ErrorLog.WriteErrMsg(e, urlToStore, linkID, "StoreInformationLink (Error) Exception encountered during",
                    "InformationLink data insert!", true);
            return -1;
        } // try/catch

        return linkID;
    } // storeInformationLInk


    private String truncateString(String source, int length) {
        String temp;

        if (source != null) // trap null strings
            temp = source.substring(0, Integer.min(length, source.length()));
        else
            temp = null;

        return temp;
    }


    private String removeQuotes(String source) {
        String cleanStr ="";
        int i;
        char c;

        if (!source.contains("\"") && !source.contains("\'"))
            return source;

        for (i=0;i<source.length(); i++) {
            c = source.charAt(i);
            if (c!= '\"' && c!='\'')
                cleanStr += c;
        } // i

        return cleanStr;
    }


    private String trim(String s, int width) {
        if (s.length() > width)
            return s.substring(0, width-1) + ".";
        else
            return s;
    }



    /*
     *    method: arbitrateStatus
     *  modified: 26-July-2016
     *   purpose: Examines the stored status value and the default input status value and
     *            decides what the actual status value should be.  Simple routine to avoid
     *            overwriting valid data.
     * arguments: (int) newStatus: potential new link status value
     *            (int) storedStatus: The current status value stored in the CLT_KB database
     *                                for the link in question.
     *   returns: (int) arbitrated status-value.
     */
    private int arbitrateStatus(int newStatus, int storedStatus) {
        int status = 0;

        switch(storedStatus) {

            case STATUS_UNEXPLORED: // if previously un-explored default to newStatus
                status = newStatus;
                break;

            case STATUS_EXPLORED_F:
            case STATUS_EXPLORED_A:
            case STATUS_INCOMPLETE:
            case STATUS_DISALLOWED:
            case STATUS_WEB_ERROR:
                if (newStatus == STATUS_UNEXPLORED)
                    status = storedStatus;
                else
                    status = newStatus;
        } // status switch
        return status;
    } // arbitrateStatus



    /*
     *   method: ResourceDownloader
     * modified: 5-February-2018
     *  purpose:
     *  returns: true upon success
     *           false upon failure/error
     */
    public boolean ResourceDownloader(String strURL, String path)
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

            int fileLength = connection.getContentLength();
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


    /*
     *   method: resourceInterceptor
     * modified: 08-March-2019
     *  purpose: Handles web resources when found and determines if they are related
     *           to the manufacturer or specifications of CLT.
     *  returns: false if error condition encoutered
     *           true if interceptor completed without error
     *     Note: Current version deletes the downloaded PDF regardless of whether
     *           keywords are found or not.  This prevents the crawler from running
     *           the UMN VM out of memory.
     */
    public boolean resourceInterceptor(spiderURL url, int linkID, int level, boolean isSeededLink,
                                       int referrerID, boolean update, ExcelImport excelData, boolean adminOveride)
    {
        Date todaysDate;
        PreparedStatement st;
        ResultSet rs;
        FindKeywords finder;
        int storedLinkID, i, matchKeywordCount;
        int [] matchingKeywordID;
        CLTDataLink linkData = null;
        boolean junk =false, isRelevant=false;
        TikaParse tikaparser;
        String resourceText = "";

        if (crawlerDB.isDuplicateLink(url.path()) && !update) return false;

        Calendar calendar = Calendar.getInstance();
        todaysDate = new Date(calendar.getTime().getTime());

        // First, see if the link or linkID is already in the CLT_KB
        if (crawlerDB.isDuplicateLink(url.path()) || (crawlerDB.isDuplicateLink(linkID) && linkID != -1)) {
            if (linkID == -1) { // if we don't have the linkID, query for it
                linkID = crawlerDB.getLinkID(url.path());
                if (linkID == -1) {
                    ErrorLog.WriteErrMsg(null, url.path(), linkID, "ResourceInterceptor (DB Internal Error):: Query for existing URL to aquire linkID",
                            "failed and resulted in linkID = -1", true);
                    this.statusMonitor.appendToProcessLog("ResourceInterceptor -1 linkID error, returning false condition");
                    this.statusMonitor.appendToProcessLog("   was processing URL: "+url.path());

                    return false;
                }
            }
            update = true;
        } else {
            if (linkID == -1)
                linkID = crawlerDB.getNewLinkID(); // New resource, so get a new linkID for it
            update = false;
        }

        if (update)
            linkData =  crawlerDB.LoadDataLink(linkID);

        String fileTitle = url.path().substring( url.path().lastIndexOf("/") + 1 );
        fileTitle = url.stripWebArgs(fileTitle);
        String filePath = "Download/"+linkID+"--"+fileTitle;

        this.statusMonitor.appendToProcessLog("Downloading: "+ url+"\n");
        this.statusMonitor.appendToProcessLog("         to: "+ filePath+"\n");


        if (ResourceDownloader(url.path(), filePath)) {
            if (update && excelData == null) {
                /*
                 * If the resource still exists under the same name, it likely has
                 * not been changed, therefore update the explore date of the resource
                 * and return.
                 * However, if excelData is set, then the user is wanting to update an
                 * existing record in the database, with user-supplied info.
                 */
                try {
                    String URL_Update = "Update InformationLink set lastExplored=? where linkID=?";
                    st = connection.prepareStatement(URL_Update);
                    st.setDate  (1, todaysDate);
                    st.setInt   (2, linkID);
                    st.execute();
                    st.close();
                } catch (Exception e) {
                    ErrorLog.WriteErrMsg(e, url.path(), linkID,
                            "ResourceInterceptor (Error Update Mode) Exception encountered during",
                            "updating time for resource ", true);
                    this.statusMonitor.appendToProcessLog("ResourceInterceptor Exception encountered during"+
                                        "updating time for resource");
                    this.statusMonitor.appendToProcessLog("   was processing URL: "+url.path());

                    return false;
                } // update InformationLink try/catch
                return true;
            } // update

            try {
                tikaparser = new TikaParse();
                resourceText = tikaparser.parseStream(filePath);
                isRelevant = BinaryFilteredClassifer.getBinaryRelevance(resourceText);

                if (!adminOveride) {
                    FindExclusionKeywords excluder = new FindExclusionKeywords(resourceText, spiderLib);
                    junk = excluder.find();
                } else {
                    junk = false;
                }
            } catch (NoSuchMethodError | Exception E) {
                ErrorLog.WriteErrMsg(null, url.path(), linkID,
                        "ResourceInterceptor (FATAL Error): TikaParse failure for specified URL and linkID",
                        "Error terminated processing of Resource!", true);

                storeInformationLink(url.path(), url, fileTitle, "",
                        null, null, todaysDate, todaysDate, null, 0, STATUS_EXPLORED_F,
                        level, excelData, linkData, linkID, null, isRelevant, adminOveride);

                control.removeResourceFile(filePath);

                this.statusMonitor.appendToProcessLog("ResourceInterceptor TikaParse failure for specified URL and linkID");
                this.statusMonitor.appendToProcessLog("   was processing URL: "+url.path());

                if (excelData != null) {
                    resourceText = " cross-laminated timber ";
                    isRelevant = true;
                } else {
                    return false;
                }
            }

            finder = new FindKeywords(resourceText, spiderLib);
            matchKeywordCount = finder.find();

            if (excelData != null) {
                finder.setSearchText(excelData.getKeywords());
                matchKeywordCount = finder.find2();
            }

            matchingKeywordID = finder.getMatching();

            if (excelData != null || adminOveride == true) {
                if (matchKeywordCount == 0)
                    matchKeywordCount = 3; {
                    matchingKeywordID[0] = 100; // CLT
                    matchingKeywordID[1] = 110; // CROSS-LAMINATED TIMBER
                    matchingKeywordID[2] = 134; // MASSIVE TIMBER
                }
            } // excel upload additional search of admin supplied keyword set

            if ((matchKeywordCount >= 8 && finder.isExtendedMatch() && !junk) || excelData != null || adminOveride == true) {
                statusMonitor.appendToProcessLog("---> Keyword matches: "+matchKeywordCount+"\n");
                Map <String, String> infoMap = new HashMap<String, String>();

                try {
                    infoMap = extractInfo(filePath);
                } catch (IOException | SAXException | TikaException | javax.ws.rs.ProcessingException e) {
                    System.out.print(e.getMessage()+"\r\n");
                    infoMap = null;
                }

                String Category = CltFilteredClassifier.classifyCLT(resourceText);


                /*
                 *  Search the text for web links and store them if any are found.
                 */

                List<String> pdfLinks = extractLinks(resourceText);
                for (String link : pdfLinks) {
                    spiderURL linkURL = new spiderURL(link, spiderLib, dBase, connection, ErrorLog);
                    FindExclusionKeywords excluder = new FindExclusionKeywords(linkURL.path(), spiderLib);

                    //System.out.println("Iterated link <<"+link+">>");

                    if (!linkURL.isMalformed() &&
                        !excluder.find() &&
                        !linkURL.isMailTo() &&
                        !crawlerDB.isDuplicateLink(linkURL.path()) &&
                        !linkURL.isExcludedSite() &&
                        !linkURL.isExcludedURL() &&
                        !linkURL.isInvalidResource() &&
                        !linkURL.isCaptcha())
                    {
                        if (linkURL.isResource()) {     // PDF or other information resource
                            CourtesyPause();
                            if (!resourceInterceptor(linkURL, -1, level+1,
                                    isSeededLink, referrerID, update, excelData, adminOveride)) {
                                //System.out.print("Error handling resource at: " + linkURL+"\r\n");
                                this.statusMonitor.appendToProcessLog("Error handling resource at: " + linkURL+"\n");
                                ErrorLog.WriteErrMsg(null, linkURL.path(), linkID,
                                        "ProcessURL (Error) Problems encountered handling resource at URL!", "", true);
                            }
                        } else {                       // Standard web page link
                            this.statusMonitor.appendToProcessLog(" * a: <" +  linkURL.path() +">  (" + trim(link, 35)+ "s)\n");
                            storedLinkID = storeInformationLink(linkURL.path(), linkURL, " ", " ", null,
                                  null, todaysDate, null, null, 0, STATUS_UNEXPLORED,
                                  1, null, null, -1, null, false, false);

                            if (storedLinkID > 1 && !isSeededLink && referrerID > 1) {// error condition is 0 or -1
                                crawlerDB.storeReferrerLink(referrerID, storedLinkID); // source, Destination
                            }
                        } // Internal/External referenced link
                    } // malformed & Valid URL test
                    this.statusMonitor.reportAliveStatus();
                } // link


                if (excelData != null || adminOveride == true)
                    isRelevant=true;

                statusMonitor.appendToProcessLog("---> Predicted category: "+ Category);
                statusMonitor.appendToProcessLog("----------> IsRelevant?: "+ isRelevant);

                storedLinkID = storeInformationLink(url.path(), url, fileTitle, "",
                        Category, filePath, todaysDate, todaysDate,
                        matchingKeywordID, matchKeywordCount, STATUS_EXPLORED_A,
                        level, excelData, linkData, linkID, infoMap,
                        isRelevant, adminOveride);

                // Update the Excel file processing log...
                if (excelData != null) {
                    printToExcelLog("| Keywords found:" + matchKeywordCount + "\r\n");
                    if (Category != null)
                        printToExcelLog("| Crawler determined Category: " + Category + "\r\n");
                    if (storedLinkID > 100 && excelData != null)
                        printToExcelLog("| Database Record ID:"+storedLinkID+"\r\n");
                }

                if (storedLinkID <= 0) { // error codes are 0 and -1
                    ErrorLog.WriteErrMsg(null, url.path(), linkID,
                            "ResourceInterceptor (Error): Error code "+storedLinkID+" returned by",
                            "StoreInformationLink when storing link to resource with keywords", true);
                     statusMonitor.appendToProcessLog("ResourceInterceptor (Error): Error code" +storedLinkID+" returned by");
                     statusMonitor.appendToProcessLog("StoreInformationLink when storing link to resource with keywords");

                    return false;
                } else {
                    if (!isSeededLink && referrerID > 1 && storedLinkID > 1) {
                        crawlerDB.storeReferrerLink(referrerID, storedLinkID);
                    }

                    if (update)
                        crawlerDB.deleteKeywordLinkage(storedLinkID);

                    crawlerDB.storeKeywords(matchingKeywordID, matchKeywordCount, storedLinkID);
                }
                control.removeResourceFile(filePath);
            } else {
                // no keywords found!
                // Delete the downloaded resource and store this information

                if (matchKeywordCount == 0) {
                    this.statusMonitor.appendToProcessLog("Resource: " + filePath + " had no keyword matches!\n");
                } else {
                    this.statusMonitor.appendToProcessLog("Resource: " + filePath + " had " + matchKeywordCount + "keyword matches!\n");
                    if (!finder.isExtendedMatch())
                        this.statusMonitor.appendToProcessLog("Resource failed extended keyword match requirement!\n");
                }

                control.removeResourceFile(filePath);

                storedLinkID = storeInformationLink(url.path(), url, fileTitle, "",
                        null, null, todaysDate, todaysDate, null, 0, STATUS_EXPLORED_F,
                        level, excelData, linkData, linkID, null, isRelevant, adminOveride);

                if (storedLinkID <= 0) { // error codes are 0 and -1
                    ErrorLog.WriteErrMsg(null, url.path(), linkID,
                            "ResourceInterceptor (Error): Error code "+storedLinkID+" returned by",
                            "StoreInformationLink when storing link to resource with no keywords.", true);

                    statusMonitor.appendToProcessLog("ResourceInterceptor (Error): Error code" +storedLinkID+" returned by");
                    statusMonitor.appendToProcessLog("StoreInformationLink when storing link to resource with keywords");

                    return false;
                }
            } // matchKeywordCount
        } else {
            if (update) {
                /*
                 * Download failed for the resource.  Most reasonable answer is that
                 * the resource has been replaced or taken down.
                 */

                //crawlerDB.deleteInfoLink(linkID);

                return true; //not an error condition, so return true.
            }


            //System.out.print("Download Failed!: Updating Link Status to Error Condition\r\n");
            this.statusMonitor.appendToProcessLog("Download Failed!: Updating Link Status to Error Condition\n");

            try {
                String URL_Update = "Update InformationLink set status=? where linkID=?";

                st = connection.prepareStatement(URL_Update);
                st.setInt   (1, STATUS_WEB_ERROR);
                st.setInt   (2, linkID);
                st.execute();
                st.close();
            } catch (Exception e) {
                ErrorLog.WriteErrMsg(e, url.path(), 0, "ResourceInterceptor (ERROR) General exception encountered during download",
                        "file status change update in mysql statement.", true);

                statusMonitor.appendToProcessLog("ResourceInterceptor (ERROR) General exception encountered during download");
                statusMonitor.appendToProcessLog("file status change update in mysql statement.");

                return false;
            } // try / catch
        }

        return true; // No Error condition
    } // ResourceInterceptor



    /*
     *   method: updateURL
     * modified: 6-February-2018
     *  purpose: updates information in the mysql database for the specified URL & linkID
     */
    void updateURL(String URL, int linkID) {
        Document doc = null;
        String text, synopsis="", title="";
        Elements links=null, media=null, imports=null;
        int URL_Status, matchKeywordCount;

        try {
            doc = Jsoup
                    .connect(URL)
                    //.userAgent("Mozilla/5.0 (compatible; CLTbot/0.3; +http://bbe.umn.edu/bot.html)")
                    // to learn browsers userAgent, visit: https://www.whoishostingthis.com/tools/user-agent/
                    .userAgent("Mozilla/5.0 (X11; Linux x86_64; rv:56.0; Waterfox) Gecko/20100101 Firefox/56.2.6")
                    .timeout(5000)  // 5 second timeout
                    .get();
        } catch (IOException e) {
            System.out.print("URL DOC IOException: " + e.getMessage()+"\r\n");
            /* if not found on the update -- do I go ahead and delete it?

            storeInformationLink(url, " ", " ", " ",discoverDate, todaysDate, 0,
						STATUS_WEB_ERROR, level, linkID,  null);
            */
            return;
        } // try/catch block


        if (doc != null) {
            try {
                text = doc.body().text();
                links = doc.select("a[href]");
                media = doc.select("[src]");
                imports = doc.select("link[href]");

                String titleText = doc.title();
                //Element bodyElement = doc.body();
                String bodyText = doc.body().text();

                title = titleText.substring(0, Math.min(80, titleText.length()));
                synopsis = bodyText.substring(0, Math.min(1024, bodyText.length()));

                FindExclusionKeywords excluder = new FindExclusionKeywords(doc.body().text(), spiderLib);
                boolean junk = excluder.find();

                FindKeywords finder = new FindKeywords(doc.body().text(), spiderLib);
                matchKeywordCount = finder.find();

                if (matchKeywordCount == 0 || !finder.isExtendedMatch())
                    URL_Status = STATUS_EXPLORED_F;
                if (junk)
                    URL_Status = STATUS_EXPLORED_J;
            } catch (NullPointerException npe) {
                System.out.print("doc body read error\r\n");
                text="empty";
                matchKeywordCount = 0;
                URL_Status = STATUS_WEB_ERROR;
            } catch (Exception e) {
                System.out.print("GENERIC READ ERROR:"+e.getMessage()+"\r\n");
            }
        } // doc !null

    } // updateURL


    private void testLink(String URL) {
        int statusCode;
        String redirectedURL="";

        if (!URL.toLowerCase().startsWith("http"))
            URL = "http://" + URL ;

        try {
            Response response;
            response = Jsoup.connect(URL)
                    .userAgent("Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/535.21 (KHTML, like Gecko) Chrome/19.0.1042.0 Safari/535.21")
                    .timeout(10000)
                    .followRedirects(true)
                    .ignoreHttpErrors(true)
                    .execute(); //.url().toExternalForm();
            System.out.println(response.header("location"));
            System.out.println(response.url());

            statusCode = response.statusCode();
            if (statusCode == 200 ||
                    statusCode == 201 ||
                    statusCode == 202) {
                System.out.println("url is valid");
                //validLink = true;
            } else if (statusCode >= 300 && statusCode <=308) {
                //redirection = true;
                //redirectedURL = response.url().toString();

                System.out.println("#### linkID: Redirected!");
                System.out.println("#### <<"+URL+">>");
                System.out.println("#### ---> <<"+redirectedURL+">>");
            } else if (statusCode == 400 ||
                    statusCode == 401 ||
                    statusCode == 403 ||
                    statusCode == 404 ||
                    statusCode == 410) {
                System.out.println("url is NOT valid!");
            } else {
                System.out.println("received error code : " + statusCode);
            }

        } catch (Exception E) { // any exception indicates attempted connection
            // via an invalid link.
            System.out.println("general Exception");
        }



    }


    private void CourtesyPause() {
        try {
            Thread.sleep(3000L);// courtesy pause before attempting download
        } catch(Exception e) {
            System.out.print("courtesy thread sleep exception thrown.\r\n");
        }
    } // CourtesyPause


    private void StartErrorLog() {
        ErrorLog = new CrawlerErrorLogger(this.dataInjector, this.statusMonitor);
    }


    private void printToExcelLog(String text) {
        try {
            excelOutput.print(text);
        } catch (Exception e) {
            System.out.print("IO Exception thrown on Excel upload log!\r\n");
            System.out.print(e.getMessage()+"\r\n");
            e.printStackTrace();
        }
    }


    public static Map<String, String> extractInfo(final String fileName) throws IOException, SAXException, TikaException {
        final BodyContentHandler handler = new BodyContentHandler(-1);
        return new GrobidRESTParser().parse(new File(fileName).getAbsolutePath(), handler, new Metadata(), new ParseContext());
    }
} // CLT_Spider Class