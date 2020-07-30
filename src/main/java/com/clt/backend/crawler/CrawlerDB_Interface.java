/*
 *    class: CrawlerDB_Interface
 * modified: 23-January-2019
 *  purpose: Contains the lower level mysql database functions used with the
 *           clt crawler database.
 */

package com.clt.backend.crawler;

import java.sql.*;
import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.TimeUnit;

public class CrawlerDB_Interface {
    
    private static final int MIN_STATUS_FAIL_CHECK_DAYS = 3;  // Indicates the  
                    // minimum number of days between status check/updates for
                    // links that have become not-accessable.
    /*
     *  The status codes used to indicate failure of a link are based on even 100's.
     *  The failure code is added to the  original status code and saved to the
     *  database.  If/when the link becomes available the  fail code level is 
     *  substracted from the status to yield the orginial status code.
     */
    
    private static final int EXPIRED_LIVE_LINK = 888;
    
    SpiderSQLConnect dBase;
    Connection connection;
    CrawlerErrorLogger ErrorLog;
    
    
    public CrawlerDB_Interface(SpiderSQLConnect db, Connection con, CrawlerErrorLogger err) {
       this.dBase = db;
       this.connection  = con;
       this.ErrorLog = err;
    } // constructor
    
    
    public CrawlerDB_Interface( ) {
       this.dBase = null;
       this.connection  = null;
       this.ErrorLog = null;
    } // null constructor
    
    
    /*
     *    method: isDuplicateLink
     *  modified: 13-March-20187
     *   purpose: Determines if links already exist in the CLT_KB.
     * arguments: (int) linkID to be queried to test for duplication in CLT_KB
     *   returns: true if link is already in the database
     *            false otherwise
     */
    public boolean isDuplicateLink(int linkID) {
        boolean isDuplicate = false;
        PreparedStatement st;
        ResultSet rs;
        
        String query = "SELECT COUNT(*) FROM InformationLink where linkID = ?";
        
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
    
    
    /*
     *    method: isDuplicateLink
     *  modified: 29-January-2019
     *   purpose: Determines if links already exist in the CLT_KB.
     * arguments: (String) url to be queried to test for duplication in CLT_KB
     *   returns: true if link is already in the database
     *            false
     */
    public boolean isDuplicateLink(String URL) {
        PreparedStatement st;
        ResultSet rs;
        boolean isDuplicate = false;
        String query = "SELECT COUNT(*) FROM InformationLink where linkURL = ?";
        String query2 = "SELECT COUNT(*) FROM InformationLink where linkURL = ? or "+
                         "linkURL = ? or linkURL = ?";
        String[] testURL = new String[3];
        int i, result;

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
            //System.out.println("result = "+result);
            if (result >= 1) {
                isDuplicate = true;
                //System.out.println("FOUND"+URL);
            }
            st.close();
        } catch (Exception ignore) {
            //System.out.println("IsDuplicateLink exception fired!");
            //return false;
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
            } else  if (URL.startsWith("http://")) {
                testURL[0] = URL.replace("http://", "http://www.");
                testURL[1] = URL.replace("http://", "https://");
                testURL[2] = URL.replace("http://", "https://www.");
            } else  if (URL.startsWith("https://")) {
                testURL[0] = URL.replace("https://", "http://www.");
                testURL[1] = URL.replace("https://", "http://");
                testURL[2] = URL.replace("https://", "https://www.");
            } else {
                return isDuplicate; // URL pattern is unknown, do not process/test further.
            }

            /*
            System.out.println("isDuplicate Test...");
            System.out.println("    URL expansion results:");
            System.out.println("      0: "+testURL[0]);
            System.out.println("      1: "+testURL[1]);
            System.out.println("      2: "+testURL[2]);
            */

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
    
   
    /*
     *   method: getLinkID
     * modified: 20-December-2017
     *  purpose: Determines the linkID for the URL supplied and returns it. If not
     *           found, it returns -1.
     */
    public int getLinkID(String URL) {
        int linkID = -1;
        PreparedStatement st;
        ResultSet rs;
        String query = "SELECT linkID FROM InformationLink where linkURL = ?";

        try {
            st = connection.prepareStatement(query);
            st.setString (1, URL);
            rs = st.executeQuery();
            rs.next();
            
            linkID = rs.getInt(1);
            
            st.close();
        } catch (Exception ignore) {
            linkID = -1;
        } // try/catch block
        
        return linkID;
    } // getLinkID
    
    
    /*
     *   method: getNewLinkID
     * modified: 20-December-2017
     *  purpose: returns the next available ID number for a new data link
     *           and updates the TrackLinkID table.
     */
    public int getNewLinkID() {
        int LinkID = 0, UpdateLinkID;
        Statement st;
        String startTransaction = "START TRANSACTION";
        String query = "SELECT linkID FROM TrackLinkID FOR UPDATE";
        String update = "update TrackLinkID set linkID = ? where linkID = ?";
        String commitTransaction = "COMMIT";

        try {
            st = this.connection.createStatement();
            st.executeQuery(startTransaction);
            st.close();

            st = this.connection.createStatement(); // create the java statement
            ResultSet rsa = st.executeQuery(query); // execute the query, and get a java resultset
            rsa.next();
            LinkID = rsa.getInt(1);
            st.close();

            // Now update the serial number
            PreparedStatement prepStmt = this.connection.prepareStatement(update);
            UpdateLinkID = LinkID + 1;
            prepStmt.setInt(1, UpdateLinkID);
            prepStmt.setInt(2, LinkID);
            prepStmt.executeUpdate();
            prepStmt.close();

            st = this.connection.createStatement();
            st.executeQuery(commitTransaction);
            st.close();
        } catch (Exception e) {
            System.out.print("ERROR during URL SerialNumber query and update!\r\n");
            System.out.print("General Exception: " + e.getMessage()+"\r\n");

            ErrorLog.WriteErrMsg(e, "URL not available! ", 0,
                    "getNewLinkID (Error) Unable to create new linkID!", " ", true);
        }

        return LinkID;
    } // getNewLinkID
    
    
    /*
     *   method: storeReferrerLink
     * modified: 17-November-2017
     *  purpose: Stores the linkages among the web sites crawled.  Using the data
     *           stored, we can determine which sites link to a specific paper or
     *           other site.
     *  returns: true if successful
     *           false upon failure/error condition
     */
    public boolean storeReferrerLink(int sourceID, int destID){
        PreparedStatement st;
        String InsertLink = "INSERT into ReferrerTrack (sourceID, destID) values (?, ?)";

        // Don't store referrer linkage for links from the seed file. ie: the fact that it
        // was referred to by the seed file is meaningless for us.
        if (sourceID <=0 || destID <=0) {
            System.out.print("ERROR Store InformationLink SourceID = "+ sourceID+"  destID = "+destID+"\r\n");
            ErrorLog.WriteErrMsg(null, "URL not available! ", sourceID, "StoreReferrerLink (Error) Attempt to create null or error referrer link for:",
                        (sourceID + " ---> " + destID), true);
            return true;    // Just ignore the seed and don't raise an error
        }
        
        if (!referrerLinkExists(sourceID, destID)) {
            try {
                // create the mysql insert preparedstatement
                st = connection.prepareStatement(InsertLink);
                st.setInt    (1, sourceID);
                st.setInt    (2, destID);
                st.execute();
                st.close();
            } catch (Exception e) {
                System.out.print("ERROR during InformationLink data insert!\r\n");
                System.out.print("General Exception: " + e.getMessage()+"\r\n");

                ErrorLog.WriteErrMsg(e, "URL not available! ", sourceID, "StoreReferrerLink (Error) Unable to create a referrer link for:",
                        (sourceID + " ---> " + destID), true);
                return false;
            } // try/catch
        } // referrerLinkExists

        return true;// no Error even if linkage already existed
    } // storeReferrerLink



    /*
     *   method: referrerLinkExists
     * modified: 9-November-2017
     *  purpose: Queries the ReferrerLink table to determine if the source--> destination
     *           link already exists.
     *  returns:  true: if link is already stored
     *           false: if the linkage doe not exist
     */
    public boolean referrerLinkExists(int sourceID, int destID) {
        PreparedStatement st;
        ResultSet rs;
        boolean isDuplicate = false;
        String query = "SELECT COUNT(*) FROM ReferrerTrack where sourceID = ? and destID =?";

        try {
            st = connection.prepareStatement(query);
            st.setInt (1, sourceID);
            st.setInt (2, destID);
            rs = st.executeQuery();
            if (rs.next()) {
                if (rs.getInt(1) >= 1) 
                    isDuplicate = true;
            } else {
                 isDuplicate = false;
            }
            st.close();
        } catch (Exception ignore) {
            //System.out.println("referrerLinkExists: Error, Search failed for existing InformationLink");
            //ErrorLog.WriteErrMsg(e, " ", 0, "referrerLinkExists: (Error) Search failed for existing InformationLink", " ");
            isDuplicate = false;
        }

        return isDuplicate;
    } // referrerLinkExists
    
    
    /*
     *   method: storeKeywords
     * modified: 01-March-2017
     *  purpose: Stores the keyword ID#'s for supplied URL SerialNumber.
     *  returns: nothing
     */
    public void storeKeywords(int [] keyID, int KeywordCount, int linkID) {
        PreparedStatement st, preparedStmt;
        ResultSet rs;
        int i;
        boolean exists;
        
        String URL_KeywordStore = " insert into KeywordLinkage (linkID, keywordID) values (?, ?)";
        String query = "SELECT COUNT(*) FROM KeywordLinkage where linkID = ? and keywordID =?";
           
        if (linkID < 100) {
             ErrorLog.WriteErrMsg(null, "N/A", linkID, "StoreKeywords (DEBUG) Unset linkID encountered during keyword storage.",
                        " ", true);
            return;
        }
        
        for (i=0; i<KeywordCount; i++) {
            /*
             * Perform Integrity test to see if the keyword linkage pre-exists
             */
            exists = false;
            try {
                st = connection.prepareStatement(query);
                st.setInt (1, linkID);
                st.setInt (2, keyID[i]);
                rs = st.executeQuery();
                rs.next();
                if (rs.getInt(1) >= 1)
                    exists = true;
                st.close();
            } catch (Exception ignore) {
                //System.out.println("referrerLinkExists: Error, Search failed for existing InformationLink");
                //ErrorLog.WriteErrMsg(e, " ", 0, "referrerLinkExists: (Error) Search failed for existing InformationLink", " ");
            }
        
            if (!exists) {
                try {
                    preparedStmt = connection.prepareStatement(URL_KeywordStore);
                    preparedStmt.setInt(1, linkID);
                    preparedStmt.setInt(2, keyID[i]);
                    preparedStmt.execute();

                } catch (Exception e) {
                    System.out.print("StoreKeywords: Error during URL keyword storage\r\n");
                    System.out.print("General Exception: " + e.getMessage()+"\r\n");

                    //ErrorLog.WriteErrMsg(e, "N/A", linkID, "StoreKeywords (ERROR) General exception during URL keyword storage.",
                    //    " ", true);
                } // try/catch
            } // !exists
        } // i
    } // storeKeywords
    
    
    /* 
     *   method: getLinkAge
     * modified: 16-March-2018
     *  purpose: returns the age in days of the link indexed by the linkID argument.
     */
    public int getLinkAge(int linkID) {
        int AgeInDays = 0;
        PreparedStatement st;
        ResultSet rs;   
        
        String AgeQuery = "select datediff(now(), lastExplored) from InformationLink " +
                " where linkID = ? and lastExplored is not null";
        
        try {
            st = connection.prepareStatement(AgeQuery);
            st.setInt (1, linkID);
            rs = st.executeQuery();
            rs.next();
            AgeInDays = rs.getInt(1);
        
        } catch (Exception ignore) {
            // If an exception is thrown, then no result was found for the linkID,
            // which means the link was never explored.  In this case set the age in
            // days to a arbitrarily old age, and let the link be updated.
            AgeInDays = 1000;
        } // try/catch
        
        return AgeInDays;
    } // get getLinkAge
    
    
    /*
     *   method: deleteInfoLink
     * modified: 08-November-2018
     *  purpose: Removes the InformationLink record indicated by the LinkID argument.
     *           This method also calls the deleteKeywordLinkage and deleteReferrerLinkage
     *           methods to delete records associated with the specified InformationLink
     *           record.
     */
    public void deleteInfoLink(int linkID) {
        PreparedStatement st;

        String IL_Delete = "delete from InformationLink where linkID=? and goLive is false";

        try {
            st = connection.prepareStatement(IL_Delete);
            st.setInt(1, linkID);
            st.execute();
            st.close();
        } catch (java.sql.SQLException  s) {
            // do nothing
        } catch (Exception e) {
            ErrorLog.WriteErrMsg(e, null, linkID, "deleteInfoLink (ERROR) General exception encountered while deleting",
                        "InformationLink record for specified linkID!", true);
        } // try / catch
        
       
        //Delete references to/from this linkID in supporting tables.
        
        deleteKeywordLinkage(linkID);
        deleteReferrerLinkage(linkID);
        
    } // deleteInfoLink
    
        
    
    /*
     *   method: updateFailureStatus
     * modified: 23-January-2019
     *  purpose: If a link is not accessable, rather than delete the link, a status 
     *           variable is set to indicate the link failure.  On subsequent visits
     *           to the link, if the link is still unaccessable, the status variable
     *           is upgraded a max of 2 more times.  If it remains unaccesable at the
     *           end of 2 status upgrades, the link is deleted.  Important to have at 
     *           least 3 days between each status check.
     */
    public void updateFailureStatus(int linkID) {
        int failLevel, statusCode;
        Date lastVisited, todaysDate;
        long days=0, diffInMillies;
        
        if (linkID < 100) // make sure we are processing a valid linkID!
            return;
        
        CLTDataLink link = LoadDataLink(linkID);
        int status = link.getStatus();
        String URL = link.getLinkURL();
        lastVisited = link.getLastExplored();
        
        if (status == EXPIRED_LIVE_LINK) // if link was previously marked as a
            return;                      // terminally expired live link, return/ignore.
        
        // check the date
        Calendar calendar = Calendar.getInstance();
        todaysDate = new Date(calendar.getTime().getTime());
        if (lastVisited!= null) {
            diffInMillies = todaysDate.getTime() - lastVisited.getTime();
            days = TimeUnit.DAYS.convert(diffInMillies, TimeUnit.MILLISECONDS);
        } else {
            days = 10;
        }
        
        if (days < MIN_STATUS_FAIL_CHECK_DAYS) {
            /* Not enough time has passed since the link was checked. */
            return;
        }
               
        /* 
         * Determine the fail level of the link and the orginal status code 
         * before failure.
         */
        failLevel = status / 100;
        statusCode = status - failLevel*100;
                
        
        if (failLevel >=2) {
            /*  link has been in failure status for at least 3 checks (including this check) 
             *  with a minimum of MIN_STATUS_FAIL_CHECK_DAYS between each check.
             */   
            // do a different action depending on whether the link was live or not.
            if (link.goLive) {
                setStatus(linkID, EXPIRED_LIVE_LINK, URL); // if it was a live link set the status to a special
            } else {                   
                deleteInfoLink(linkID); // if not a "live" link delete it
            }
            return;
        } // failLevel >=2
             
        //Increment the failLevel;
        
        status += 100; // add 100 to status to go to the next failure level
        setStatus(linkID, status, URL);
                             
    } // checkSetFail
    
    
    /*
     * method: setStatus
     * returns: true if status field updated succesfully
     *          false if update failed
     */
    public boolean setStatus(int linkID, int status, String URL) {
        PreparedStatement st;
        String updateDB = "Update InformationLink set status = ? where linkID = ?";
        
        try {
            st = connection.prepareStatement(updateDB);
                st.setInt(1, status);
                st.setInt(2, linkID);
                
                st.execute();
                st.close();
        } catch (Exception e) {
            System.out.print("ERROR occured in method UpdateURL!\r\n");
            System.out.print("General Exception: " + e.getMessage()+"\r\n");
              
            ErrorLog.WriteErrMsg(e, URL, linkID, "UpdateURL (Error) Exception encountered during",
                        "update status code.", true);
            return false;
        } // try/catch  
        
        return true;
    }
      
    
    
    /*
     *   method: deleteKeywordLinkage
     * modified: 7-February-2018
     *  purpose:
     */
    public void deleteKeywordLinkage(int linkID) {
        PreparedStatement st;
        String KL_Delete = "delete from KeywordLinkage where linkID=?";
        
        try {
            st = connection.prepareStatement(KL_Delete);
            st.setInt   (1, linkID);
            st.execute();
            st.close();
        } catch (Exception e) {
            ErrorLog.WriteErrMsg(e, null, linkID, "deleteKeywordLinkage (ERROR) General exception encountered while deleting",
                        "keyword links for specified linkID!", true);
        } // try / catch
    } // deleteKeywordLinkage
    
    
    /*
     *   method: deleteReferrerLinkage
     * modified: 7-February-2018
     *  purpose:
     */
    public void deleteReferrerLinkage(int linkID) {
        PreparedStatement st;
        String RT_Source_Delete = "delete from ReferrerTrack where sourceID=?";
        String RT_Dest_Delete = "delete from ReferrerTrack where destID=?";
        
        try {
            st = connection.prepareStatement(RT_Source_Delete);
            st.setInt   (1, linkID);
            st.execute();
            st.close();
        } catch (Exception e) {
            ErrorLog.WriteErrMsg(e, null, linkID, "deleteReferrerLinkage (ERROR) General exception encountered while deleting",
                        "referrer links for specified linkID! (SourceID Delete)", true);
        } // try / catch
        
        try {
            st = connection.prepareStatement(RT_Dest_Delete);
            st.setInt   (1, linkID);
            st.execute();
            st.close();
        } catch (Exception e) {
            ErrorLog.WriteErrMsg(e, null, linkID, "deleteReferrerLinkage (ERROR) General exception encountered while deleting",
                        "referrer links for specified linkID! (destID Delete)", true);
        } // try / catch
    } // deleteReferrerLinkage
    
    
    /*
     *   method: updateLinkStatus
     * modified: 22-June-2018
     *  purpose: Updates the status of the URL to reflect that the URL is no
     *           longer valid or other wise.
     *           Also sets the golive flag to false in cases where
     *           URL/server address is unreachable or not found
     *  returns: true upon success
     *           false otherwise
     */
    public boolean updateLinkStatus(int linkID, int statusCode, String URL){
        PreparedStatement st;
        String updateDB = "Update InformationLink set status = ?, golive = false " +
                          " where linkID = ?";
        
        try {
            st = connection.prepareStatement(updateDB);
                st.setInt (1, statusCode);
                st.setInt (2, linkID);
                
                st.execute();
                st.close();
        } catch (Exception e) {
            System.out.print("ERROR occured in method UpdateLinkStatus!\r\n");
            System.out.print("General Exception: " + e.getMessage()+"\r\n");
                
            e.printStackTrace();

            ErrorLog.WriteErrMsg(e, URL, linkID, "UpdateLinkStatus (Error) Exception encountered during",
                        "update of linkStatus!", true);
            return false;
        }
       
        return true;
    } // updateLinkStatus
    
    
    /*
     *   method: updateURL
     * modified: 22-June-2018
     *  purpose: Simple method to update only the URL in cases of redirection.
     *  returns: true upon success
     *           false otherwise
     */
    public boolean updateURL(int linkID, String updatedURL){
        PreparedStatement st;
        String updateDB = "Update InformationLink set linkURL = ? where linkID = ?";

        if (updatedURL.length() > 512) {
            ErrorLog.WriteErrMsg(null, updatedURL.substring(0,256), linkID,
                    "UpdateURL (Error) URL is longer than 512 characters.",
                    "Processing of this URL has ended!", false);
            return false;
        }

        try {
            st = connection.prepareStatement(updateDB);
                st.setString (1, updatedURL);
                st.setInt    (2, linkID);
                
                st.execute();
                st.close();
        } catch (Exception e) {
            System.out.print("ERROR occured in method UpdateURL!\r\n");
            System.out.print("General Exception: " + e.getMessage()+"\r\n");
                
            e.printStackTrace();

            ErrorLog.WriteErrMsg(e, updatedURL, linkID, "UpdateURL (Error) Exception encountered during",
                        "update of redirected URL!", true);
            return false;
        }
        return true;
    } // updateURL
    
    
    /*
     *   method: UpdateTimeStamp
     * modified: 25-Jun-2018
     *  purpose: updates the lastExplored field reflecting that the link
     *           has been re-visited and validated by the crawler.
     *  returns: nothing
     */
    public void updateTimeStamp(int linkID) {
        PreparedStatement st;
        
        String UpdateTimeStamp = "update InformationLink set lastExplored = curdate() "+
                                 "where linkID = ?";
                        
        try {
            st = connection.prepareStatement(UpdateTimeStamp);               
            st.setInt    (1, linkID);
            st.execute();
            st.close();            
        } catch (SQLException E) {
            ErrorLog.WriteErrMsg(E, "URL not available", linkID, "liveLinkValidator: Internal Error:",
                        "Error in embeddded mysql statement!", true);
        } catch (Exception E) {
            ErrorLog.WriteErrMsg(E, "URL not available", linkID, "liveLinkValidator: Error: General exception encounted ",
                        "when updating status of valid/invalid of link.", true);
        } // try/catch block
       
    } // updateTimeStamp
    
    
    
    /*
     * method: LoadDataLink
     * modified: 8-August-2018
     */
    public CLTDataLink LoadDataLink(int linkID) { 
        PreparedStatement st;
        ResultSet rs;
        
        CLTDataLink link = new CLTDataLink(linkID);
        
        String linkQuery = "Select linkURL, mainURL, linkTitle, discovered, lastExplored," +
                                    "keywordCount, languageCode, countryCode, status, level, " +
                                    "category, synopsis, authors, keywords, goLive, linkType," +
                                    "isRelevant, year from InformationLink where linkID = ?";
        
         try {
                st = connection.prepareStatement(linkQuery);
                st.setInt (1, linkID);
                rs = st.executeQuery();
                if (rs.next()) {
                    link.setLinkURL(rs.getString(1));
                    link.setMainURL(rs.getString(2));
                    link.setLinkTitle(rs.getString(3));
                    link.setDiscovered(rs.getDate(4));
                    link.setLastExplored(rs.getDate(5));
                    link.setKeywordCount(rs.getInt(6));
                    link.setLanguageCode(rs.getInt(7));
                    link.setCountryCode(rs.getInt(8));
                    link.setStatus(rs.getInt(9));
                    link.setLevel(rs.getInt(10));
                    link.setCategory(rs.getString(11));
                    link.setSynopsis(rs.getString(12));
                    link.setAuthors(rs.getString(13));
                    link.setKeywords(rs.getString(14));
                    link.setGoLive(rs.getBoolean(15));
                    link.setLinkType(rs.getString(16));
                    link.setIsRelevant(rs.getBoolean(17));
                    link.setYear(rs.getString(18));
                } else {
                    link = null; // if failed to find link by linkID, set the datalink to null
                }
                st.close();
            } catch (Exception e) {
                System.out.println("LoadDataLink Error: Search failed for existing InformationLink");
                ErrorLog.WriteErrMsg(e, " ", linkID, "LoadDataLink: (Error) Search and data load failed ",
                                    "for existing InformationLink", true);
            }
        
        return link;
    } // LoadDataLink
    
} // CrawlerDB_Interface