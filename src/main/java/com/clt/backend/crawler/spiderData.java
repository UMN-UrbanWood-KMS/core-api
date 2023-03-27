package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 * container class for search and exclusionary keywords and urls
 * @since version 1, 25-October-2019
 * @// TODO: 10/25/19 Complete class and method documentation
 * @// TODO: 10/25/19 make sure that the class variables are not being accessed directly, suspect bad access form!
 */



import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class spiderData {

    private static final int MAX_SEARCH_KEYWORDS = 500;
    private static final int MAX_EXCLUDE_KEYWORDS = 250;
    private static final int MAX_EXCLUDE_SITES = 1000;
    private static final int MAX_SUB_URL_EXCLUDES = 500;
    private static final int MAX_TLD_CODES = 250;

    String [] excludeKeywords = new String[MAX_EXCLUDE_KEYWORDS];
    String [] excludeSites    = new String[MAX_EXCLUDE_SITES];
    String [] excludeURLS     = new String[MAX_EXCLUDE_SITES];
    String [] searchKeyword   = new String[MAX_SEARCH_KEYWORDS];
    int    [] searchKeyID     = new int[MAX_SEARCH_KEYWORDS];
    private String [] searchSpecies   = new String[MAX_SEARCH_KEYWORDS];
    private int    [] searchSpeciesID = new int[MAX_SEARCH_KEYWORDS];
    String [] TLD_Codes       = new String[MAX_TLD_CODES];
    String [] subURL_Excludes = new String[MAX_SUB_URL_EXCLUDES];


    int         excludeSiteCount, excludeURLCount, subURL_ExcludeCount;
    private int speciesCount, excludeKeywordCount, searchKeywordCount, TLD_Count;
    private ErrorLogger ErrorLog;
    private StatusMonitor statusMonitor;


    /*
     * class constructor
     * modified: 22-October-2018
     * purpose: initializes the data support tables used by the CLT crawler
     */
    public spiderData(CrawlerControl control) {
        this.ErrorLog = control.getLogger();
        this.statusMonitor = control.getMonitor();

        if (updateLibary(statusMonitor)) {
            statusMonitor.appendToProcessLog(searchKeywordCount + " product keywords loaded\n");
            statusMonitor.appendToProcessLog(speciesCount + " tree species names and keywords loaded\n");
            statusMonitor.appendToProcessLog(excludeKeywordCount + " keyword exclusions loaded\n");
            statusMonitor.appendToProcessLog(excludeSiteCount + " site exclusions loaded\n");
            statusMonitor.appendToProcessLog(excludeURLCount + " specified URL exclusions loaded\n");
            statusMonitor.appendToProcessLog(subURL_ExcludeCount + " SUBURL exclusions loaded\n");
            statusMonitor.appendToProcessLog(TLD_Count + " Top Level Domain Country Codes loaded\n");
        } else {
            statusMonitor.appendToErrorLog("Fatal Error: Load of Spider crawl data failed!\n");
            statusMonitor.appendToProcessLog("Fatal Error: Load of Spider crawl data failed!\n");
        }
    } // Constructor


    public String[] getKeywords() {
        return this.searchKeyword;
    }

    int[] getKeyIDs() {
        return this.searchKeyID;
    }


    String[] getSpecies() {
        return this.searchSpecies;
    }

    int[] getSpeciesIDs() {
        return this.searchSpeciesID;
    }

    int getSpeciesCount() {
        return this.speciesCount;
    }

    String[] getExcludeKeywords() {
        return this.excludeKeywords;
    }

    public String[] getSubURL_Excludes() {
        return this.subURL_Excludes;
    }

    public int getSubURL_ExcludeCount() {
        return this.subURL_ExcludeCount;
    }

    int getKeywordCount() {
        return this.searchKeywordCount;
    }

    int getExcludeKeywordCount() {
        return this.excludeKeywordCount;
    }

    /*
     *   method: isTLD
     * modified: 18-January-2108
     *  purpose: Returns true if the urlTLD parameter is a recognized two digit
     *           ICANN recognized top level domain country code.
     */
    boolean isTLD(String urlTLD){
        int i;
        String upperTLD = urlTLD.toUpperCase();

        for (i=0; i<TLD_Count; i++)
            if (upperTLD.equals(TLD_Codes[i])) return true;

        return false;
    } // isTLD


    /*
     *   method: updateLibrary
     * modified: 25-October-2019
     *  purpose: Queries the mysql database and loads the current search and
     *           exclusion keywords and site data.
     *  returns: (Boolean) true upon suceess, false upon failure
     */
    boolean updateLibary(StatusMonitor statusMonitor) {
        mysqlConnect dBaseInit;
        Connection connectionInit;
        Statement st;
        ResultSet rs;

        try {
            String keywordQuery = "Select Keyword FROM ExcludeKeywords";
            String urlQuery = "Select URL from ExcludedSites";
            String searchKeywordQuery = "SELECT keyWord, id FROM Keywords order by id";
            String TLD_Query = "SELECT code from TLD_Country_Codes";
            String urlAvoidQuery = "SELECT URL from ExcludedURL";
            String SubURLExcludeQuery = "Select subURL from ExcludedSubURLS";

            dBaseInit = new mysqlConnect();
            connectionInit = dBaseInit.dbConnect();

            st = connectionInit.createStatement();
            rs = st.executeQuery(keywordQuery);

            excludeKeywordCount = 0;
            while (rs.next() &&
                    excludeKeywordCount < MAX_EXCLUDE_KEYWORDS) { // iterate through the java resultset
                excludeKeywords[excludeKeywordCount] = rs.getString("Keyword");
                excludeKeywordCount++;

                if (excludeKeywordCount == MAX_EXCLUDE_KEYWORDS) {
                    statusMonitor.appendToProcessLog("WARNING!::Maximum exclusion keywords loaded.  Truncating list...\n");
                    ErrorLog.WriteErrMsg(null, null, 0,
                            "WARNING!::Maximum exclusion keywords loaded.  Truncating list...", "", true);
                }
            } // rs.next()
            st.close();


            String speciesQuery = "Select commonName, id from TreeSpecies";
            speciesCount = 0;
            st = connectionInit.createStatement();
            rs = st.executeQuery(speciesQuery);
            while (rs.next() && speciesCount < MAX_SEARCH_KEYWORDS) {
                searchSpecies[speciesCount] = rs.getString(1);
                searchSpeciesID[speciesCount] = rs.getInt(2);
                speciesCount++;

                if (speciesCount == MAX_SEARCH_KEYWORDS) {
                    ErrorLog.WriteErrMsg(null, null, 0,
                            "WARNING!::Maximum tree species keywords loaded.  Truncating list...", "", true);
                }
            } // rs.next()
            st.close();





            st = connectionInit.createStatement();
            rs = st.executeQuery(SubURLExcludeQuery);
            subURL_ExcludeCount = 0;
            while (rs.next() && subURL_ExcludeCount < MAX_SUB_URL_EXCLUDES) {
                subURL_Excludes[subURL_ExcludeCount] = rs.getString("subURL");
                subURL_ExcludeCount++;

                if (subURL_ExcludeCount == MAX_SUB_URL_EXCLUDES) {
                    statusMonitor.appendToProcessLog("WARNING!::Maximum SUBURL exclusions loaded.  Truncating list...\n");
                    ErrorLog.WriteErrMsg(null, null, 0,
                            "WARNING!::Maximum SUBURL exclusions loaded.  Truncating list...", "", true);
                }
            } // rs.next()

            st.close();

            st = connectionInit.createStatement();
            rs = st.executeQuery(urlQuery);

            excludeSiteCount = 0;
            while (rs.next() && excludeSiteCount < MAX_EXCLUDE_SITES) {
                excludeSites[excludeSiteCount] = rs.getString("URL");
                excludeSiteCount++;

                if (excludeSiteCount == MAX_EXCLUDE_SITES) {
                    statusMonitor.appendToProcessLog("WARNING!::Maximum exclusion sites loaded.  Truncating list...\n");
                    ErrorLog.WriteErrMsg(null, null, 0,
                            "WARNING!::Maximum exclusion sites loaded.  Truncating list...", "", true);
                }
            } // rs.next()
            st.close();


            st = connectionInit.createStatement(); // create the java statement
            rs = st.executeQuery(searchKeywordQuery); // execute the query, and get a java resultset

            searchKeywordCount = 0;
            while (rs.next() &&
                    searchKeywordCount < MAX_SEARCH_KEYWORDS) { // iterate through the java resultset
                searchKeyword[searchKeywordCount] = rs.getString("keyWord");
                searchKeyID[searchKeywordCount] = rs.getInt("id");
                searchKeywordCount++;

                if (searchKeywordCount == MAX_SEARCH_KEYWORDS) {
                    statusMonitor.appendToProcessLog("WARNING!::Maximum Urban wood search keywords loaded.  Truncating list...\n");
                    ErrorLog.WriteErrMsg(null, null, 0,
                            "WARNING!::Maximum Urban wood search keywords loaded.  Truncating list...", "", true);
                }
            } // rs.next()


            st = connectionInit.createStatement();
            rs = st.executeQuery(TLD_Query);
            TLD_Count = 0;
            while (rs.next() && TLD_Count < MAX_TLD_CODES) {
                TLD_Codes[TLD_Count] = rs.getString("code");

                TLD_Count++;
                if (TLD_Count == MAX_TLD_CODES) {
                    statusMonitor.appendToProcessLog("WARNING!::Maximum number of Top Level Domain country codes loaded.  Truncating list...\n");
                    ErrorLog.WriteErrMsg(null, null, 0,
                            "WARNING!:: Maximum number of Top Level Domain country codes loaded!", "Truncating list...", true);
                }
            } // rs.next()

            st = connectionInit.createStatement();
            rs = st.executeQuery(urlAvoidQuery);
            excludeURLCount = 0;
            while (rs.next() && excludeURLCount < MAX_EXCLUDE_SITES) {
                excludeURLS[excludeURLCount] = rs.getString("URL");

                excludeURLCount++;
                if (excludeURLCount == MAX_EXCLUDE_SITES) {
                    statusMonitor.appendToProcessLog("WARNING!:: Maximum specified URL exclusions loaded.  Truncating list...\n");
                    ErrorLog.WriteErrMsg(null, null, 0,
                            "WARNING!::Maximum specified URL exclusions loaded.  Truncating list...", "", true);
                }
            } // rs.next()

        } catch (Exception e) {
            statusMonitor.appendToProcessLog("WARNING!:: Maximum specified keyword exclusions loaded.  Truncating list...\n");
            //ErrorLog.WriteErrMsg(null, null, 0,
            //        "loadExcluded (ERROR): Unable to load exclusion keywords and/or site names!", " ", true);
            return false;
        } // try/catch block

        return true;
    }

    /*
     *    method: getKeyword
     *  modified: 17-January-2108
     *   purpose: Returns the keyword that is associated with the specified
     *            keywordID.
     */
    String getKeyword(int keyID) {
        int i;

        for (i=0; i<searchKeywordCount; i++)
            if (keyID == searchKeyID[i])
                return searchKeyword[i];

        return ""; // return empty string if the keyID was not associated with a keyword
    } // getKeyword

} //spiderData