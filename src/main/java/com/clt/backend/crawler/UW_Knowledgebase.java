package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

import java.sql.*;
import java.lang.String;
import java.util.Calendar;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.json.simple.JSONObject;

import com.clt.restlayer.dao.KnowledgeBase_Repository;
import com.clt.restlayer.dao.ErrorLogRepository;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Storage and manipulation class for KnowledgeBase data elements.
 * <p>
 * Methods in this class designed facilitate arbitration between an existing
 * link and a data update, be it from a manual update via the excel interface,
 * or from the crawler revisiting a link and needing to revise or update it.
 * code modified 31-October-2019
 * </p>
 * @author Ed Thomas
 * @version 1.0, 3-October-2019
 * @TODO: 9/1/20 Need to integrate the save functions with the datainjector
 */

public class UW_Knowledgebase {
    private int linkID;
    private crawlerURL url;
    private String linkTitle;
    private String linkType;
    private String category;
    private String synopsis;
    private String authors;
    private String keywordList;
    private Date discovered;
    private Date lastExplored;
    private String year;
    private int keywordCount;
    private int status;
    private int level;
    private boolean goLive;
    private boolean isRelevant;
    private Keywords keywords;
    private boolean loadedLink;
    private boolean seededLink;
    private String secondaryCategory;
    private JSONObject metadata;

    private static int TITLE_MAX_LENGTH = 256;
    private static int SYNOPSIS_MAX_LENGTH = 1024;
    private static int KEYWORDS_MAX_LENGTH = 256;
    private static int YEAR_MAX_LENGTH = 8;
    private static int AUTHORS_MAX_LENGTH = 256;

    private CrawlerControl control;
    private spiderData spiderDB;
    private ObjectMapper mapper;

    static final int MAX_URL_LENGTH = 512;

    //@Autowired
    //private KnowledgeBase_Repository KMS_Repo;

    //@Autowired
    //private ErrorLogRepository ERR_Repo;

    /**
     * Default creator method for an UrbanWood Knowledge database entry.
     * <p>
     * When the ID number of the link is supplied to the creator, a
     * instantiation of the class is created and the contents of the link
     * identified by the id number loaded into the class variables.
     * </p>
     * @param ID number of database entry
     * @param con CrawlerControl
     * @param d SpiderData
     * @since version 1
     */
    UW_Knowledgebase(int ID, CrawlerControl con, spiderData d) {
        this.linkID = ID;
        this.control = con;
        this.spiderDB = d;
        this.level = 0;
        this.status = 0;
        this.keywordCount = 0;
        this.linkTitle = null;
        this.linkType = "Unclassified/Other";
        this.category = "Other";
        this.secondaryCategory = null;
        this.metadata = null;
        this.synopsis = null;
        this.authors = null;
        this.keywordList = null;
        this.year = null;
        this.discovered = null;
        this.lastExplored = null;
        this.goLive = false;
        this.isRelevant = false;
        this.seededLink = false;

        keywords = new Keywords(this.control, this.spiderDB);

        load();
        loadedLink = true;
        mapper = new ObjectMapper();
    }


    UW_Knowledgebase(crawlerURL URL, CrawlerControl con, spiderData d) {
        this.control = con;
        this.spiderDB = d;
        this.url = URL;
        this.linkID = -1;
        this.level = 0;
        this.status = 0;
        this.keywordCount = 0;
        this.linkTitle = " ";
        this.linkType = "Unclassified/Other";
        this.category = "Other";
        this.secondaryCategory = null;
        this.metadata = null;
        this.synopsis = null;
        this.authors = null;
        this.keywordList = null;
        this.year = null;
        this.discovered = null;
        this.lastExplored = null;
        this.goLive = false;
        this.seededLink = false;
        keywords = new Keywords(this.control, this.spiderDB);
        loadedLink = false;
        mapper = new ObjectMapper();
    }

    public UW_Knowledgebase(CrawlerControl con, spiderData d) {
        this.control = con;
        this.spiderDB = d;
        this.url = null;
        this.linkID = -1;
        this.level = 0;
        this.status = 0;
        this.keywordCount = 0;
        this.linkTitle = " ";
        this.linkType = "Unclassified/Other";
        this.category = "Other";
        this.secondaryCategory = null;
        this.metadata = null;
        this.synopsis = null;
        this.authors = null;
        this.keywordList = null;
        this.year = null;
        this.discovered = null;
        this.lastExplored = null;
        this.goLive = false;
        this.seededLink = false;
        keywords = new Keywords(this.control, this.spiderDB);
        loadedLink = false;
        mapper = new ObjectMapper();
    }

    public void printDataLink() {
        System.out.print("UW_Knowledgebase--------------------------------------------------\r\n");
        System.out.format("LinkID: %d  Status: %3d isLive?: %B\r\n", linkID, status, goLive);
        System.out.format("KeywordCount: %3d   linkLevel: %2d \r\n", keywordCount, level);
        System.out.format("Discovered: %s   Last Explored: %s\r\n", discovered, lastExplored);
        System.out.format("Year Published: %4s\r\n", year);
        System.out.format("Category: %s   Type: %s\r\n", category, linkType);
        System.out.format("mainURL: %s\r\n", url.getMainURL());
        System.out.format("linkURL: %s\r\n", url.getURL());
        System.out.format("Title: %s\r\n", linkTitle);
        System.out.format("Authors: %s\r\n", authors);
        System.out.format("Keyword List %s\r\n", keywordList);
        System.out.format("Abstract: %s\r\n", synopsis);
        System.out.print("-----------------------------------------------------------------\r\n");
    } // printDataLink


    /**
     * Stores the information currently contained in the class for the knowledgebase link.  If the
     * URL already exists, then the method updates the existing data. This method is a simplified
     * gateway to saving when adminoveride is false, or we do not care about the admin over-ride status.
     *
     * @version 1.0, 22-October-2019
     * @return (INT) identification of data link, or 0 if it was passed an invalid link type, or
     * -1 if an error was encountered
     */
    public int save() {
        return save(false);
    }

    /**
     * Stores the information currently contained in the class for the KnowledgeBase link.  If the
     * URL already exists, then the method updates the existing data.
     * Need to merge out the excel data data arbitration out into a separate method, and use
     * the storelink method ONLY for storing the link.
     *
     * @Version 1.0, 4-October-2019
     * @return (INT) identification of data link, or 0 if it was passed an invalid link type, or
     * -1 if an error was encountered
     */
    public int save(boolean adminOveride) {
        if (url.getURL().length() > MAX_URL_LENGTH) {
            control.getLogger().WriteErrMsg(null, cleanString(url.getURL(), 256), linkID, "Save: URL too long, exceeds 512 characters.",
                    "This URL record was not stored!", false);
            return -1;
        }

        if (discovered == null)
            setDiscovered();

        if (level > control.getMAX_TRAVERSE_DEPTH()) {
            control.getMonitor().appendToProcessLog("Not saved:  Max traverse Depth Exceeded");
            return 0;
        }

        if (url.isInvalidResource()) {
            control.getMonitor().appendToProcessLog("Not saved:  URL is an invalid resource file type");
            return 0;
        }

        if (url.isMailTo()) {
            control.getMonitor().appendToProcessLog("Not saved:  URL is a mailTo link");
            return 0;
        }

        if (url.getURL().contains("@")) {
            control.getMonitor().appendToProcessLog("Not saved:  URL contained @");
            return 0;
        }

        if (adminOveride == true) { // default relevancy & goLive to true for user-supplied data
            goLive = true;
        }

        linkTitle = cleanString(linkTitle, TITLE_MAX_LENGTH);
        if (synopsis == null) // trap null synopsis field and update
            synopsis = "";
        synopsis = cleanString(synopsis, SYNOPSIS_MAX_LENGTH);

        keywordList = cleanString(keywordList, KEYWORDS_MAX_LENGTH);
        authors = cleanString(authors, AUTHORS_MAX_LENGTH);
        year = cleanString(year, YEAR_MAX_LENGTH);

        /*
         *  if title empty, but substring has content, use first part of substring
         *  to form a makeshift title.
         */
        System.out.println("title: <<"+linkTitle+">>");
        System.out.println("synopsis: <<"+synopsis+">>");
        try {
            if (linkTitle.length() < 5 && synopsis.length() > 20) {
                int len = synopsis.length();
                if (len > 40)
                    len = 40;
                linkTitle = synopsis.substring(0, len);
            }
        } catch (Exception e) {
            control.getMonitor().appendToProcessLog("LinkTitle length exception encountered");
        }

        keywordCount = keywords.getKeywordCount() + keywords.getSpeciesCount();
        if (keywordList != null & keywordCount > 0)
            keywordList = keywords.buildKeywordList();

        if (this.category != "Other" && this.category != "undetermined" &&
                this.keywordCount >= 3)
            this.isRelevant = true;

        if (this.isRelevant == true) {
            System.out.println("isRelevant = true");
        } else {
            System.out.println("isRelevant = false");
        }

        // fail-safe, if no linkID yet, then it is a new link
        if (this.linkID < 100) { // get linkID if missing
            control.getMonitor().appendToProcessLog("WARNING UW_Knowledgebase.save LinkID not assigned! "+linkID+" \n");
            this.linkID = this.getNewLinkID();
        }

        if (this.url.getURL().endsWith("/")) {
            control.getMonitor().appendToProcessLog("Save: URL ends with slash: "+ this.url.getURL());
            url.standardizeURL();
            if (!this.url.getURL().endsWith("/"))
                control.getMonitor().appendToProcessLog("FIXED!\n");
        }

        try {
            if (this.url.getURL().endsWith("/"))
                throw new URL_ProcessException("URL encountered with trailing slash before save:");

            if (!isExistingLink()) {
                control.getMonitor().appendToProcessLog("\nSaving Existing Link\n");
                this.control.getDataInjector().saveLink(linkID, url.getMainURL(), url.getURL(), this.linkTitle, synopsis, level,
                        this.secondaryCategory, this.discovered, this.lastExplored, keywordCount, status,
                        keywordList, authors, category, goLive, isRelevant, this.linkType, year);
            } else {
                control.getMonitor().appendToProcessLog("\nSaving New Link\n");
                this.control.getDataInjector().updateLink(linkID, url.getMainURL(), url.getURL(), this.linkTitle, synopsis, level,
                        this.secondaryCategory, this.discovered, this.lastExplored, keywordCount, status,
                        keywordList, authors, category, goLive, isRelevant, this.linkType, year);
            }
        } catch (URL_ProcessException e) {
            control.getMonitor().appendToProcessLog("TRAILING SLASH ERROR!\n");
            control.getMonitor().appendToProcessLog("ERROR LINK " + linkID + " " + url.getURL()+"\n");
            this.printDataLink();
            e.printStackTrace();
            return -1;
        }

        if (!keywords.delete(linkID)) {
            control.getMonitor().appendToErrorLog("Error occurred in UW_knowledgebase.save when attempting to delete old keyword linkages.");
        }

        if (!keywords.save(linkID)) {
            control.getMonitor().appendToErrorLog("Error occurred in UW_knowledgebase.save when attempting to save keyword linkages.");
        }

        control.getMonitor().appendToProcessLog("LINK " + linkID + " UPDATED to Database!\n");

        return linkID;
    } // save


    /**
     * Searches the database for the URL specified in the class variable and returns the linkID for the URL.
     * If not found, it returns -1.
     *
     * @since version 1.0 18-October-2019
     * @return int linkID or -1 if not found
     */
    int findLinkID() {
        PreparedStatement st;
        ResultSet rs;
        Connection connection = control.getMySQLConnect().getConnection();
        String query = "SELECT linkID FROM KnowledgeBase where linkURL = ?";

        String URL = getURL().getURL();

        //System.out.println("findlinkID:: searching for <<"+URL+">>");

        try {
            st = connection.prepareStatement(query);
            st.setString(1, url.getURL());
            rs = st.executeQuery();
            rs.next();

            linkID = rs.getInt(1);

            st.close();
        } catch (Exception ignore) {
            //System.out.println(ignore.getMessage());
            //ignore.printStackTrace();
            linkID = -1;
        } // try/catch block

       if (linkID == -1) { // test for aliases for a comprehensive search
           int result = -1;
           String[] testURL = new String[3];
           String idQuery = "SELECT linkid FROM KnowledgeBase where linkURL = ? or " +
                   "linkURL = ? or linkURL = ?";

           if (URL.startsWith("https://www.")) {
               testURL[0] = URL.replace("https://www.", "http://www.");
               testURL[1] = URL.replace("https://www.", "http://");
               testURL[2] = URL.replace("https://www.", "https://");
           } else if (URL.startsWith("http://www.")) {
               testURL[0] = URL.replace("http://www.", "https://www.");
               testURL[1] = URL.replace("http://www.", "http://");
               testURL[2] = URL.replace("http://www.", "https://");
           } else if (URL.startsWith("http://")) {
               testURL[0] = URL.replace("http://", "http://www.");
               testURL[1] = URL.replace("http://", "https://");
               testURL[2] = URL.replace("http://", "https://www.");
           } else if (URL.startsWith("https://")) {
               testURL[0] = URL.replace("https://", "http://www.");
               testURL[1] = URL.replace("https://", "http://");
               testURL[2] = URL.replace("https://", "https://www.");
           } else {
               return -1; // URL pattern is unknown, do not process/test further.
           }

           try {
               st = connection.prepareStatement(idQuery);
               st.setString(1, testURL[0]);
               st.setString(2, testURL[1]);
               st.setString(3, testURL[2]);
               rs = st.executeQuery();
               rs.next();
               result = rs.getInt(1);
               if (result >= 100) {
                   linkID = result;
                   System.out.println("getlinkID:: FOUND"+URL);
               }
               st.close();
           } catch (Exception ignore) {
               //System.out.println("IsDuplicateLink exception fired!");
               //return false;
           }
       } // linkid == -1

        return linkID;
    } // getLinkID

    /**
     * isDuplicatedRedirectedURL: determines if the url after redirection already exists in the
     *     database.  If it does, then additional operations will be required.
     * @since 10-August-2022
     * @return int link number of the duplicated link, if found in the knowledgebase.
     */
    public int isDuplicatedRedirectedURL() {
        PreparedStatement st;
        ResultSet rs;
        int dupLinkID;
        Connection connection = control.getMySQLConnect().getConnection();
        String query = "SELECT linkID FROM KnowledgeBase where linkURL = ?";

        String URL = getURL().getURL();

        System.out.println("isDuplicatedRedirectedURL:: searching for <<"+URL+">>");

        try {
            st = connection.prepareStatement(query);
            st.setString(1, url.getURL());
            rs = st.executeQuery();
            rs.next();

            dupLinkID = rs.getInt(1);

            st.close();
        } catch (Exception ignore) {
            // An exception indicates a zero length search block. Which means the
            // redirected link is not duplicated.
            return 0;
        } // try/catch block

        System.out.println("URL is duplicated at linkID = "+linkID);

        return dupLinkID;
    } // isDuplicatedRedirectedURL


    public boolean saveRedirectedDuplicateStatus() {
        try {
            Connection connection = control.getMySQLConnect().getConnection();
            String update = "update KnowledgeBase set status = 60 where linkID = ?";

            PreparedStatement prepStmt = connection.prepareStatement(update);
            prepStmt.setInt(1, linkID);
            prepStmt.executeUpdate();
            prepStmt.close();
        } catch (Exception e) {
            control.getMonitor().appendToProcessLog("ERROR updating status of link to 60 (REDIRECTED_DUPLICATE)");
            return true;
        }

        return false;
    } // saveRedirectedDuplicateStatus

    /**
     * Get the next available link number
     * <p>
     * Determines the next available ID number from the KnowledgeBaseIDTrack table for a new data link,
     * then updates the KnowledgeBaseIDTrack table.
     * </p>
     * @returns int linkID or 0 if error prevented operation
     */
    public int getNewLinkID() {
        int LinkID=-1, UpdateLinkID;
        Statement st;
        Connection connection = control.getMySQLConnect().getConnection();
        String startTransaction = "START TRANSACTION";
        String query = "SELECT id FROM KnowledgeBaseIDTrack FOR UPDATE";
        String update = "update KnowledgeBaseIDTrack set id = ? where id = ?";
        String commitTransaction = "COMMIT";

        // deny requests for a new linkID when a valid linkID is already assigned
        if (this.linkID > 100) {
            control.getMonitor().appendToProcessLog("Link already assigned a valid ID number!");
            control.getMonitor().appendToProcessLog("Existing linkID returned to calling method.");

            return this.linkID;
        }


        try {
            st = connection.createStatement();
            st.executeQuery(startTransaction);
            st.close();

            st = connection.createStatement(); // create the java statement
            ResultSet rsa = st.executeQuery(query); // execute the query, and get a java resultset
            rsa.next();
            LinkID = rsa.getInt(1);
            st.close();

            // Now update the serial number
            PreparedStatement prepStmt = connection.prepareStatement(update);
            UpdateLinkID = LinkID + 1;
            prepStmt.setInt(1, UpdateLinkID);
            prepStmt.setInt(2, LinkID);
            prepStmt.executeUpdate();
            prepStmt.close();

            st = connection.createStatement();
            st.executeQuery(commitTransaction);
            st.close();
        } catch (Exception e) {
            control.getMonitor().appendToErrorLog("ERROR during URL SerialNumber query and update!\r\n");
            control.getMonitor().appendToErrorLog("General Exception: " + e.getMessage() + "\r\n");
            control.getLogger().WriteErrMsg(e, "URL not available! ", 0,
                    "getNewLinkID (Error) Unable to create new linkID!", " ", true);
        }

        this.linkID = LinkID;

        return LinkID;
    } // getNewLinkID


    /**
     * Class method arbitrates among the data contained in the class variables and data supplied from
     * crawling a link, and data supplied by the administrator via an Excel file. If data is
     * available from the administrator, it has preference and will replace any comparable data currently
     * possessed by the class.  If new data has been crawled, it will replace any missing data in the
     * class.  Crawled data will not replace any existing data, due to the possibility of over-writing
     * data that has been edited and possibly supplied by the admin in an earlier session.
     *
     * @since 1.0 9-October-2019
     * @author Ed Thomas
     */
    void DataArbitration(ExcelImport excelData, Map<String, String> infoMap) {
        String infoTitle = null, excelTitle = null;
        String infoAuthors = null, excelAuthors = null;
        String infoSummary = null, excelSummary = null;
        String infoKeywords = null, excelKeywords = null;
        String excelType = null, excelYear = null, excelCategory = null;

        /*
         * Retrieve data elements from the admin/excel upload, if available.
         */
        if (excelData != null) {
            excelTitle = excelData.getLinkTitle();
            excelAuthors = excelData.getAuthors();
            excelSummary = excelData.getSummary();
            excelKeywords = excelData.getKeywords();
            excelYear = excelData.getYear();
            excelType = excelData.getResourceType();
            excelCategory = excelData.getCategory();

            //But, we don't require all fields in the excel file to be popluated.
            //So, we need to test for empty fields...
            if (excelTitle.length() <= 2) excelTitle = null;
            if (excelCategory.length() <= 2) excelCategory = null;
            if (excelAuthors.length() <= 2) excelAuthors = null;
            if (excelSummary.length() <= 2) excelSummary = null;
            if (excelKeywords.length() <= 2) excelKeywords = null;
            if (excelYear.length() <= 2) excelYear = null;
            if (excelType.length() <= 2) excelType = null;
        }

        /*
         * Retrieve data discovered by the grobid/crawl from the infoMap data structure
         */
        if (infoMap != null) {
            if (infoMap.containsKey("Title")) infoTitle = infoMap.get("Title");
            if (infoMap.containsKey("Abstract")) infoSummary = infoMap.get("Abstract");
            if (infoMap.containsKey("Keywords")) infoKeywords = infoMap.get("Keywords");
            if (infoMap.containsKey("Authors")) infoAuthors = infoMap.get("Authors");

            if (infoSummary != null)
                if (infoSummary.length() < 4) infoSummary = null;
        } // check for infoMap data

        /*
         * Now that that the data elements are loaded, arbitrate giving the excel
         * data highest priority, then the infoMap sourced data, and the crawled
         * data has the lowest priority.
         *
         * Note, in several cases, not all data sources supply each data type.
         */

        this.linkTitle = arbitrate(excelTitle, infoTitle, linkTitle);
        this.category = arbitrate(excelCategory, null, category);
        this.year = arbitrate(excelYear, null, year);
        this.linkType = arbitrate(excelType, null, linkType);
        this.authors = arbitrate(excelAuthors, infoAuthors, authors);
        this.synopsis = arbitrate(excelSummary, infoSummary, synopsis);
        this.keywordList = keywordArbitrate(excelKeywords, infoKeywords, keywordList);


        if (this.linkType == null) // unless otherwise specified, default link type is other
            this.linkType = "Unclassified/Other"; // Unclassified/Other Code

        if (this.category == null) // unless otherwise specified, default category is other
            this.category = "Other";
    } //DataArbitration


    /**
     * If data present from an excel file, then the excel data is used. if no excel data
     * and both existing and grobid, then the newest data (grobid sourced) is used.
     * <p>
     * Where:
     * excel = data loaded from the excel file
     * existing = data for a pre-existing link stored in the DB
     * info = data gleaned from the web page/ pdf/ resource via the grobid server
     * crawl = data from processing the html page via the jsoup methods  method: arbitrate
     *
     * @param excel    data element uploaded by admin via excel interface
     * @param grobid   data element discovered by the grobid server
     * @param existing existing class data element
     * @returns String data element that was deemed most significant/most valuable from
     * the data element aguments.
     * @since Version 0.5, 24 April 2018
     */
    String arbitrate(String excel, String grobid, String existing) {
        String selected;

        if (excel != null) {    // data from the excel load has the highest priority
            selected = excel;
        } else {
            if (grobid != null) { // data from the grobid infomap has the next highest
                selected = grobid;
            } else {
                if (existing != null) {
                    selected = existing;
                } else {
                    selected = null;
                }
            } // grobid != null
        } // excel != null

        return selected;
    } // arbitrate


    /**
     * If data present from an excel file, then the excel data is used. if no excel data
     * and both existing and grobid, then the newest data (grobid sourced) is used.
     * <p>
     * Where:
     * excel = data loaded from the excel file
     * existing = data for a pre-existing link stored in the DB
     * grobid = data gleaned from the web page/ pdf/ resource via the grobid server
     *
     * @param excel    data element uploaded by admin via excel interface
     * @param grobid   data element discovered by the grobid server
     * @param existing existing class data element
     * @returns Integer data element that was deemed most significant/most valuable from
     * the data element aguments.
     * @since Version 0.5, 24 April 2018
     */
    private int arbitrate(int excel, int grobid, int existing) {
        int selected = 0;

        if (excel != 0) {    // data from the excel load has the highest priority
            selected = excel;
        } else {
            if (grobid != 0) { // data from the grobid infomap has the next highest
                selected = grobid;
            } else {
                if (existing != 0) {
                    selected = existing;
                } else {
                    selected = 0;
                }
            } // grobid != null
        } // excel != null

        return selected;
    } // arbitrate


    /**
     * Method to test that an existing data element does not exist, and to replace it with data from
     * the current web crawl.  The main purpose of this method is to ensure that a new, null data
     * element does not over-write an existing element.
     * <p>
     * Where:
     * existing = data for a pre-existing link stored in the DB
     * crawl = data from processing the html page via the jsoup methods  method: arbitrate
     * </p>
     * @param existing pre-existing string data element currently stored in DB.
     * @param crawled  data element discovered during crawl
     * @returns String data element that was deemed most significant/most valuable from the data element aguments.
     * @since Version 1.0, 9-October-20-2019
     */
    private String arbitrate(String existing, String crawled) {
        String selected = null;

        if (existing == null || existing.length() < 2)
            selected = crawled;

        return selected;
    }

    /**
     * Keyword arbitration methods that selects the keyword string that  contains
     * the most keywords (based on keyword length).  Could alternatively be based
     * on occurrences of the delimeter string '--'.
     *
     * @param excel    list of keywords from excel upload, null if not available
     * @param grobid   list of keywords from the grobid processor
     * @param existing list of keywords associated with the mySQL stored link.
     * @returns String list of of keywords contained in the web resource from the highest
     * @since version 0.5, 24 April 2018
     */
    private String keywordArbitrate(String excel, String grobid, String existing) {
        // Ensure that none of the keyword strings are null.
        if (excel == null) excel = " ";
        if (existing == null) existing = " ";
        if (grobid == null) grobid = " ";

        String selected = existing;

        if (excel.length() > existing.length())
            selected = excel;
        else if (grobid.length() > selected.length())
            selected = grobid;

        return selected;
    } // keywordArbitrate


    /**
     * loads the data elements from the mysql database for the link whose linkID is contained in the class variable. If
     * an exception is encountered, false is returned and an error message logged and sent to std out.
     *
     * @return boolean true upon success, false if errors encountered that prevented completion of the load operation.
     * @Since Version 1.0, 16-October-2019
     */
    boolean load() {
        String linkQuery = "Select linkURL, linkTitle, discovered, lastExplored," +
                "keywordCount, status, level, " +
                "category, synopsis, authors, keywords, goLive, linkType," +
                "year from KnowledgeBase where linkID = ?";

        try {
            Connection connection = control.getMySQLConnect().getConnection();
            PreparedStatement st = connection.prepareStatement(linkQuery);
            st.setInt(1, linkID);
            ResultSet rs = st.executeQuery();

            if (rs.next()) {
                url = new crawlerURL(rs.getString(1), spiderDB, control);
                linkTitle = rs.getString(2);
                discovered = rs.getDate(3);
                lastExplored = rs.getDate(4);
                keywordCount = rs.getInt(5);
                status = rs.getInt(6);
                level = rs.getInt(7);
                category = rs.getString(8);
                synopsis = rs.getString(9);
                authors = rs.getString(10);
                keywordList = rs.getString(11);
                goLive = rs.getBoolean(12);
                linkType = rs.getString(13);
                year = rs.getString(14);
                keywords.load(linkID);
                loadedLink = true;
            } else {
                this.level = 0;
                this.status = 0;
                this.keywordCount = 0;
                this.linkTitle = null;
                this.url = null;
                this.linkType = "Unclassified/Other";
                this.category = "Other";
                this.synopsis = null;
                this.authors = null;
                this.keywordList = null;
                this.year = null;
                this.discovered = null;
                this.lastExplored = null;
                this.goLive = false;

                System.out.println("UW_Knowledgebase.loadLink: No information found for knowledgebase link" + linkID);
                control.getLogger().WriteErrMsg(null, " ", linkID, "UW_Knowledgebase.loadLink: MYSQL data retrieval failed.",
                        "No information found for specified linkID!", true);
            }
            st.close();
        } catch (java.sql.SQLException e) {
            System.out.println("UW_Knowledgebase.loadLink:  MYSQL Error data retrieval failed for knowledgebase link!" + linkID);
            control.getLogger().WriteErrMsg(e, " ", linkID, "UW_Knowledgebase.loadLink: MYSQL data retrieval failed ",
                    "for specified knowledgebase link.", true);
            return false;
        } catch (Exception e) {
            control.getMonitor().appendToErrorLog(e.getMessage()+"\n");
            e.printStackTrace();
        }

        return true;
    } // load


    /**
     * Deletes the data element from the mysql database for the record whose linkID is contained in the class variable. If
     * an exception is encountered, false is returned and an error message logged and sent to std out.
     *
     * @return boolean, true if the deletion was successful, false if errors were encountered
     * @todo add connect delete action referrals to/from this link.
     * @since version 1.0, modified: 16-October-2019
     */
    boolean delete() {
        PreparedStatement st;
        Connection connection = control.getMySQLConnect().getConnection();
        String IL_Delete = "delete from KnowledgeBase where linkID=? and goLive is false";

        try {
            st = connection.prepareStatement(IL_Delete);
            st.setInt(1, linkID);
            st.execute();
            st.close();
        } catch (java.sql.SQLException s) {
            // do nothing
        } catch (Exception e) {
            control.getLogger().WriteErrMsg(e, null, linkID, "deleteInfoLink (ERROR) General exception encountered while deleting",
                    "KnowledgeBase record for specified linkID!", true);
            return false;
        } // try / catch

        keywords.delete(linkID);
        deleteReferrerLinkage(linkID);

        return true;
    }


    /**
     * Remove referral links for a link
     * <p>
     *    Removes the linkages to the link specified in the parameter list from the ReferrerTrack
     *    table.  Code last modified, 26-May-2020.
     * </p>
     * @since Version 1
     * @param linkID integer identification number of link whose connections are to be deleted
     */
    void deleteReferrerLinkage(int linkID) {
        PreparedStatement st;
        Connection connection = control.getMySQLConnect().getConnection();
        String RT_Dest_Delete = "delete from ReferrerTrack where destID=?";

        try {
            st = connection.prepareStatement(RT_Dest_Delete);
            st.setInt(1, linkID);
            st.execute();
            st.close();
        } catch (Exception e) {
            control.getLogger().WriteErrMsg(e, null, linkID, "deleteReferrerLinkage (ERROR) General exception encountered while deleting",
                    "referrer links for specified linkID! (destID Delete)", true);
        } // try / catch
    } // deleteReferrerLinkage


    /**
     * Method removes all single and double quote marks from the text as well as any trailing whitespace.
     * The method then truncates the string to length required (second parameter)
     *
     * @author Ed Thomas
     * @since version 1.0
     * @param s String to be truncated
     * @param length integer indicated the target length of the string after truncation
     * @return string containing the input string s truncated to the specified length
     */
    private String cleanString(String s, int length) {
        String Cleaned;

        if (s != null) {// trap null strings
            Cleaned = s.replace("\\", " ");
            Cleaned = Cleaned.replace("'", " ");
            Cleaned = Cleaned.trim();
            Cleaned = Cleaned.substring(0, Integer.min(length, Cleaned.length()));
        } else {
            Cleaned = null;
        }
        return Cleaned;
    } // cleanString


    /**
     * determines if a link was last explored more than the maximum number of days a link is permitted to go, without
     * being verified/checked.  The number of days to live is controlled by the CrawlerControl class variable
     * DAYS_TO_LIVE.
     *
     * @return boolean: true if the links information and/or access has expired, false otherwise
     */
    public boolean isExpired(){
        if (lastExplored == null)
            return false;

        Calendar calendar = Calendar.getInstance();
        java.util.Date todaysDate = new java.util.Date(calendar.getTime().getTime());
        long diffInMillies = todaysDate.getTime() - lastExplored.getTime();
        long days = TimeUnit.DAYS.convert(diffInMillies, TimeUnit.MILLISECONDS);

        if (days >=  control.getDAYS_TO_LIVE())
            return true;

        return false;
    }

    /**
     * If a link is not accessible, rather than delete the link, a status variable is
     * set to indicate the link failure.  On subsequent visits to the link, if the link
     * is still un-accessible, the status variable is upgraded a max of 2 more times.
     * If it remains un-accessible at the end of 2 status upgrades, the link is deleted.
     * Important to have at least 3 days between each status check.
     */
    void updateFailureStatus() {
        int failLevel;
        java.util.Date todaysDate;
        long days, diffInMillies;

        if (linkID < 100) // make sure we are processing a valid linkID!
            return;

        if (status == this.control.EXPIRED_LIVE_LINK) // if link was previously marked as a
            return;                                   // terminally expired live link, return/ignore.

        // check the date
        Calendar calendar = Calendar.getInstance();
        todaysDate = new java.util.Date(calendar.getTime().getTime());
        if (lastExplored != null) {
            diffInMillies = todaysDate.getTime() - lastExplored.getTime();
            days = TimeUnit.DAYS.convert(diffInMillies, TimeUnit.MILLISECONDS);
        } else {
            days = 10;
        }

        if (days < this.control.MIN_STATUS_FAIL_CHECK_DAYS) // Not enough time has passed since the link was checked.
            return;

        /*
         * Determine the fail level of the link and the orginal status code
         * before failure.
         */
        failLevel = status / 100;
        //statusCode = status - failLevel * 100;
        updateLastExplored();

        if (failLevel >= 2) {
            /*  link has been in failure status for at least 3 checks (including this check)
             *  with a minimum of MIN_STATUS_FAIL_CHECK_DAYS between each check.
             */
            // do a different action depending on whether the link was live or not.
            if (goLive) {
                status = control.EXPIRED_LIVE_LINK;
                this.save();
            } else {
                delete(); // if not a "live" link delete it
            }
            return;
        } // failLevel >=2

        //Increment the failLevel;

        status += 100; // add 100 to status to go to the next failure level
        this.save();
    } // updateFailureStatus


    /**
     *  Test for duplicated link using linkID
     * <p>
     *    Queries the Knowledgebase table to determine if a link with the same linkID is already
     *    stored in the database.
     * </p>
     * @param linkID integer identifier to search in linkID
     * @return boolean true if link is already in the database, false otherwise
     */
    public boolean isDuplicateLink(int linkID) {
        boolean isDuplicate = false;
        PreparedStatement st;
        ResultSet rs;
        Connection connection = control.getMySQLConnect().getConnection();
        String query = "SELECT COUNT(*) FROM KnowledgeBase where linkID = ?";

        try {
            st = connection.prepareStatement(query);
            st.setInt(1, linkID);
            rs = st.executeQuery();
            rs.next();
            if (rs.getInt(1) >= 1)
                isDuplicate = true;
            st.close();
        } catch (Exception ignore) {
            return false;
        }

        return isDuplicate;
    } // isDuplicateLink(int)


    /**
     * Tests to see if the url path already exists in the database.  This method is used to test newly
     * created urls against the contents of the database.
     *
     * @return boolean, true if link is already in the database, false if the link is not in the database.
     */
    boolean isDuplicateLink() {
        return isDuplicateLink(this.url.getURL());
    }


    /**
     * Determines if the URL in the argument list already exists in the Urban Wood Knowledgebase table.
     * arguments: (String) url to be queried to test for duplication in CLT_KB
     * @return boolean true if link is already in the database, false otherwise.
     */
    boolean isDuplicateLink(String URL) {
        PreparedStatement st;
        ResultSet rs;
        Connection connection = control.getMySQLConnect().getConnection();
        boolean isDuplicate = false;
        String query = "SELECT COUNT(*) FROM KnowledgeBase where linkURL = ?";
        String query2 = "SELECT COUNT(*) FROM KnowledgeBase where linkURL = ? or " +
                "linkURL = ? or linkURL = ?";
        String[] testURL = new String[3];
        int result;

        //System.out.println("isDuplicate Test...");

        /*
         * If the URL is null, then return true. This will prevent the URL from being stored
         */
        if (URL == null)
            return true;

        try {
            st = connection.prepareStatement(query);
            st.setString(1, URL);
            rs = st.executeQuery();
            rs.next();
            result = rs.getInt(1);
            if (result >= 1) {
                isDuplicate = true;
                //System.out.println("FOUND"+URL);
            }
            st.close();
        } catch (Exception ignore) {
            //System.out.println("IsDuplicateLink exception fired!");
            return false;
        }

        if (!isDuplicate) {
            if (URL.startsWith("https://www.")) {
                testURL[0] = URL.replace("https://www.", "http://www.");
                testURL[1] = URL.replace("https://www.", "http://");
                testURL[2] = URL.replace("https://www.", "https://");
            } else if (URL.startsWith("http://www.")) {
                testURL[0] = URL.replace("http://www.", "https://www.");
                testURL[1] = URL.replace("http://www.", "http://");
                testURL[2] = URL.replace("http://www.", "https://");
            } else if (URL.startsWith("http://")) {
                testURL[0] = URL.replace("http://", "http://www.");
                testURL[1] = URL.replace("http://", "https://");
                testURL[2] = URL.replace("http://", "https://www.");
            } else if (URL.startsWith("https://")) {
                testURL[0] = URL.replace("https://", "http://www.");
                testURL[1] = URL.replace("https://", "http://");
                testURL[2] = URL.replace("https://", "https://www.");
            } else {
                return isDuplicate; // URL pattern is unknown, do not process/test further.
            }

            try {
                st = connection.prepareStatement(query2);
                st.setString(1, testURL[0]);
                st.setString(2, testURL[1]);
                st.setString(3, testURL[2]);
                rs = st.executeQuery();
                rs.next();
                result = rs.getInt(1);
                if (result >= 1) {
                    isDuplicate = true;
                    //System.out.println("FOUND"+URL);
                }
                st.close();
            } catch (Exception ignore) {
                //System.out.println("IsDuplicateLink exception fired!");
                //return false;
            }
        } //

        return isDuplicate;
    } // isDuplicateLink



    /**
     * Checks the linkID field to see if the current link is a newly created one without an assigned linkID, or not.
     *
     * @return boolean false if the link does not have an ID number attached, true if it is an existing link that has
     * been stored in the database.
     */
    public boolean isValidLink() {
        if (linkID < 100)
            return true;

        return false;
    }


    /**
     * Checks the linkID field to see if the current link a link that has an assigned linkID and has already been
     * stored in the mySQL database, or not.
     *
     * @return boolean true if the link does not have an ID number attached, false if it is an existing link that has
     * been stored in the database.
     */
    boolean isExistingLink() {
        if (this.linkID < 100) // ie an invalid or unset linkID
            return false;

        return isDuplicateLink(this.linkID);
    }

    /**
     * Checks the status field of the current link to see if the link has been previously explored and keywords
     * were found during the examination.
     *
     * @return boolean true if the link has been previously explored and keywords were found, false otherwise.
     */
    boolean isExplored() {
        if (status == control.STATUS_EXPLORED_A)
            return true;

        return false;
    }


    int getLinkID() {
        return this.linkID;
    }

    int getLevel() {
        return this.level;
    }

    int getStatus() {
        return this.status;
    }


    crawlerURL getURL() {
        return this.url;
    }

    String getLinkTitle() {
        return this.linkTitle;
    }

    String getLinkType() {
        return this.linkType;
    }

    String getCategory() {
        return this.category;
    }

    String getSynopsis() {
        return this.synopsis;
    }

    String getAuthors() {
        return this.authors;
    }

    /*
    String getKeywordList() {
        return this.keywordList;
    }
   */

    int getKeywordCount() {
        return this.keywordCount;
    }


    Keywords getKeywords() {
        return this.keywords;
    }

    String getYear() {
        return this.year;
    }

    Date getDiscovered() {
        return this.discovered;
    }

    Date getLastExplored() {
        return this.lastExplored;
    }

    boolean getGoLive() {
        return this.goLive;
    }

    boolean isLive() {
        return this.goLive;
    } // alternate method for goLive check

    void setLevel(int l) {
        this.level = l;
    }

    void setStatus(int s) {
        this.status = s;
    }

    void setURL(crawlerURL u) {
        this.url = u;
    }

    void setLinkTitle(String title) {
        this.linkTitle = title;
    }

    public void setLinkType(String type) {
        this.linkType = type;
    }

    void setCategory(String cgry) {
        if (cgry.equalsIgnoreCase("Safety and Health"))
            cgry = "Health and Safety";
        this.category = cgry;
    }

    void setSynopsis(String text) {
        this.synopsis = text;
    }

    void setAuthors(String text) {
        this.authors = text;
    }

    public String getSecondaryCategory() {
        return secondaryCategory;
    }

    public void setSecondaryCategory(String sCgry) {
        if (sCgry.equalsIgnoreCase("Safety and Health"))
            sCgry = "Health and Safety";
        this.secondaryCategory = sCgry;
    }

    public JSONObject getMetadata() {
        return metadata;
    }

    public void setMetadata(JSONObject metadata) {
        this.metadata = metadata;
    }

    /*
    Keywords keywords() {
        return this.keywords;
    }
    */

    String buildKeywordList() {
        this.keywordList = keywords.buildKeywordList();

        return this.keywordList;
    }


    public void setYear(String text) {
        this.year = text;
    }

    /**
     * Sets the discovered time stamp to the present time, if the discovered is null. IE. it is a newly
     * discovered link.
     *
     */
    void setDiscovered() {
        if (discovered == null) {
            Calendar calendar = Calendar.getInstance();
            this.discovered = new Date(calendar.getTime().getTime());
        }
    }

    /**
     * Sets the lastExplored time stamp to the present time. Method provides an easy interface to updating
     * the time the link was last explored by the crawler.
     */
    void updateLastExplored() {
        Calendar calendar = Calendar.getInstance();
        this.lastExplored = new Date(calendar.getTime().getTime());
    }

   /*
    * Sets the lastExplored time stamp to the time supplied in the single parameter.
    * @param explored Date the link was last examined by the crawler
    *
    public void setLastExplored(Date explored) {
        this.lastExplored = explored;
    }
    */

    void setGoLive(boolean live) {
        this.goLive = live;
    }

    void setSeededLink(boolean b) {
        this.seededLink = b;
        if (b) {
            this.goLive = true;
            this.isRelevant = true;
        }
    }


    boolean isSeededLink() {
        return this.seededLink;
    }

} // UW_Knowledgebase