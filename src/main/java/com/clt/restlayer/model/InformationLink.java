/**
 *Storage and manipulation class for InformationLink data elements. The
 *           main reason for the the creation of this class was to facilitate 
 *           arbitration between an existing link and a data update, be it from a 
 *           manual update via the excel interface, or from the crawler revisiting a
 *           link and needing to revise or update it.
 * modified: 10-July-2018
 *
 * @author thomas
 *
 */

package com.clt.restlayer.model;

import org.hibernate.search.annotations.Field;
import org.hibernate.search.annotations.Indexed;
import org.hibernate.search.annotations.SortableField;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.sql.Date;


//import lombok.Data;


@Indexed
@Entity
@Table(name = "InformationLink")
public class InformationLink implements Serializable {

    @Id
    private int linkID;
    private String linkURL;
    private String mainURL;
    @Field
    //@SortableField disabled to test if this stops run-on log messages
    private String linkTitle;
    @Field
    private String linkType;
    @Field
    private String category;
    @Field
    private String synopsis;
    @Field
    private String authors;
    private String keywords;
    private String downloadPath;
    private Integer referrerID;
    private Date discovered;
    private Date lastExplored;
    @Field
    private Integer keywordCount;
    private Integer languageCode;  // hibernate can't set primitive types to NULL
    private Integer countryCode;
    private Integer status;
    private Integer level;
    @Field
    private Boolean goLive;
    @Field
    @SortableField
    private String year;
    private Boolean isRelevant;
    
    /*
    private InformationLink() {
    }
    
    public InformationLink(int ID) {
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
    */

    public void printInformationLink() {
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
    public void setLinkID(int linkID) {
        this.linkID = linkID;
    }


    public Integer getLevel() {
        return this.level;
    }
    public void setLevel(Integer level) {
        this.level = level;
    }


    public Integer getStatus() {
        return this.status;
    }
    public void setStatus(Integer status) {
        this.status = status;
    }


    public Integer getCountryCode() {
        return this.countryCode;
    }
    public void setCountryCode(Integer countryCode) {
        this.countryCode = countryCode;
    }


    public Integer getLanguageCode() {
        return this.languageCode;
    }
    public void setLanguageCode(Integer languageCode) {
        this.languageCode = languageCode;
    }

    public Integer getKeywordCount() {
        return this.keywordCount;
    }
    public void setKeywordCount(Integer keywordCount) {
        this.keywordCount = keywordCount;
    }


    public String getMainURL() {
        return this.mainURL;
    }
    public void setMainURL(String mainURL) {
        this.mainURL = mainURL;
    }


    public String getLinkURL() {
        return this.linkURL;
    }
    public void setLinkURL(String linkURL) {
        this.linkURL = linkURL;
    }


    public String getLinkTitle() {
        return this.linkTitle;
    }
    public void setLinkTitle(String title) {
        this.linkTitle = title;
    }


    public String getLinkType() {
        return this.linkType;
    }
    public void setLinkType(String type) {
        this.linkType = type;
    }


    public String getCategory() {
        return this.category;
    }
    public void setCategory(String text) {
        this.category = text;
    }


    public String getSynopsis() {
        return this.synopsis;
    }
    public void setSynopsis(String synopsis) {
        this.synopsis = synopsis;
    }


    public String getAuthors() {
        return this.authors;
    }
    public void setAuthors(String text) {
        this.authors = text;
    }


    public String getKeywords() {
        return this.keywords;
    }
    public void setKeywords(String text) {
        this.keywords = text;
    }


    public String getYear() {
        return this.year;
    }
    public void setYear(String text) {
        this.year = text;
    }


    public Date getDiscovered() {
        return this.discovered;
    }
    public void setDiscovered(Date discovered) {
        this.discovered = discovered;
    }


    public Date getLastExplored() {
        return this.lastExplored;
    }
    public void setLastExplored(Date explored) {
        this.lastExplored = explored;
    }


    public Boolean getIsRelevant() {
        return this.isRelevant;
    }
    public void setIsRelevant(Boolean relevance) {
        this.isRelevant = relevance;
    }


    public String getdownloadPath(){
        return this.downloadPath;
    }
    public void setdownloadPath(String path) {
        this.downloadPath = path;
    }


    public Integer getreferrerID() {
        return this.referrerID;
    }
    public void setreferrerID(Integer id) {
        this.referrerID = id;
    }


    public Boolean getgoLive(){
        return this.goLive;
    }
    public void setGoLive(Boolean live) {
        this.goLive = live;
    }
    public Boolean isLive() {
        return this.goLive;
    }

} // CLTDataLink