/*
 *    class: CLTDataLink
 * modified: 20-April-2017
 *  purpose: Storage and manipulation class for InformationLink data elements. The
 *           main reason for the the creation of this class was to facilitate 
 *           arbitration between an existing link and a data update, be it from a 
 *           manual update via the excel interface, or from the crawler revisiting a
 *           link and needing to revise or update it.
 */

package com.clt.backend.crawler;

import java.sql.Date;

public class CLTDataLink {
    int linkID;
    int level;
    int status;
    int countryCode;
    int languageCode;
    int keywordCount;
    String mainURL;
    String linkURL;
    String linkTitle;
    String linkType;
    String category;
    String synopsis;
    String authors;
    String keywords;
    String year;
    Date discovered;
    Date lastExplored;
    boolean goLive;
    boolean isRelevant;
    
    
    CLTDataLink(int ID) {
        this.linkID = ID;
        this.level = 0;
        this.status = 0;
        this.countryCode = 0;
        this.languageCode = 0;
        this.keywordCount = 0;
        this.linkURL= null;
        this.mainURL = null;
        this.linkTitle = null;
        this.linkType = null;
        this.category = null;
        this.synopsis = null;
        this.authors = null;
        this.keywords = null;
        this.year = null;
        this.discovered = null;
        this.lastExplored = null;
        this.goLive = false;
        this.isRelevant = false;
    } 
    
    
    CLTDataLink() {
        this.linkID = -1;
        this.level = 0;
        this.status = 0;
        this.countryCode = 0;
        this.languageCode = 0;
        this.keywordCount = 0;
        this.linkURL= null;
        this.mainURL = null;
        this.linkTitle = null;
        this.linkType = null;
        this.category = null;
        this.synopsis = null;
        this.authors = null;
        this.keywords = null;
        this.year = null;
        this.discovered = null;
        this.lastExplored = null;
        this.goLive = false;
        this.isRelevant = false;
    } 
    
    
    public void printDataLink() {
        System.out.print("-----------------------------------------------------------------\r\n");
        System.out.format("LinkID: %d  Status: %3d isLive?: %B   is Relevant?: %B\r\n", linkID, status, goLive, isRelevant);
        System.out.format("KeywordCount: %3d   linkLevel: %2d  CountryCode: %3d languageCode: %3d\r\n", keywordCount, level, countryCode, languageCode);
        System.out.format("Discovered: %s   Last Explored: %s\r\n", discovered, lastExplored);
        System.out.format("Year Publised: %4s   Category: %s   Type: %s\r\n", year, category, linkType);
        System.out.format("mainURL: %s\r\n", mainURL);
        System.out.format("linkURL: %s\r\n", linkURL);
        System.out.format("Title: %s\r\n", linkTitle);
        System.out.format("Authors: %s\r\n", authors);
        System.out.format("Abstract: %s\r\n", synopsis);
        System.out.print("-----------------------------------------------------------------\r\n");   
    } // printDataLink
    
    
    public int getLinkID() {
        return this.linkID;
    }
    
    public int getLevel() {
        return this.level;
    }
    
    public int getStatus() {
        return this.status;
    }
    
    public int getCountryCode() {
        return this.countryCode;
    }
    
    public int getLanguageCode() {
        return this.languageCode;
    }
    
    public int getKeywordCount() {
        return this.keywordCount;
    }
    
    public String getMainURL() {
        return this.mainURL;
    }
    
    public String getLinkURL() {
        return this.linkURL;
    }
    
    public String getLinkTitle() {
        return this.linkTitle;
    }
    
    public String getLinkType() {
        return this.linkType;
    }
    
    public String getCategory() {
        return this.category;
    }
    
    public String getSynopsis() {
        return this.synopsis;
    }
    
    public String getAuthors() {
        return this.authors;
    }
    
    public String getKeywords() {
        return this.keywords;
    }
    
    public String getYear() {
        return this.year;
    }
    
    public Date getDiscovered() {
        return this.discovered;
    }
    
    public Date getLastExplored() {
        return this.lastExplored;
    }
    
    public boolean getGoLive() {
        return this.goLive;
    }
    
    public boolean isLive() {
       return this.goLive;
    } // alternate method for goLive check
    
    public boolean getIsRelevant() {
        return this.isRelevant;
    }
    
    public void setLinkID(int ID) {
        this.linkID = ID;
    }
    
    public void setLevel(int l) {
        this.level = l;
    }
    
    public void setStatus(int s) {
        this.status = s;
    }
    
    public void setCountryCode(int code) {
        this.countryCode = code;
    }
    
    public void setLanguageCode(int code) {
       this.languageCode = code;
    }
    
    public void setKeywordCount(int count) {
        this.keywordCount = count;
    }
    
    public void setMainURL(String URL) {
        this.mainURL = URL;
    }
    
    public void setLinkURL(String URL) {
        this.linkURL = URL;
    }
    
    public void setLinkTitle(String title) {
        this.linkTitle = title;
    }
    
    public void setLinkType(String type) {
        this.linkType = type;
    }
    
    public void setCategory(String text) {
        this.category = text;
    }
    
    public void setSynopsis(String text) {
        this.synopsis = text;
    }
    
    public void setAuthors(String text) {
        this.authors = text;
    }
    
    public void setKeywords(String text) {
        this.keywords = text;
    }
    
    public void setYear(String text) {
        this.year = text;
    }
    
    public void setDiscovered(Date discovered) {
        this.discovered = discovered;
    }
    
    public void setLastExplored(Date explored) {
        this.lastExplored = explored;
    }
    
    public void setGoLive(boolean live) {
       this.goLive = live;
    }
    
    public void setIsRelevant(boolean relevance) {
        this.isRelevant = relevance;
    }
} // CLTDataLink