/*
 *    Class: FindKeywords
 *   Author: Ed Thomas
 * Modified: 1-December-2017
 *  Purpose:
 *     Note: Keywords are stored in a mysql database and regularly updated,
 *           maintained. each search session would begin by loading the 
 *           keyword set. In addition, data found could be indexed back to 
 *           and categorized by the keywords it contained.
 *
 *   Future: We could assign values to the keywords and computed a weighted 
 *           significance  for each web page visited.
 */

package com.clt.backend.crawler;

public class FindKeywords
{
    private static final int MAX_KEYWORDS = 100;
    
    String Text;
    int matchCount, matchingKeywordID [ ];
    boolean extendedMatch;
    spiderData searchLib;
    
    
    public FindKeywords(String text, spiderData spiderLib) {
	this.Text = text.toUpperCase();
        //this.keyword = keyword;
        //this.keyID = keyID;
        //this.keywordCount = keywordCount;
        this.extendedMatch = false;
        this.searchLib = spiderLib;
        this.matchCount = 0;
    } //FindKeywords constructor


    public FindKeywords() {
	this.Text = null;
        this.searchLib = null;
        this.extendedMatch = false;
        this.matchCount = 0;
    } //FindKeywords empty constructor

   
    public void setSearchText(String text) {
	this.Text = text.toUpperCase();
    }

    
    public void setKeywordLibrary(spiderData spiderLib) {
        this.searchLib = spiderLib;
    }// setKeywords
    
    
    
    /*
     *   method: find
     *   author: Ed Thomas
     * modified: 3-January-2018
     *  returns: (int) Number of matching keywords. 
     *     note: Matching keyword index numbers are stored in the class varible matchingKeyword
     */
    public int find() {
	    int i;
	    boolean done = false;

	    this.matchCount = 0;
	    this.matchingKeywordID = new int[MAX_KEYWORDS];
	    this.extendedMatch = false;
	
        String keyword[] = searchLib.getKeywords();
        int keyID[] = searchLib.getKeyIDs();
        
	    // On the first pass, we search only for CLT specific keywords.  If none of these
	    // are found, then there is no reason to search for any other keywords.
	
	    i = 0;
	    while (keyID[i] < 200 && !done && i < searchLib.getKeywordCount()) {
	        if (Text.contains(keyword[i])== true) {
		        matchingKeywordID[matchCount] = keyID[i];
		        matchCount++;

		        if (matchCount >= MAX_KEYWORDS)
		        done = true;
	        } // keyword found
	        i++;
	    } // while

	    if (matchCount > 3) { // ensures CLT specific keyword(s) found before performing remaining search.
	        while (i < searchLib.getKeywordCount() && !done) {
		        if (Text.contains(keyword[i])== true) {
		            matchingKeywordID[matchCount] = keyID[i];
		            matchCount++;

		            if (!extendedMatch) extendedMatch = true;
			
		            if (matchCount >= MAX_KEYWORDS)
			            done = true;
		        } // keyword found
                i++;
	        } // while
	    } // matchCount > 0
	
	    return matchCount;
    } // find


    /*
     *   method: find2
     *   author: Ed Thomas
     * modified: 3-January-2018
     *  returns: (int) Number of matching keywords.
     *     note: this is a continuation search used to include the admin supplied keywords in the list
     *           of relevant keywords found for the web page/resource file.
     */
    public int find2() {
	    int i, j;
	    boolean duplicate, done = false;

	    String keyword[] = searchLib.getKeywords();
        int keyID[] = searchLib.getKeyIDs();

	    i = 0;
	    while (!done && i < searchLib.getKeywordCount()) {
	        if (Text.contains(keyword[i])== true) {
                j = 0;
                duplicate = false;
                while (!duplicate && j < matchCount){
                    if (matchingKeywordID[j] == keyID[i])
                        duplicate = true;
                    j++;
                } // duplicate Search loop

                if (!duplicate) {
                    matchingKeywordID[matchCount] = keyID[i];
                    matchCount++;
                }

		        if (matchCount >= MAX_KEYWORDS) {
                    done = true;
                    System.out.println(MAX_KEYWORDS + "Find2: Pass 1: Maximum number of keyword hits found, search stopping");
                } // if
	        } // keyword found
	        i++;
	    } // while

	    return matchCount;
    } // find2


    public boolean isExtendedMatch() {
        return this.extendedMatch;
    }

    public int getKeywordMatchCount() {
	return this.matchCount;
    }

    public int[] getMatching() {
	return this.matchingKeywordID;
    }
} // class FindKeywords
