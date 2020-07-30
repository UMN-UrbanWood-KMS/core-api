/*
 * modified: 13-March-2018
 *  purpose: 
 */

package com.clt.backend.crawler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

public class DB_Stats {

    public DB_Stats() {
        SpiderSQLConnect dBase=null;
        Connection connection;       
        Statement st;
        ResultSet rs;
        int linkID, i;
        String mainURL;
        int keywordCount, resourceCount, linkCount, exploredCount;
        int junkLinkCount, errorCount;
        
        PreparedStatement keyword_Stmt = null;
        PreparedStatement allLinks_Stmt = null;
        PreparedStatement resource_Stmt = null;
        PreparedStatement junkLink_Stmt = null;
        PreparedStatement errorLink_Stmt = null;
        
        ResultSet keyword_rs, allLinks_rs, resource_rs;
        ResultSet junkLink_rs, errorLink_rs;
        
        String getMainURL = "select distinct(mainURL) from InformationLink order by mainURL";
        String allLinks = "select count(linkID) from InformationLink where mainURL = ?";
        String keywordLinks = "select count(linkID) from InformationLink where mainURL = ? " +
                   "and keywordCount > 0";
        String ResourceLinks = "select count(linkID) from InformationLink where mainURL = ? " +
                   "and downloadPath >''";
        String JunkLinks = "select count(linkID) from InformationLink where mainURL = ? " +
                   "and (status = 0 or status = 5)";
        String ErrorLinks ="select count(linkID) from InformationLink where mainURL = ? " +
                 "and status = 50";
        
        try {
            dBase = new SpiderSQLConnect();
            connection = dBase.dbConnect();
            
            st = connection.createStatement();
            rs = st.executeQuery(getMainURL);
            
            System.out.println("mainURL Total-links Explored-Links keyword-links resource-links no-keyword-links error-links");
            
            while (rs.next()) { // iterate through the resultset
                mainURL = rs.getString("mainURL");
                
                keyword_Stmt = connection.prepareStatement(keywordLinks);
                keyword_Stmt.setString    (1, mainURL);
                keyword_rs = keyword_Stmt.executeQuery();
                keyword_rs.next();
                keywordCount = keyword_rs.getInt(1);
                
                allLinks_Stmt = connection.prepareStatement(allLinks);
                allLinks_Stmt.setString    (1, mainURL);
                allLinks_rs =  allLinks_Stmt.executeQuery();
                allLinks_rs.next();
                linkCount = allLinks_rs.getInt(1);
                
                resource_Stmt = connection.prepareStatement(ResourceLinks);
                resource_Stmt.setString    (1, mainURL);
                resource_rs  = resource_Stmt.executeQuery();   
                resource_rs.next();
                resourceCount = resource_rs.getInt(1);
                          
                junkLink_Stmt = connection.prepareStatement(JunkLinks);
                junkLink_Stmt.setString    (1, mainURL);
                junkLink_rs = junkLink_Stmt.executeQuery(); 
                junkLink_rs.next();                 
                junkLinkCount =junkLink_rs.getInt(1);
                
                errorLink_Stmt = connection.prepareStatement(ErrorLinks);
                errorLink_Stmt.setString    (1, mainURL);
                errorLink_rs =  errorLink_Stmt.executeQuery();
                errorLink_rs.next();
                errorCount = errorLink_rs.getInt(1);
                 
                exploredCount = resourceCount + keywordCount + junkLinkCount + errorCount;
                
                System.out.println(mainURL+","+linkCount+","+exploredCount+","+
                                   keywordCount+","+resourceCount+","+junkLinkCount+","+errorCount);
            } // rs.next
        } catch(Exception e) {
            System.out.println("ERROR during mainURL check correct query/update function!");
            System.out.println("General Exception: " + e.getMessage());
            e.printStackTrace(System.out);
        } // try/catch block
        
        dBase.dbClose();
    } // URL_Stat


}