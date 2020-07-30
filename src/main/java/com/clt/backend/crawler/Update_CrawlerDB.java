/*
 *    class: Update_CrawlerDB
 * modified: 09-March-2018
 *  purpose: 
 */

package com.clt.backend.crawler;

import com.clt.backend.binaryClassifier.BinaryFilteredClassifer;
import org.jsoup.nodes.Document;
import com.clt.backend.crawler.HibernateDataInjector;

import java.sql.*;

//import java.io.IOException;
//import org.jsoup.Jsoup;


/**
 *
 * @author thomas
 */
public class Update_CrawlerDB {
    SpiderSQLConnect dBase=null;
    Connection connection;
    CrawlerStatus statusMonitor;
    HibernateDataInjector dataInjector;
    CrawlerErrorLogger ErrorLog = null;
    CrawlerDB_Interface crawlerDB = null;
    spiderData spiderLib;
    
    public Update_CrawlerDB(HibernateDataInjector di, CrawlerStatus sm) {
        this.dataInjector = di;
        this.statusMonitor = sm;

        dBase = new SpiderSQLConnect();
        connection = dBase.dbConnect();
        
        statusMonitor.appendToProcessLog("Update_Crawler DB Method running! This may take a while...\n");

        ErrorLog = new CrawlerErrorLogger(dataInjector, statusMonitor);
        spiderLib = new spiderData(ErrorLog, statusMonitor);
        crawlerDB = new CrawlerDB_Interface(dBase, connection, ErrorLog);
    } // Constructor
    
    
    public void finish() {
        statusMonitor.appendToProcessLog("\n DB Update Complete!\n");
        
        dBase.dbClose();
    }
    
    
    /*
     *   method: URL_Exclude_Search
     * modified: 20-February-2018
     *  purpose:
     */
    public void doUpdate() {
        Statement st;
        PreparedStatement pt;
        ResultSet rs;
        int linkID;
        String url, synopsis;
        Document doc=null;
        boolean isRelevant;
       
        String getUpdateLinks = "select linkID, linkURL from InformationLink "
	    +"where status=10 and downloadPath =''";
        String updateLink = "Update InformationLink set abstract=?, isRelevant=? "+
                "where linkID = ?";
	
        try {
            st = connection.createStatement();
            rs = st.executeQuery(getUpdateLinks);
            
            while(rs.next()) {
                linkID = rs.getInt("linkID");
                url = rs.getString("linkURL");
            
                synopsis = TextAnalyzer.extractSummary(url);
                isRelevant = BinaryFilteredClassifer.getBinaryRelevance(synopsis);
                
                synopsis = synopsis.substring(0, Math.min(1024, synopsis.length()));
               
                System.out.println("<<"+url+">>");
                System.out.println("Relevant ="+isRelevant);
                System.out.println(synopsis);
                System.out.println("------------------------------------------------------------");
                
                pt = connection.prepareStatement(updateLink);
                pt.setString  (1, synopsis);
                pt.setBoolean (2, isRelevant);
                pt.setInt     (3, linkID);
                
                pt.execute();
                pt.close();
            } // while
            
         
	}  catch(SQLException e) {
            System.out.println("SQLException: " + e.getMessage());  
        }  catch(Exception e) {
            System.out.println("ERROR during Information Link Update");
            System.out.println("General Exception: " + e.getMessage());
            ErrorLog.WriteErrMsg(e, "", 0, "Error: Exception raised durin InformationLink update", 
                                 "using Aylien API key sentence extractor",  true);
        } // try/catch block 
    } // URL_Exclude_Search

    public void RemoveDuplicates () {
        Statement st;
        PreparedStatement pt, pt_Cnt;
        ResultSet rs, pt_rs, pt_Cnt_rs;
        int linkID, dupCount, orig_linkID;
        String linkURL, searchURL, orig_linkURL;
        spiderURL url;
        
        String getURLS = "select linkID, linkURL from InformationLink where linkURL like '%#%'";
        String getDups = "select linkID, linkURL from InformationLink where linkURL = ? and linkID != ?";
        String getDupCount = "select count(linkID) from InformationLink where linkURL = ? and linkID != ?";
        
        try {
            st = connection.createStatement();
            rs = st.executeQuery(getURLS);
            
            while(rs.next()) {
                linkID = rs.getInt("linkID");
                linkURL = rs.getString("linkURL");
                
                url = new spiderURL(linkURL, spiderLib, dBase, connection, ErrorLog);
                searchURL = url.path();
                
                pt_Cnt = connection.prepareStatement(getDupCount);
                pt_Cnt.setString  (1, searchURL);
                pt_Cnt.setInt     (2, linkID);
                pt_Cnt_rs = pt_Cnt.executeQuery();
                
                if (pt_Cnt_rs.next()) 
                    dupCount = pt_Cnt_rs.getInt(1); 
                else 
                    dupCount = 0;
                pt_Cnt_rs.close();
                
                if (dupCount > 0) {
                    pt = connection.prepareStatement(getDups);
                    pt.setString  (1, searchURL);
                    pt.setInt     (2, linkID);
                    pt_rs = pt.executeQuery();
                    while(pt_rs.next()) {
                        orig_linkID = pt_rs.getInt("linkID");
                        orig_linkURL = pt_rs.getString("linkURL");
                        
                        System.out.println("Orig-->"+orig_linkID+":"+orig_linkURL);
                    }
                    System.out.println("  DELETE <<" + linkID + ">> " + linkURL);
                    
                    crawlerDB.deleteInfoLink(linkID);
                    
                    System.out.println(" ");
                    pt_rs.close();
                } // dupCount > 0
            } // while
            rs.close();
            
        }  catch(SQLException e) {
            System.out.println("SQLException: " + e.getMessage());  
        }  catch(Exception e) {
            System.out.println("ERROR during Information Link Update");
            System.out.println("General Exception: " + e.getMessage());
            ErrorLog.WriteErrMsg(e, "", 0, "Error: Exception raised during InformationLink update", 
                                 "using duplicate url search and destroy",  true);
        } // try/catch block 
        
    } // remove Duplicatess 
    
    public void RemoveURLDirectives() {
        Statement st;
        PreparedStatement pt;
        ResultSet rs;
        int linkID;
        int count=0;
        String linkURL, correctedURL;
        spiderURL url;
        
        String getURLS = "select linkID, linkURL from InformationLink where linkURL like '%#%'";
        String updateLink = "Update InformationLink set linkURL=? where linkID = ?";
        try {
            st = connection.createStatement();
            rs = st.executeQuery(getURLS);
            
            while(rs.next()) {
                linkID = rs.getInt("linkID");
                linkURL = rs.getString("linkURL");
                
                url = new spiderURL(linkURL, spiderLib, dBase, connection, ErrorLog);
                correctedURL = url.path();
                        
                if (correctedURL.charAt(correctedURL.length()-1) == '/')
                    correctedURL = correctedURL.substring(0,correctedURL.length()-1);
            
                System.out.println(linkURL);
                pt = connection.prepareStatement(updateLink);
                pt.setString  (1, correctedURL);
                pt.setInt     (2, linkID);
                
                pt.execute();
                pt.close();
                System.out.println("   --->"+correctedURL);
            }
            
        }  catch(SQLException e) {
            System.out.println("SQLException: " + e.getMessage());  
        }  catch(Exception e) {
            System.out.println("ERROR during Information Link Update");
            System.out.println("General Exception: " + e.getMessage());
            ErrorLog.WriteErrMsg(e, "", 0, "Error: Exception raised during InformationLink update", 
                                 "using duplicate url search and destroy",  true);
        } // try/catch block 
    } // RemoveURLDirectives
    
    
    public void RemoveUNCrawledDuplicates () {
        Statement st;
        PreparedStatement pt, pt_Cnt;
        ResultSet rs, pt_rs, pt_Cnt_rs;
        int linkID, dupCount, orig_linkID;
        int count=0;
        String linkURL, searchURL, orig_linkURL;
        spiderURL url;
        
        String getURLS = "select linkID, linkURL from InformationLink where status =30 and linkID >2459400";
        String getDups = "select linkID, linkURL from InformationLink where linkURL = ? and linkID != ?";
        String getDupCount = "select count(linkID) from InformationLink where linkURL = ? and linkID != ?";
        
        try {
            st = connection.createStatement();
            rs = st.executeQuery(getURLS);
            
            while(rs.next()) {
                orig_linkID = rs.getInt("linkID");
                orig_linkURL = rs.getString("linkURL");
                
                url = new spiderURL(orig_linkURL, spiderLib, dBase, connection, ErrorLog);
                searchURL = url.path();
                
                pt_Cnt = connection.prepareStatement(getDupCount);
                pt_Cnt.setString  (1, searchURL);
                pt_Cnt.setInt     (2, orig_linkID);
                pt_Cnt_rs = pt_Cnt.executeQuery();
                
                if (pt_Cnt_rs.next()) 
                    dupCount = pt_Cnt_rs.getInt(1); 
                else 
                    dupCount = 0;
                pt_Cnt_rs.close();
                
                if (dupCount > 0) {
                    pt = connection.prepareStatement(getDups);
                    pt.setString  (1, searchURL);
                    pt.setInt     (2, orig_linkID);
                    pt_rs = pt.executeQuery();
                    while(pt_rs.next()) {
                        linkID = pt_rs.getInt("linkID");
                        linkURL = pt_rs.getString("linkURL");
                        
                        System.out.println("Orig-->"+orig_linkID+":"+orig_linkURL);
                        System.out.println("  DELETE <<" + linkID + ">> " + linkURL);
                    
                        crawlerDB.deleteInfoLink(linkID);
                    } // while results
                    
                    System.out.println(" ");
                    pt_rs.close();
                } // dupCount > 0
            } // while
            rs.close();
            
        }  catch(SQLException e) {
            System.out.println("SQLException: " + e.getMessage());  
        }  catch(Exception e) {
            System.out.println("ERROR during Information Link Update");
            System.out.println("General Exception: " + e.getMessage());
            ErrorLog.WriteErrMsg(e, "", 0, "Error: Exception raised during InformationLink update", 
                                 "using duplicate url search and destroy",  true);
        } // try/catch block 
        
    } // RemoveUNCrawledDuplicatess 
    
    
} // class Clean_CrawlerDB 
