/*
 *    class: Clean_CrawlerDB
 * modified: 31-October-2018
 *  purpose:
 */

package com.clt.backend.crawler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 *
 * @author thomas
 */
public class Clean_CrawlerDB {
    SpiderSQLConnect dBase=null;
    Connection connection;
    CrawlerStatus statusMonitor;
    HibernateDataInjector dataInjector;
    CrawlerErrorLogger ErrorLog = null;
    CrawlerDB_Interface crawlerDB = null;
    spiderData spiderLib;
    
    public Clean_CrawlerDB(HibernateDataInjector di, CrawlerStatus sm) {
        dBase = new SpiderSQLConnect();
        connection = dBase.dbConnect();
        this.dataInjector = di;
        this.statusMonitor = sm;

        statusMonitor.appendToProcessLog("Clean_Crawler DB Method running! This may take a while...\n");

        ErrorLog = new CrawlerErrorLogger(dataInjector, statusMonitor);
        spiderLib = new spiderData(ErrorLog, statusMonitor);
        crawlerDB = new CrawlerDB_Interface(dBase, connection, ErrorLog);
    } // Constructor
    
    
    public void finish() {
        statusMonitor.appendToProcessLog("\n DB Clean Complete!\n");
        
        dBase.dbClose();
    }
    
    
    /*
     *   method: URL_Exclude_Search
     * modified: 20-February-2018
     *  purpose:
     */
    public void URL_Exclude_Search() {
        Statement st = null;
        PreparedStatement pt = null;
        ResultSet rs = null;
        int infoLinkCount=0, sourceIDCount=0, destIDCount=0, KeywordLinkCount=0;
        
        
        String deleteLinks = "delete from InformationLink where mainURL in " + 
                                    "(select mainURL from ExcludedSites)";
        String getLinkCount = "select count(linkID) from InformationLink where mainURL in " + 
                                    "(select mainURL from ExcludedSites)";

        statusMonitor.appendToProcessLog("Deleting links named in ExludedSites table...");

        try {
            st = connection.createStatement();
            rs = st.executeQuery(getLinkCount);
            rs.next();
            infoLinkCount = rs.getInt(1);
            
            if (infoLinkCount > 0)  {
                pt = connection.prepareStatement(deleteLinks);
                pt.execute();
                pt.close();
            }
        }  catch(Exception e) {
            statusMonitor.appendToErrorLog("ERROR during excluded keyword / subURL clean of InformationLinks!\n");
            statusMonitor.appendToErrorLog("General Exception: " + e.getMessage()+"\n");

            ErrorLog.WriteErrMsg(e, "", 0, "Error: Exception raised during excluded keyword / subURL", 
                                 "clean of InformationLinks!",  true);
            e.printStackTrace();
            return;
        } // try/catch block    
        
        statusMonitor.appendToProcessLog("Done!\n\n");
        statusMonitor.appendToProcessLog( "Deleting unmatched keyword/Information links...\n");

        String deleteKeywordLinkage = "delete from KeywordLinkage where linkID not in " +
                                           "(select linkID from InformationLink)";
        String getKeywordLinkageCount = "select count(linkID) from KeywordLinkage where linkID not in " +
                                           "(select linkID from InformationLink)";
        try {
            st = connection.createStatement();
            rs = st.executeQuery(getKeywordLinkageCount);
            rs.next();
            KeywordLinkCount = rs.getInt(1);
            
            if (KeywordLinkCount > 0) {
                pt = connection.prepareStatement(deleteKeywordLinkage);
                pt.execute();
                pt.close();
            }
        }  catch(Exception e) {
            statusMonitor.appendToErrorLog("ERROR during excluded keyword linkage cleaning\n");
            statusMonitor.appendToErrorLog("General Exception: " + e.getMessage()+"\n");
            ErrorLog.WriteErrMsg(e, "", 0, "Error: Exception raised during removal of keyword linkages to", 
                                 "deleted InformationLinks!",  true);
            e.printStackTrace();
            return;
        } // try/catch block    

        statusMonitor.appendToProcessLog("Done!\n\n");
        statusMonitor.appendToProcessLog("Deleting unmatched Referrer to /Information links...\n");

        String deleteReferrerSourceLinks = "delete from ReferrerTrack where sourceID not in " +
                                             "(select linkID from InformationLink)";
        String getSourceLinkCount = "select count(sourceID) from ReferrerTrack where sourceID not in " +
                                             "(select linkID from InformationLink)";
        try {
            st = connection.createStatement();
            rs = st.executeQuery(getSourceLinkCount);
            rs.next();
            sourceIDCount = rs.getInt(1);
            
            if (sourceIDCount > 0) {
                pt = connection.prepareStatement(deleteReferrerSourceLinks);
                pt.execute();
                pt.close();
            }
        }  catch(Exception e) {
            statusMonitor.appendToErrorLog("ERROR during excluded ReferrerTrack sourceID linkage cleaning.\n");
            statusMonitor.appendToErrorLog("General Exception: " + e.getMessage()+"\n");
            ErrorLog.WriteErrMsg(e, "", 0, "Error: Exception raised during removal of referrer source", 
                                 "links to deleted InformationLinks!",  true); 
            e.printStackTrace();
            return;
        } // try/catch block  

         statusMonitor.appendToProcessLog("Done!\n\n");
        statusMonitor.appendToProcessLog("Deleting unmatched Referrer from /Information links...\n");

        
        String deleteReferrerDestLinks = "delete from ReferrerTrack where destID not in " +
                                             "(select linkID from InformationLink)";
        String getDestLinkCount = "select count(destID) from ReferrerTrack where destID not in " +
                                             "(select linkID from InformationLink)";
         try {
            st = connection.createStatement();
            rs = st.executeQuery(getDestLinkCount);
            rs.next();
            destIDCount = rs.getInt(1);
            
            if (destIDCount > 0) {
                pt = connection.prepareStatement(deleteReferrerDestLinks);
                pt.execute();
                pt.close();
            }
        }  catch(Exception e) {
            statusMonitor.appendToErrorLog("ERROR during excluded ReferrerTrack destID linkage cleaning\n");
            statusMonitor.appendToErrorLog("General Exception: " + e.getMessage()+"\n");
            ErrorLog.WriteErrMsg(e, "", 0, "Error: Exception raised during removal of referrer destination", 
                                 "links to deleted InformationLinks!",  true);
            e.printStackTrace();
            return;
        } // try/catch block

        statusMonitor.appendToProcessLog("Done!\n\n");

        statusMonitor.appendToProcessLog("  InformationLinks named in ExludedSites and deleted: " + infoLinkCount+"\n");
        statusMonitor.appendToProcessLog("           Accompanying KeywordLinkage links deleted: " + KeywordLinkCount+"\n");
        statusMonitor.appendToProcessLog("     Accompanying source ReferrerTrack Links deleted: " + sourceIDCount+"\n");
        statusMonitor.appendToProcessLog("Accompanying destination ReferrerTrack Links deleted: " + destIDCount+"\n");
    } // URL_Exclude_Search
    
    
    /*
     *   method: keyword_subURL_Exclude_Search
     * modified: 20-February-2018
     *  purpose:
     */
    public void keyword_subURL_Exclude_Search() {
        Statement st = null;
        ResultSet rs = null;
        int linkID, i, subURL_delete_Count = 0, xk_delete_Count=0;
        boolean deleted;
        String url;
        String getURLs = "SELECT linkID, linkURL from InformationLink";
        
        String subURL[] = spiderLib.getSubURL_Excludes();
        String xKeyword[] = spiderLib.getExcludeKeywords();
        
        try {
            st = connection.createStatement();
            rs = st.executeQuery(getURLs);
            
            while (rs.next()) { // iterate through the java resultset
                linkID = rs.getInt("linkID");
                url = rs.getString("linkURL");
                
                deleted = false;
                for (i=0; i<spiderLib.getSubURL_ExcludeCount(); i++){
                   if (url.contains(subURL[i])) {
                       crawlerDB.deleteInfoLink(linkID);
                       subURL_delete_Count++;
                       deleted = true;
                   } 
                }
                
                if (!deleted) {
                    for (i=0; i<spiderLib.getExcludeKeywordCount(); i++) {
                       if (url.contains(xKeyword[i])) {
                            //System.out.println("URL:"+url+" Contains:(K) "+xKeyword[i]);
                            crawlerDB.deleteInfoLink(linkID);
                            xk_delete_Count++; 
                       }
                    }
                }
                
                
            } // rs.next
            
            statusMonitor.appendToProcessLog("              Excluded subURL matching Links Deleted: "+ subURL_delete_Count+"\r\n");
            statusMonitor.appendToProcessLog("     Links with URL containg exclude keyword deleted: "+ xk_delete_Count+"\r\n");
            
        } catch(Exception e) {
            statusMonitor.appendToErrorLog("ERROR during keyword list update function!\r\n");
            statusMonitor.appendToErrorLog("General Exception: " + e.getMessage()+"\r\n");
            //e.printStackTrace(System.out);
        } // try/catch block  
        
        dBase.dbClose();
    } // RoomService
    
    
    public void RemoveInvalidResourceLinks(){
        spiderURL url = new spiderURL(spiderLib, ErrorLog);
        String InvalidResource[] = url.getInvalidResourceTypes();
        int i, rows;
        PreparedStatement pt = null;
        String deleteInvalids = "delete from InformationLink where linkURL like ?";
        String resourceType;
        
         statusMonitor.appendToProcessLog("Invalid Resource Link Search....\r\n");
        
         try {
            for (i=0; i<InvalidResource.length; i++) {
                pt = connection.prepareStatement(deleteInvalids);
                resourceType ="%"+InvalidResource[i]+"%";
                
                pt.setString (1, resourceType);
                
                rows = pt.executeUpdate(); 
                System.out.print(InvalidResource[i]+ "--->"+ rows+"\r\n"); 
                
                pt.close();
            }
        }  catch(Exception e) {
            statusMonitor.appendToErrorLog("ERROR during excluded RemoveInvalidResourceLinks\r\n");
            statusMonitor.appendToErrorLog("General Exception: " + e.getMessage()+"\r\n");
            ErrorLog.WriteErrMsg(e, "", 0, "Error: Exception raised during removal of invalid Resource", 
                                 "links",  true);
            //e.printStackTrace();
        } // try/catch block
    } // RemoveInvalidResourceLinks
    
} // class Clean_CrawlerDB 
