/*
 * class spiderData
 * modified: 2-February-2018
 */

package com.clt.backend.crawler;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class spiderData {

    private static final int MAX_SEARCH_KEYWORDS = 500;
    private static final int MAX_EXCLUDE_KEYWORDS = 150;
    private static final int MAX_EXCLUDE_SITES = 500; 
    private static final int MAX_SUB_URL_EXCLUDES = 250;
    private static final int MAX_TLD_CODES = 250;
    
    String [] excludeKeywords = new String[MAX_EXCLUDE_KEYWORDS];
    String [] excludeSites    = new String[MAX_EXCLUDE_SITES];
    String [] excludeURLS     = new String[MAX_EXCLUDE_SITES];
    String [] searchKeyword   = new String[MAX_SEARCH_KEYWORDS];
    String [] TLD_Codes       = new String[MAX_TLD_CODES];
    String [] subURL_Excludes = new String[MAX_SUB_URL_EXCLUDES];
    int    [] searchKeyID     = new int[MAX_SEARCH_KEYWORDS];
    
    int       excludeKeywordCount, excludeSiteCount, searchKeywordCount, TLD_Count;
    int       excludeURLCount, subURL_ExcludeCount;
    CrawlerErrorLogger ErrorLog;
    /*
     * class constructor
     * modified: 22-October-2018
     * purpose: initializes the data support tables used by the CLT crawler
     */
    spiderData(CrawlerErrorLogger ErrLog, CrawlerStatus statusMonitor) {
        this.ErrorLog = ErrLog;
        
        if (updateLibary(statusMonitor)) {
            statusMonitor.appendToProcessLog(searchKeywordCount + " product and species keywords loaded\n");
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
    
    public int[] getKeyIDs() {
        return this.searchKeyID;
    }
    
    public String[] getExcludeKeywords() {
        return this.excludeKeywords;
    }
    
    public String[] getSubURL_Excludes() {
        return this.subURL_Excludes;
    }
    
    public int getSubURL_ExcludeCount() {
        return this.subURL_ExcludeCount;
    }
    
    public int getKeywordCount() {
        return this.searchKeywordCount;
    }
    
    public int getExcludeKeywordCount() {
        return this.excludeKeywordCount;
    }
    
    /* 
     *   method: isTLD
     * modified: 18-January-2108
     *  purpose: Returns true if the urlTLD parameter is a recognized two digit
     *           ICANN recognized top level domain country code.
     */
    public boolean isTLD(String urlTLD){
        int i;
        String upperTLD = urlTLD.toUpperCase();
        
        for (i=0; i<TLD_Count; i++)
            if (upperTLD.equals(TLD_Codes[i])) return true;
       
        return false;
    } // isTLD
    
    /*
     *   method: updateLibrary
     * modified: 24-October-2018
     *  purpose: Queries the mysql database and loads the current search and 
     *           exclusion keywords and site data.
     *  returns: (Boolean) true upon suceess, false upon failure
     */
    public boolean updateLibary(CrawlerStatus statusMonitor) {
        SpiderSQLConnect dBaseInit;
        Connection connectionInit;
        Statement st;
        ResultSet rs;

        try {
            String keywordQuery = "Select Keyword FROM ExcludeKeywords";
            String urlQuery = "Select MainURL from ExcludedSites";
            String searchKeywordQuery = "SELECT KeyWord, KeywordID FROM Keywords order by KeywordID";
            String TLD_Query = "SELECT code from TLD_Country_Codes";
            String urlAvoidQuery = "SELECT URL from ExcludedURL";
            String SubURLExcludeQuery = "Select subURL from ExcludedSubURLS";

            dBaseInit = new SpiderSQLConnect();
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
                excludeSites[excludeSiteCount] = rs.getString("MainURL");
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
                searchKeyword[searchKeywordCount] = rs.getString("KeyWord");
                searchKeyID[searchKeywordCount] = rs.getInt("KeywordID");
                searchKeywordCount++;

                if (searchKeywordCount == MAX_SEARCH_KEYWORDS) {
                    statusMonitor.appendToProcessLog("WARNING!::Maximum exclusion sites loaded.  Truncating list...\n");
                    ErrorLog.WriteErrMsg(null, null, 0, 
                            "WARNING!::Maximum CLT product search keywords loaded.  Truncating list...", "", true);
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
            //System.out.println("loadExcluded: Error loading exlusion keywords and site names");
            //System.out.println(e.getMessage());

            ErrorLog.WriteErrMsg(e, " ", 0, "loadExcluded (ERROR): Unable to load exclusion keywords and/or site names!", " ", true);
            return false;
        } // try/catch block
        
        
        
        return true;
    }
    
    
    /*
     *   method: buildKeywordList
     * modified: 17-January-2107
     *  purpose: Builds the text keyword list that is stored in the InformationLink
     *           table and displayed in summary text for user queries.
     */
    public String buildKeywordList(int [] keyID, int KeywordCount) {
        StringBuilder keyBuild = new StringBuilder();
        String keyword;
        int i;
        
        // test for no keywords or a null keywordID list. It shouldn't happen,
        // but just to be safe...
        if (KeywordCount == 0 || keyID == null) 
            return "";
                
        for (i=0; i<KeywordCount-1; i++) {
            keyBuild.append(getKeyword(keyID[i])); 
            keyBuild.append(", ");
        }
        keyBuild.append(getKeyword(keyID[KeywordCount-1])); 
        
        String KeywordList = keyBuild.toString();
        
        return KeywordList;
    } //buildKeywordList
    
    
    /*
     *    method: getKeyword
     *  modified: 17-January-2108
     *   purpose: Returns the keyword that is associated with the specified
     *            keywordID.
     */
    private String getKeyword(int keyID) {
        int i;
        
        for (i=0; i<searchKeywordCount; i++)
            if (keyID == searchKeyID[i])
                return searchKeyword[i];
         
        return ""; // return empty string if the keyID was not associated with a keyword
    } // getKeyword
    
} //spiderData