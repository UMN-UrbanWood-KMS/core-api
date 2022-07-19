package com.clt.backend.crawler;

/**
 * Urban product and species keyword storage and operations
 * <p>
 *   code last modified: 21-June-2022
 * </p
 * @author Ed Thomas
 * @version 1.0
 * @// TODO: 10/24/19 need to complete documentation and integrate with methods in the Spider class
 */

//package umn.edu.urbandb.crawler;

import java.lang.String;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@SuppressWarnings({"SqlDialectInspection", "SqlNoDataSourceInspection"})
public class Keywords {
    private int[] species, keywords;
    private int speciesCount, keywordCount;
    private boolean extendedMatch;
    private CrawlerControl control;
    private spiderData spiderDB;
    private static int MAXKEYWORDS = 50;
    private static int MAX_KEYWORD_LIST_LENGTH = 256;

    public Keywords(CrawlerControl con, spiderData db) {
        this.control = con;
        this.spiderDB = db;
        keywords = new int[MAXKEYWORDS];
        species = new int[MAXKEYWORDS];
        speciesCount = 0;
        keywordCount = 0;
        extendedMatch = false;
    }


    /**
     * Add a keyword identifier to the keywords found
     * <p>
     *    Adds the keyword identified to the list of keywords found in the web resource, after passing a duplicate keyword
     *    test.  This ensures that there are no duplicated keywords in the list.
     * </p>
     * @param keyID (int) keyword identifier
     */
    void addKeyword(int keyID) {
        int i = 0;
        boolean found = false;
        if (keywordCount < MAXKEYWORDS) {
            while (i < keywordCount && !found) {
                if (keyID == keywords[i])
                    found = true;
                i++;
            }
            if (!found) {
                keywords[keywordCount] = keyID;
                keywordCount++;
            }
        }
    }


    /**
     * Add a tree species identifier to the keywords found
     * <p>
     *    Adds the tree species identified to the list of species found in the web resource, after passing a duplicate
     *    test.  This ensures that there are no duplicated species in the list.
     * </p>
     * @param speciesID (int) species identifier
     */
    void addSpecies(int speciesID) {
        int i = 0;
        boolean found = false;
        if (speciesCount < MAXKEYWORDS) {
            while (i < speciesCount && !found) {
                if (speciesID == species[i])
                    found = true;
                i++;
            }
            if (!found) {
                species[speciesCount] = speciesID;
                speciesCount++;
            }
        }
    }

    void setExtendedMatch()
    {
        this.extendedMatch = true;
    }

    boolean isExtendedMatch(){
        return this.extendedMatch;
    }

    public int[] getKeywordIDs(){
        return keywords;
    }

    int getKeywordCount(){
        return keywordCount;
    }

    public int[] getSpeciesIDs(){
        return species;
    }

    int getSpeciesCount(){
        return speciesCount;
    }

    /**
     * Build a string composed of keywords
     * <p>
     *     Builds a keyword string that is composed of all (Maximum 50) of the product and tree species keywords
     *     that were found at the associated URL. The string of keywords is separated by spaces.
     * </p>
     * @return String, a concatenation of all the product and species keywords found at a specific URL.
     */
    String buildKeywordList() {
        int i, j;
        boolean done;
        String KeywordList = "";

        /*
         * Add the keywords
         */
        int [] searchKeywordIDs = spiderDB.getKeyIDs();
        String [] searchKeywords = spiderDB.getKeywords();

        for (i=0; i<keywordCount; i++) {
            j=0;
            done = false;
            while (!done && j<searchKeywordIDs.length) {
                if (keywords[i] == searchKeywordIDs[j]) {
                    KeywordList += searchKeywords[j] +",";
                    done = true;
                }
                j++;
            } // while
            //System.out.println("buildKeywordList:"+KeywordList);
        } // i

        /*
         * Add the species
         */
        int [] searchSpeciesIDs = spiderDB.getSpeciesIDs();
        String [] searchSpecies = spiderDB.getSpecies();

        for (i=0; i<speciesCount; i++) {
            j = 0;
            done = false;
            while (!done && j < searchSpeciesIDs.length) {
                if (species[i] == searchSpeciesIDs[j]) {
                    KeywordList += searchSpecies[j]+",";
                    done = true;
                }
                j++;
            } // while
        } // i

        KeywordList = KeywordList.substring(0,KeywordList.length()-1); // remove trailing ","

        if (KeywordList.length() > MAX_KEYWORD_LIST_LENGTH)
            KeywordList = KeywordList.substring(0, MAX_KEYWORD_LIST_LENGTH-1);

        return KeywordList;
    }


    /**
     * load keywords associated with a specific link
     * <p>
     * Retrieves the list of keywords from the mysql database for the linkID supplied in the parameter list.
     * </p>
     * @param linkID int identifying the link for which the keywords are to be loaded for
     * @since Version 1.0, 16-October-2019
     */
    void load(int linkID) {
        PreparedStatement st;
        ResultSet rs;
        Connection connection = control.getMySQLConnect().getConnection();
        String query = "SELECT keywordID FROM KeywordLinkage where linkID = ?";
        keywordCount = 0;

        if (linkID > 1) { // linkID is valid
            try {
                st = connection.prepareStatement(query);
                st.setInt(1, linkID);
                rs = st.executeQuery();
                while(rs.next()) {
                    this.keywords[keywordCount] = rs.getInt("keywordID");
                    keywordCount++;
                } // while
                st.close();
            } catch (java.sql.SQLException e) {
                e.printStackTrace(System.out);
                this.control.getLogger().WriteErrMsg(e, "N/A", linkID,
                        "UW_KnowledgeBase.loadKeywords Exception encountered during mysql query for",
                        "keywords related to specified linkID.", true);
            } // try/catch
        } // linkID valid
    } // loadKeywords


    /**
     * Stores keywords associated with a specific link
     * <p>
     * Stores the list of product and species keywords found at the URL in the mysql database for the specified linkID.
     * the contents of the keywords and species vectors are stored in the KeywordLinkage and SpeciesLinkage mysql tables,
     * respectively. The delete method should be called before calling this method.
     * </p>
     * @param linkID int identifying the link for which the keywords are to be associated with.
     * @since Version 1.0, 16-October-2019
     * @return boolean true if operation completed without error, false if errors prevented operation from completing
     *         successfully.
     */
    boolean save(int linkID) {
        int i;
        PreparedStatement st;
        Connection connection = control.getMySQLConnect().getConnection();

        if (linkID > 1) { // linkID is valid
            String keywordInsert = "insert into KeywordLinkage values (?, ?)";  // linkID, keywordID

            for (i=0; i<keywordCount; i++) {
                //this.control.getLogger().statusMonitor.appendToProcessLog("Saving keyword "+keywords[i]+ " for " + linkID);
                try {
                    st = connection.prepareStatement(keywordInsert);
                    st.setInt(1, linkID);
                    st.setInt(2, keywords[i]);
                    st.executeUpdate();
                    st.close();
                } catch (java.sql.SQLException e) {
                    e.printStackTrace(System.out);
                    this.control.getLogger().WriteErrMsg(e, "N/A", linkID,
                            "Keywords.saveKeywords Exception encountered during insertion of",
                            "keyword set related to specified linkID.", true);
                    return false;
                } // try/catch
            } // keywordCount

            String speciesInsert = "insert into SpeciesLinkage values (?, ?)";  // linkID, keywordID
            for (i=0; i<speciesCount; i++) {
                //this.control.getLogger().statusMonitor.appendToProcessLog("Saving species "+species[i]+ " for " + linkID);
                try {
                    st = connection.prepareStatement(speciesInsert);
                    st.setInt(1, linkID);
                    st.setInt(2, species[i]);
                    st.executeUpdate();
                    st.close();
                } catch (java.sql.SQLException e) {
                    e.printStackTrace(System.out);
                    this.control.getLogger().WriteErrMsg(e, "N/A", linkID,
                            "Keywords.saveKeywords Exception encountered during insertion of",
                            "tree species set related to specified linkID.", true);
                    return false;
                } // try/catch
            } // speciesCount
        } else { // linkID valid?
            this.control.getLogger().WriteErrMsg(null, "N/A", linkID,
                    "saveKeywords: Crawler attempted to save keyword and species associations",
                    "for an invalid linkID: "+linkID, true);
            return false;
        }

        return true;
    } // saveKeywords


    /**
     * Deletes the keywords associated with a specific link
     * <p>
     * Deletes the list of product and species keywords found for the linkID specified from the KeywordLinkage and
     * SpeciesLinkage tables.  This method should be called before attempting a call to the save method.
     * </p>
     * @param linkID int identifying the link for which the keyword associations are to be removed.
     * @since Version 1.0, 16-October-2019
     * @return boolean true if operation completed without error, false if errors prevented operation from completing
     *         successfully.
     */
    boolean delete(int linkID) {
        PreparedStatement st;
        Connection connection = control.getMySQLConnect().getConnection();

        try {
            String productLinkRemoval = "delete from KeywordLinkage where linkID = ?";  // linkID
            st = connection.prepareStatement(productLinkRemoval);
            st.setInt(1, linkID);
            st.executeUpdate();
            st.close();

            String speciesLinkRemoval = "delete from SpeciesLinkage where linkID = ?";  // linkID
            st = connection.prepareStatement(speciesLinkRemoval);
            st.setInt(1, linkID);
            st.executeUpdate();
            st.close();
        } catch (java.sql.SQLException e) {
            e.printStackTrace(System.out);
            this.control.getLogger().WriteErrMsg(e, "N/A", linkID,
                    "Keywords.deleteKeywords Exception encountered during deletion of",
                    "product and species keyword linkages for the specified linkID.", true);
            return false;
        }

        return true;
    }

}

