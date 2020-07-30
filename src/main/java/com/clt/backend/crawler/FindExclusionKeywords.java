/*
 *    Class: FindExclusionKeywords
 *   Author: Ed Thomas
 * Modified: 31-October-2018
 *  Purpose:
 *     Note: Searches for exclusionary keywords that indicate the site contains
 *           no significant relevance to forest products and/or forest products
 *           markets
 */

package com.clt.backend.crawler;


public class FindExclusionKeywords
{
    String Text;
    spiderData exclusionLib;
    
    public FindExclusionKeywords(String text, spiderData searchLib) {
	    this.Text = text.toUpperCase();
        this.exclusionLib = searchLib;
    } //FindExclusionKeywords constructor


    public FindExclusionKeywords() {
	this.Text = null;
        this.exclusionLib = null;
    } //FindExclusionKeywords empty constructor

   
    public void setText(String text) {
	this.Text = text.toUpperCase();
    }

    
    public void setExclusionLibrary(spiderData searchLib) {
        this.exclusionLib = searchLib;
    }// setKeywords
    
    
    /*
     *   method: find
     *   author: Ed Thomas
     * modified: 6-February-2017
     *  returns: boolean TRUE:  if a spam or junk keyword is found
     *                   FALSE: if clean
     */
    public boolean find() {
	int i;
        String keyword[] = exclusionLib.getExcludeKeywords();
        
        i = 0;
	while (i < exclusionLib.getExcludeKeywordCount()) { // iterate through the java resultset
            if (Text.contains(keyword[i])== true) {
            	return true;
            } // if
            i++;
	} // while
	return false;
    } // find
} // class FindExclusionKeywords