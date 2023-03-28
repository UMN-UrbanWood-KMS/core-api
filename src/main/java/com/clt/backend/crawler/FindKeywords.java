package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 * Urban Wood Keyword and Species Search
 * <p>
 * Houses the methods used to search for urban wood product and knowledge keywords
 * in the plain text scraped by the crawler. Keywords are stored in a mysql database
 * and regularly updated,maintained. each search session would begin by loading
 * the keyword set. In addition, data found could be indexed back to and
 * categorized by the keywords it contained.
 * </p><p>
 * In future revisions, values could be assigned to the keywords and used to
 * computed a weighted significance  for each web page visited.</p>
 * @author Ed Thomas
 * @version 1.0 2-October-2019
 */

@SuppressWarnings("CStyleArrayDeclaration")
public class FindKeywords
{
    private String Text;
    private Keywords keywords;
    private spiderData searchLib;

    FindKeywords(String text, spiderData spiderLib, Keywords k) {
        this.Text = text.toUpperCase();
        searchLib = spiderLib;
        this.keywords = k;
    } //FindKeywords constructor


    void setSearchText(String text) {
        this.Text = text.toUpperCase();
    }


    /**
     * Performs the search operation using the set of primary keywords. The matching
     * keyword index numbers are stored in the class variable matchingKeyword.
     *   @since Version 1
     *  @return (int) Number of matching keywords.
     */
    int find() {
        int i, extendedCount = 0;
        String keyword[] = searchLib.getKeywords();
        int keyID[] = searchLib.getKeyIDs();
        String speciesKeyword[] = searchLib.getSpecies();
        int speciesID[] = searchLib.getSpeciesIDs();

        // On the first pass, we search only for Urban Wood specific keywords.  Urban Wood
        // specific keywords are contained in keywords with ID's < 200.  Re-utilization
        // keywords are contained in keywords with ID's > 4000.  If none of these
        // are found, then there is no reason to search for any other keywords.

        int primaryCount = 0;
        for (i=0; i<searchLib.getKeywordCount(); i++) {
            if (keyID[i] < 200 || keyID[i] > 4000) {
                if (Text.contains(keyword[i])) {
                    keywords.addKeyword(keyID[i]);
                    primaryCount++;
                }
            }
        } // i

        if (primaryCount > 1) { // ensures an Urban Wood specific keyword(s) found before performing remaining search.
            for (i=0; i<searchLib.getKeywordCount(); i++) {
                if (keyID[i] > 200 && keyID[i] < 4000) {
                    if (Text.contains(keyword[i])) {
                        keywords.addKeyword(keyID[i]);
                        extendedCount++;
                    }
                }
            } // i

            for (i=0; i< searchLib.getSpeciesCount(); i++) {
                if (Text.contains(speciesKeyword[i])) {
                    keywords.addSpecies(speciesID[i]);
                    extendedCount++;
                }
            } // for
        } // primaryCount > 0

        if (extendedCount > 0)
            keywords.setExtendedMatch();

        return keywords.getKeywordCount() + keywords.getSpeciesCount();
    } // find


    /**
     *  Performs a continuation search used to include the admin supplied keywords in the list
     *           of relevant keywords found for the web page/resource file.
     * @since Version 1
     * @return int Total number of matching keywords found in phase 1 and phase 2 searches.
     */
    int find2() {
        int i;

        String keyword[] = searchLib.getKeywords();
        int keyID[] = searchLib.getKeyIDs();
        String speciesKeyword[] = searchLib.getSpecies();
        int speciesID[] = searchLib.getSpeciesIDs();

        for (i=0; i < searchLib.getKeywordCount(); i++) {
            if (Text.contains(keyword[i]))
                keywords.addKeyword(keyID[i]);
        } // for

        for (i=0; i< searchLib.getSpeciesCount(); i++) {
            if (Text.contains(speciesKeyword[i]))
                keywords.addSpecies(speciesID[i]);
        } // for

        return keywords.getKeywordCount() + keywords.getSpeciesCount();
    } // find2


    /**
     * getKeywords: returns the keywords object with the associated product and
     *              species keywords.  This provides a means of directly saving
     *              the keywords list and tracking any resulting error codes.
     * @return  Keywords
     */
    public Keywords getKeywords() {
        return this.keywords;
    }
} // class FindKeywords
