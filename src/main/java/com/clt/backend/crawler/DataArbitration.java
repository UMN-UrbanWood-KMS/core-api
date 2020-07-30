/*
 *    class: DataArbitration
 * modified: 13-June-2018
 *  purpose: This class examines the data elements from the three possible
 *           sources, and selects among them to build the most pertinent and 
 *           complete data picture for an URL. User-specified elements from 
 *           the optional excel file seeding is given highest priority.  Data
 *           parsed and discovered by the Grobid server, stored in the infoMap
 *           has the next highest priority. Data from the jsoup and/or url crawl
 *           has the lowest priority.
 */

package com.clt.backend.crawler;


import java.util.Map;

public class DataArbitration {
    String Title;
    String Category;
    String Authors;
    String Summary;
    String Keywords;
    String Type;
    String Year;
           
    public DataArbitration(ExcelImport excelData,  
                           CLTDataLink linkData,
                           Map<String, String> infoMap,
                           String crawlTitle, String crawlSummary, 
                           String crawlCategory, String crawlKeywords) 
    {
        String infoTitle= null, excelTitle= null, linkTitle = null;
        String infoCategory= null, excelCategory= null, linkCategory=null;
        String infoAuthors= null, excelAuthors= null, linkAuthors=null;
        String infoSummary= null, excelSummary= null, linkSummary=null;
        String infoKeywords= null, excelKeywords= null, linkKeywords=null;
        String excelType=null, linkType=null;
        String excelYear=null, linkYear=null;
        
        this.Year = null;
        this.Type = "other"; // type cannot be null
        
        if (excelData != null) {
            excelTitle = excelData.getLinkTitle();
            excelCategory = excelData.getCategory();
            excelAuthors = excelData.getAuthors();
            excelSummary = excelData.getSummary();
            excelKeywords = excelData.getKeywords();
            excelYear = excelData.getYear();
            excelType = excelData.getResourceType();
            
            //But, we don't require all fields in the excel file to be popluated.
            //So, we need to test for empty fields...
            if (excelTitle.length() <=1)  excelTitle = null;
            if (excelCategory.length() <= 1) excelCategory = null;
            if (excelAuthors.length() <= 1) excelAuthors = null;
            if (excelSummary.length() <= 1) excelSummary = null;
            if (excelKeywords.length() <= 1) excelKeywords = null;
            if (excelYear.length() <=1) excelYear = null;
            if (excelType.length() <=1) excelType = null;
        } 
         
        if (linkData != null) {
            linkTitle = linkData.getLinkTitle();
            if (linkTitle != null)
                if (linkTitle.length() <=1) 
                    linkTitle = null;
            
            linkCategory = linkData.getCategory();
            if (linkCategory != null)
                if (linkCategory.length() <=1) 
                    linkCategory = null;
            
            linkAuthors = linkData.getAuthors();
            if (linkAuthors != null)
                if (linkAuthors.length() <= 1) 
                    linkAuthors  = null;       
            
            linkSummary = linkData.getSynopsis();
            if (linkSummary != null)
                if (linkSummary.length() <= 1) 
                    linkSummary = null;    
            
            linkKeywords = linkData.getKeywords();
            if (linkKeywords != null)
                if (linkKeywords.length() <= 1) 
                    linkKeywords = null;    
            
            linkType = linkData.getLinkType();
            if (linkType != null)
                if (linkType.length() <= 1) 
                    linkType  = null;    
            
            linkYear = linkData.getYear();
            if (linkYear != null)
                if (linkYear.length() <= 1) 
                    linkYear  = null;   
        }
        
        if (infoMap != null) {
            if (infoMap.containsKey("Title")) infoTitle= infoMap.get("Title");
            if (infoMap.containsKey("Abstract")) infoSummary = infoMap.get("Abstract");
            if (infoMap.containsKey("Keywords")) infoKeywords = infoMap.get("Keywords");
            if (infoMap.containsKey("Authors")) infoAuthors = infoMap.get("Authors");
        } // check for infoMap data  
        
        /* 
         * Now that that the data elements are loaded, arbitrate giving the excel
         * data highest priority, then the infoMap sourced data, and the crawled
         * data has the lowest priority.
         *
         * Note, in several cases, not all data sources supply each data type.
         */
        
        this.Title    = arbitrate(excelTitle, linkTitle, infoTitle, crawlTitle);
        this.Category = arbitrate(excelCategory, linkCategory, null, crawlCategory);
        this.Authors  = arbitrate(excelAuthors, linkAuthors, infoAuthors, null);
        this.Summary  = arbitrate(excelSummary, linkSummary, infoSummary, crawlSummary);        
        this.Keywords = keywordArbitrate(excelKeywords, linkKeywords, infoKeywords, crawlKeywords);
        this.Year     = arbitrate(excelYear, null, linkYear, null);
        this.Type     = arbitrate(excelType, null, linkType, null);
        
        if (this.Type == null) // unless otherwise specified, default link type is other
            this.Type = "other";
         
        if (this.Category == null) // unless otherwise specified, default category is other
            this.Category = "undefined";
    } //DataArbitration
    
    
    /*
     *   method: keywordArbitrate
     * modified: 24 April 2018
     *  purpose: special purpose arbitration that picks the keyword string that 
     *           contains the most keywords (based on keyword length).  Could 
     *           alternatively be based on occurences of the delimeter string --
     *           but that seems to vary.
     */
    private String keywordArbitrate(String excel, String existing, String info, String crawl) {
        String selected = null;
        
        // Ensure that none of the keyword strings are null.
        if (excel == null) excel = " ";
        if (existing == null) existing = " ";
        if (info == null) info = " ";
        if (crawl == null) crawl = " ";
         
        
        if (excel.length() > existing.length()) 
            selected = excel;
        else 
            selected = existing;
        
        if (info.length() > selected.length()) 
            selected = info;
        
        if (crawl.length() > selected.length()) 
            selected = crawl;
        
        return selected;
    } // keywordArbitrate
    
    
    /*
     *   method: arbitrate
     * modified: 24 April 2018
     *  purpose: If data present from an excel file, then the excel data is used.
     *           if no excel data and both existing and crawl, then the newest 
     *           data from the crawl is used.
     *
     *           excel = data loaded from the excel file
     *           existing = data for a pre-existing link stored in the DB
     *           info = data gleaned from the web page/ pdf/ resource via the grobid server
     *           crawl = data from processing the html page via the jsoup methods
     */
    private String arbitrate(String excel, String existing, String info, String crawl) {
        String selected = null;
        
        if (excel != null) {    // data from the excel load has the highest priority
            selected = excel;
        } else {
            if (info != null) { // data from the grobid infomap has the next highest
                selected = info;
            } else {
                if (existing == null && crawl != null) {
                    selected = crawl;
                } else if (existing != null && crawl == null){
                    selected = existing;
                } else if (existing != null && crawl != null){
                    selected = crawl;
                } 
            } // info != null
        } // excel != null
        
        return selected;
    } // arbitrate
 
    
    private String cleanString(String str) {
        int pos;
        String Cleaned;
    
        Cleaned = str.replace("\\", " "); 
        Cleaned = Cleaned.replace("'", " ");
        Cleaned = Cleaned.trim(); 
   
        return Cleaned;
  } // cleanString
    
    public String title() {
        return this.Title;
    }
    
    public String keywords() {
        return this.Keywords;
    }
    
    public String summary() {
        return this.Summary;
    }
    
    public String authors() {
        return this.Authors;
    }
    
    public String category() {
        return this.Category;
    }
    
    public String year() {
        return this.Year;
    }
    
    public String type() {
        return this.Type;
    }
} // class DataArbitration