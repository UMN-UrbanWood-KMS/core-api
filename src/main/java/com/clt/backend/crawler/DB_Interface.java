package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 * DB_Interface: mysql database interface functions for the Urban Wood Crawler
 * <p>
 *   Contains the methods that deploy the lower level mysql database functions used with the
 *   used with the urban wood knowledge database.
 *   code last modified 24-October-2019
 * </p>
 * @Author Ed Thomas
 * @Version 1.0
 * @// TODO: 10/24/19 need to complete documentation
 */



import java.sql.*;

public class DB_Interface {

    private static final int MIN_STATUS_FAIL_CHECK_DAYS = 3;  // Indicates the
    // minimum number of days between status check/updates for
    // links that have become not-accessable.
    /*
     *  The status codes used to indicate failure of a link are based on even 100's.
     *  The failure code is added to the  original status code and saved to the
     *  database.  If/when the link becomes available the  fail code level is
     *  substracted from the status to yield the orginial status code.
     */

    //private static final int EXPIRED_LIVE_LINK = 888;

    CrawlerControl control;


    public DB_Interface(CrawlerControl con) {
        this.control = con;
    } // constructor


    /**
     * Stores the linkages among the web sites crawled.  Using the data
     * stored, we can determine which sites link to a specific paper or
     * other site.
     * @since version 1.0 : updated 22, May 2020
     * @param sourceURL String, mainURL of site that has a link to linkID
     * @param destID int, linkID of connected link
     * @return boolean, true if successful, false upon failure/error condition
     */
    public boolean storeReferrerLink(String sourceURL, int destID){
        PreparedStatement st;
        Connection connection = control.getMySQLConnect().getConnection();
        String InsertLink = "INSERT into ReferrerTrack (sourceURL, destID) values (?, ?)";

        // Don't store referrer linkage for links from the seed file. ie: the fact that it
        // was referred to by the seed file is meaningless for us.
        if (sourceURL == null || destID <=0) {
            System.out.print("ERROR Store InformationLink SourceID = "+ sourceURL+"  destID = "+destID+"\r\n");
            control.getLogger().WriteErrMsg(null, "URL not available! ", destID,
                    "StoreReferrerLink (Error) Attempt to create null or error referrer link for:",
                    (sourceURL + " ---> " + destID), true);
            return true;    // Just ignore the seed and don't raise an error
        }

        if (!referrerLinkExists(sourceURL, destID)) {
            try {
                // create the mysql insert preparedstatement
                st = connection.prepareStatement(InsertLink);
                st.setString (1, sourceURL);
                st.setInt    (2, destID);
                st.execute();
                st.close();
            } catch (Exception e) {
                System.out.print("ERROR during InformationLink data insert!\r\n");
                System.out.print("General Exception: " + e.getMessage()+"\r\n");

                control.getLogger().WriteErrMsg(e, "URL not available! ", destID,
                        "StoreReferrerLink (Error) Unable to create a referrer link for:",
                        (sourceURL + " ---> " + destID), true);
                return false;
            } // try/catch
        } // referrerLinkExists

        return true;// no Error even if linkage already existed
    } // storeReferrerLink



    /**
     * Queries the ReferrerLink table to determine if the source--> destination
     * link exists.
     * @since version 1.0 : updated 22, May 2020
     * @param sourceURL String, mainURL of site that has a link to linkID
     * @param destID int, linkID of connected link
     * @return boolean true: if link is already stored
     *                false: if the linkage doe not exist
     */
    public boolean referrerLinkExists(String sourceURL, int destID) {
        PreparedStatement st;
        ResultSet rs;
        Connection connection = control.getMySQLConnect().getConnection();
        boolean isDuplicate = false;
        String query = "SELECT COUNT(*) FROM ReferrerTrack where sourceURL = ? and destID =?";

        try {
            st = connection.prepareStatement(query);
            st.setString (1, sourceURL);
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
     *   method: getLinkAge
     * modified: 16-March-2018
     *  purpose: returns the age in days of the link indexed by the linkID argument.
     */
    public int getLinkAge(int linkID) {
        int AgeInDays = 0;
        PreparedStatement st;
        ResultSet rs;
        Connection connection = control.getMySQLConnect().getConnection();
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


} // CrawlerDB_Interface
