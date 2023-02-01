package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 *
 * @Author Ed Thomas
 * @Version 1.0 1-February-2023
 *
 */


import java.sql.*;
import java.util.Calendar;
import java.net.MalformedURLException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.IOException;

public class crawlerURL {
    private String URL;
    private String lcURL;
    private String rootURL;
    private String mainURL;

    private int linkID;
    private int Age;
    private int Status;
    private int URL_StatusCode;
    private boolean redirected;
    private boolean notFound;
    private boolean accessError;
    private boolean serviceDenied;
    private Date DiscoverDate;

    private CrawlerControl control;

    spiderData lib;

    private static final int UNSET = -100;
    private static final String validResourceType[] = {".pdf", ".xls", ".doc", ".docx", ".rtf",
            ".csv", ".ppt", ".xml", ".pptx", ".xlsx", ".ps"};
    private static final String invalidResourceType[] = {".avi", ".bat", ".bib",
            ".bix", ".bmp", ".cgi", ".css", ".dll",
            ".dmg", ".dwg",  ".dxf", ".eps", ".exe",  ".gif", ".exe", ".gif",
            ".gz",  ".ico", ".iso",  ".jpg", ".jpeg", ".kss", ".m4a", ".mov", ".mp4",
            ".mp3", ".mpeg", ".mpg", ".png",  ".ogg", ".rdf", "_rdf",
            ".ris", ".rvt", ".tar",  ".tif", ".tgz",  ".tsv", ".txt",
            ".wmv", ".wav", ".zip"};


    crawlerURL(String url, spiderData library, CrawlerControl c) {
        //System.out.println("spiderURL <<"+url+">>");
        this.control = c;
        this.URL = url.trim();
        this.lcURL = URL.toLowerCase();
        this.URL_StatusCode = UNSET;
        this.redirected = false;
        this.notFound = false;
        this.accessError = false;
        this.lib = library;

        if (isMalformed()) {
            this.rootURL = null;
            this.mainURL = null;
            return;
        }

        //control.monitor.appendToProcessLog("crawlerURL (constructor) original url: <<"+url+">>");
        if (updateRedirection())
            this.redirected = true;
        standardizeURL();
        //control.monitor.appendToProcessLog("crawlerURL (constructor) standardized url: <<"+this.URL+">>");
        this.lcURL = URL.toLowerCase(); // valid URL, update lcURL after standardization
        determineRootURL();
        determineMainURL();
    } // constructor


    public String getURL() {
        return this.URL;
    }

    public boolean isRedirected() {
        return this.redirected;
    }

    public boolean isServiceDenied() {
        return this.serviceDenied;
    }

    public String getRootURL() {
        return this.rootURL;
    }

    public String getMainURL() {
        return this.mainURL;
    }

    public int age() {
        return this.Age;
    }

    public int linkID() {
        return this.linkID;
    }

    public Date discovered() {
        return this.DiscoverDate;
    }

    public int status() {
        return this.Status;
    }

    public int getURLStatusCode() {
        return this.URL_StatusCode;
    }

    public void setLinkID(int id) {
        this.linkID = id;
    }

    public void setURL(String url) {
        this.URL = url.trim();

        if (isMalformed()) {
            this.rootURL = null;
            this.mainURL = null;
            return;
        }

        //control.monitor.appendToProcessLog("crawlerURL.setURL: original url: <<"+url+">>");
        if (updateRedirection())
            this.redirected = true;
        standardizeURL();
        this.lcURL = URL.toLowerCase(); // valid URL, update lcURL after standardization
        //control.monitor.appendToProcessLog("crawlerURL.setURL: standardized url: <<"+this.URL+">>");
        determineRootURL();
        determineMainURL();
    } // setURL


    /*
     *   method: isResource
     * modified: 6-November-2018
     *     note: Added code to clean web arguments off the end of the url -- to avoid confusion by mistakenly
     *           identifying non-resource links as potential resources to be downloaded.
     *  purpose: returns true if url ends in a resource file type extension,
     *           false otherwise.
     */
    public boolean isResource() {
        int i;

        if (lcURL.contains("/download?doc")) {
            //System.out.println("<<<RESOURCE!>>>>");
            return true;
        }
        String testURL = stripWebArgs(lcURL);

        //System.out.println("isResource: "+ testURL);

        for (i = 0; i < validResourceType.length; i++)
            if (testURL.contains(validResourceType[i])) {
                //System.out.println("<<<RESOURCE!>>>>");
                return true;
            }
        //System.out.println("NOT RESOURCE!");

        return false;
    } // is Resource


    /*
     *   method: getResourcePos
     * modified: 12-March-2018
     *  purpose: returns the character position of the start of the resource
     *           file extension, if one is available.
     */
    private int getResourcePos() {
        int i, pos;

        for (i = 0; i < validResourceType.length; i++) {
            pos = lcURL.lastIndexOf(validResourceType[i]);
            if (pos > 0)
                return pos;
        } // i

        return -1;
    }


    /*
     *  method: isInvalidResource
     * purpose: returns true if url ends in a multimedia or other invalid resource
     *                       file type extension,
     *          false otherwise.
     *    note: In no way does this pretend to be a complete list.  We are only trying
     *          to catch the most common multimedia file types.
     *          Examines only URLS 30 characters or longer
     */
    boolean isInvalidResource() {
        int i;

        if (lcURL.length() > 33) {
            for (i = 0; i < invalidResourceType.length; i++)
                if (lcURL.substring(30).contains(invalidResourceType[i]))
                    return true;
        }

        return false;
    } // isInvalidResource


    boolean accessErrorEncountered() {
        return this.accessError;
    }


    /**
     * Attempts to establish a link to URL and reads the response from the server. If the URL was
     * redirected, then the redirection flag is set and the URL updated with the redirection URL.
     * This method  also checks to see that the URL is valid and sets a flag if the URL is
     * invalid/not found/ unreachable.
     *
     * @since version 1.0 Updated 1-February-23
     * @returns boolean true if url is redirected by the host server, false otherwise.
     */
    boolean updateRedirection() {
        String redirectedURL;
        HttpURLConnection con;

        notFound = false;
        redirected = false;
        accessError = false;
        serviceDenied = false;

        try {
            con = (HttpURLConnection) (new URL(this.URL).openConnection());
            con.setRequestProperty("User-Agent","Mozilla/5.0 (X11; Linux x86_64; rv:56.0; Waterfox) Gecko/20100101 Firefox/56.2.6");
            con.setInstanceFollowRedirects(false);
            con.connect();
            URL_StatusCode = con.getResponseCode();
            redirectedURL = con.getHeaderField("Location");
            con.disconnect();

            if (URL_StatusCode == 200 ||   // URL is valid and server responding
                URL_StatusCode == 201 ||
                URL_StatusCode == 202) {
                notFound = false;
            } else if (URL_StatusCode == 301 ||  // Moved Permanently
                       URL_StatusCode == 302 ||  // Web page temporarily unavailable
                       URL_StatusCode == 303 ||  // Temporary redirection
                       URL_StatusCode == 307 ||  // Temporary redirection, Web page unavailable
                       URL_StatusCode == 308)    // Permanent Redirect
            { // URL was redirected
                if (redirectedURL.equals(this.URL))  // URLS are the same, Server is always reported
                    return redirected;               // an updated URL to all connections, Ignore!

                if (redirectedURL.startsWith("/"))  // Catch erroneous/misleading redirections
                    return redirected;

                System.out.println("<"+URL_StatusCode+"> URL was redirected!");
                System.out.println("--->"+redirectedURL);

                redirected = true;
                this.URL = redirectedURL;
                determineRootURL(); // update the root and mainURL's to reflect the redirection
                determineMainURL();
            } else if (URL_StatusCode == 404 ||
                       URL_StatusCode == 410) {
                notFound = true;
            } else if (URL_StatusCode == 403 ||  // Access forbidden
                       URL_StatusCode == 402)    // Payment required
            {
                this.serviceDenied = true;
                this.accessError = true; // set this error as well to signal general access issue
                System.out.println("Status Code: "+ URL_StatusCode+ " Access forbidden / paywall restricted access.");
            } else if (URL_StatusCode == 400 ||
                       URL_StatusCode == 401 ||
                       URL_StatusCode == 405 ||
                       URL_StatusCode == 406 ||
                       URL_StatusCode == 407 ||
                       URL_StatusCode == 408 ||
                       URL_StatusCode == 500 ||
                       URL_StatusCode == 501 ||
                       URL_StatusCode == 502 ||
                       URL_StatusCode == 503 ||
                       URL_StatusCode == 504) {

                System.out.println("Status Code: "+ URL_StatusCode+ " returned by Server for URL");

                this.accessError = true;
            } else {
                System.out.println("In updateRedirection, Crawler received an un-trapped " +
                        "error response code from the server: " + URL_StatusCode);
            }
        } catch (MalformedURLException E) {
            accessError = true;
            System.out.println("Invalid URL -- Malformed!");
        } catch (IOException E) {
            redirected = false;
            System.out.println("IO Exception encountered when attempting Redirection follow.");
            accessError = true;
        } catch (StringIndexOutOfBoundsException | NullPointerException S) {
            if (URL_StatusCode == 302 || URL_StatusCode == 301) { // this happens when we receive a null redirection message from the server
                redirected = false;
                accessError = true;
            } else {
                System.out.println(S.getMessage());
                accessError = true;
            }
            System.out.println(S.getMessage());
        }

        return redirected;
    } // isRedirected


    /*
     *   method: isMailTo
     * modified: 19-January-2108
     *  purpose: Returns true if "mailto" is located in the link.  Allows
     *           crawler to avoid crawling to email links.
     */
    boolean isMailTo() {
        return lcURL.contains("mailto");
    } //isMailTo


    /*
     *   method: isCaptcha
     * modified: 29-June-2018
     *  purpose: Returns true if "captcha" is located in the link.  Allows
     *           crawler to avoid accessing bot detect/trap captcha links.
     */
    boolean isCaptcha() {
        return lcURL.contains("captcha");
    } // isCaptcha


    /*
     *   method: isMalformed
     * modified: 26-November-2108
     *  purpose: Returns true if the url is not properly formed.
     */
    boolean isMalformed() {
        int FirstSlash, URL_Length, bodyStart=8;

        //System.out.println("<<<"+lcURL+">>>");

        if (lcURL.length() > 255 || lcURL.length() < 10) // if URL too long or short, ignore it
            return true;

        if (lcURL.contains(" ")) {// if URL contains a space, then error
            return true;
        }

        try {
            if (!lcURL.startsWith("http"))
                return true;

            if (lcURL.startsWith("http://")) {
                bodyStart = 8;
            } else if (lcURL.startsWith("https://")) {
                bodyStart = 9;
            }

            FirstSlash = lcURL.indexOf("/", bodyStart);
            if (FirstSlash < 0) FirstSlash = lcURL.length();
            URL_Length = FirstSlash - bodyStart;

            if (URL_Length < 5) { // URL too short to be a valid URL
                //System.out.println("Malformed Test: URL too short");
                return true;
            }

            if (!lcURL.substring(bodyStart, FirstSlash).contains("."))
                return true; // no "." un URL body, malformed URL
        } catch (Exception E) {
            System.out.println("malformed URL test threw exception");
            System.out.println(E.getMessage());
            return true; // if test throws exception, it is likely malformed
        }

        return false;
    } // is Malformed


    /**
     *  Standardize the format of urls.  Some links have a trailing slash, some don't.
     *  The ending slash is meaningless, but the system will create two entries in the
     *  database for a link if both versions are encountered. This method standardizes
     *  URLs by removing the trailing slash when it is found.
     *  History: 27/7/16 to also remove trailing # and #abcde from URLs.
     *           18/3/17 to also remove training ? and & codes.
     *           21/4/20 fixed bug in trailing slash removal.
     * @param url String to be standardized
     * @return String the standardized URL.
     */
    String standardize(String url) {
        String cleanURL = url.trim();
        int i;

        try {
            if (cleanURL.length() < 5)  // URL too short to be legitimate URL.
                return cleanURL;

            /*
             * Search string for "#"
             */
            for (i=0; i< cleanURL.length(); i++) {
                 if (cleanURL.charAt(i) == '#')
                     cleanURL = cleanURL.substring(0, i);
            }

            for (i=0; i<4; i++) { // loop to filter combinations of trailing symbols.
                // remove trailing '/'
                if (cleanURL.charAt(cleanURL.length() - 1) == '/')
                    cleanURL = cleanURL.substring(0, cleanURL.length() - 1);

                // remove trailing '?'
                if (cleanURL.charAt(cleanURL.length() - 1) == '?')
                    cleanURL = cleanURL.substring(0, cleanURL.length() - 1);

                // remove trailing ';' Odd error seen on several urls
                if (cleanURL.charAt(cleanURL.length() - 1) == ';')
                    cleanURL = cleanURL.substring(0, cleanURL.length() - 1);
            } // i
        } catch (Exception e) {
            control.logger.WriteErrMsg(e, url, 0, "Standardize URL exception encountered,", e.getMessage(), false);
            return null;
        }

        return cleanURL;
    }// standardize


    void standardizeURL() {
        this.URL = standardize(this.URL);
    }

    String stripWebArgs(String url) {
        int Index;
        String cleanURL = url;

        try {
            Index = url.indexOf("?");
            if (Index > 0)
                cleanURL = cleanURL.substring(0, Index);

        } catch (Exception E) {
            return url;
        }
        return cleanURL;
    } // stripWebArgs



    /*
     *   method: getRootURL
     * modified: 24-January-2018
     */
    private void determineRootURL() {
        int Index;

        //System.out.println("getRootURL Processing: " + url);

        Index = URL.indexOf("/", URL.indexOf("://") + 3); // Find the end of the root URL

        if (Index <0)
            rootURL = URL;
        else
            rootURL = URL.substring(0, Index);

        Index = rootURL.indexOf("?", 0);  // This finds the end of the root URL
        if (Index > 0)
            rootURL = rootURL.substring(0, Index);

        //System.out.println("RootURL = "+ rootURL);

        int pos = rootURL.lastIndexOf(":");
        if (pos > 6)
            rootURL = rootURL.substring(0, pos);

        pos = rootURL.lastIndexOf("#");
        if (pos > 0)
            rootURL = rootURL.substring(0, pos);
    } // determineRootURL


    /*
     *   method: determineMainURL
     * modified: 18-January-2018
     *  purpose:  returns the mainURL portion of a URL. for example a rootURL of
     *            "http://www.google.com" this method will return "google.com"
     */
    private void determineMainURL() {
        String urlTLD, TLD_modifier;
        int Index, StrLen, lastDot, domainStart;

        mainURL="";

        try {
            StrLen = rootURL.length();
            lastDot = rootURL.lastIndexOf(".");

            //System.out.println("StrLen = "+StrLen);
            //System.out.println("lastDot = "+lastDot);

            if ((StrLen-(lastDot+1)) == 2) {
                //System.out.println("HERE");
                urlTLD = rootURL.substring(lastDot+1, StrLen);
                if (lib.isTLD(urlTLD)) {
                    //System.out.println("ISTLD!");
                    // see if the the tld is preceeded by ".co".
                    Index = rootURL.substring(0,lastDot-1).lastIndexOf(".");
                    TLD_modifier = rootURL.substring(Index+1, lastDot);
                    //System.out.println("TLD_modifier = "+TLD_modifier);
                    if (TLD_modifier.equals("co") ||
                            TLD_modifier.equals("fed") ||
                            TLD_modifier.equals("ac") ||
                            TLD_modifier.equals("net") ||
                            TLD_modifier.equals("org") ||
                            TLD_modifier.equals("edu") ||
                            TLD_modifier.equals("com")) {
                        lastDot = Index;
                    }
                }
            }

            /*
             *  At this point, lastdot indicates the last period before the TLD, be it
             *     .com   .edu   .co.uk  .uk   .ie  .me  .fed.us .com.au etc...
             */

            if (lastDot -1 > 0)
                domainStart = rootURL.substring(0,lastDot-1).lastIndexOf(".");
            else
                domainStart = 0;

            if (domainStart <= 0 ) // then main url starts at the last slash.
                domainStart = rootURL.lastIndexOf("/");

            mainURL = rootURL.substring(domainStart+1,StrLen);
        } catch (Exception e) {
            control.getLogger().WriteErrMsg(e, rootURL, 0, e.getMessage()," ", true);
            mainURL = "error.err";
        }
    } // determineMainURL


    /*
     *    method: isExcludedSite
     *  modified: 23-January-2018
     *   purpose: Allows spider to quickly determine if a URL has a non-
     *            probe robots.txt, or is a URL that happens to show for
     *            forest products keyword searches, but has nothing to do
     *            with any aspect of forestry or forest products.
     *   returns: true if rootURL is named as a URL not to store or probe.
     *            false otherwise
     */
    boolean isExcludedSite() {
        int i;

        try {
            for (i = 0; i < lib.excludeSiteCount; i++) {
                if (mainURL.toLowerCase().equals(lib.excludeSites[i])) {
                    return true;
                }
            } // i
        } catch (Exception E) {
            System.out.println(E.getMessage());
        }

        return false;
    } // isExcludeSite


    /*
     * method: isNotLocatable
     * returns true- if the URL was not located on the server (code 404), or if the name lookup
     *               for the server failed.
     *         false- if the URL and and server address were valid.
     */
    boolean isNotLocatable() {
        return this.notFound;
    }


    boolean isSSL() {
        if (mainURL.startsWith("https"))
            return true;
        return false;
    }

    /**
     * isPHP
     * Determines if the link  uses php to render/serve the resource.  This method is used to distinguish between
     * php and non-php links such that the php links can be handled by the chromium-browser download method.
     * @since Version 1.2: 6-November-2019
     * @return boolean true if link is a php powered link, false otherwise
     */
    boolean isPHP() {
        if (this.URL.contains(".php"))
            return true;
        return false;
    }

    /*
     *    method: isExcludedURL
     *  modified: 18-April-2018
     *   purpose: Allows spider to filter out URLS specified by the admin
     *            to be of little or no use to the project.  Note, method
     *            performs both the explicit URL test using the excludeURLS
     *            vector, and pattern matching using the subURL_Excludes
     *            vector.
     *   returns: true if URL is specified in the ExcludeURL table.
     *            false otherwise
     */
    boolean isExcludedURL() {
        int i;

        for (i=0; i<lib.excludeURLCount; i++) {
            if (URL.equals(lib.excludeURLS[i]))
                return true;
        }

        for (i=0; i<lib.subURL_ExcludeCount; i++) {
            //System.out.println("-->"+lib.subURL_Excludes[i]);
            if (lcURL.contains(lib.subURL_Excludes[i])) {
                //System.out.println("EXCLUDED: "+lcURL);
                return true;
            }
        } //i

        return false;
    } // isExcludedURL


    /*
     *   method: getURLStatus
     * modified: 26-March-2018
     */
    public boolean getURLStatus() {
        PreparedStatement st;
        ResultSet rs;
        Calendar calendar = Calendar.getInstance();
        Date todaysDate = new Date(calendar.getTime().getTime());
        Connection con = control.getMySQLConnect().connection;

        String statusQuery = "Select status, discovered, (to_Days(?)- to_days(discovered)) " +
                "from KnowledgeBase where linkID = ?";

        try {
            st = con.prepareStatement(statusQuery);
            st.setDate (1, todaysDate);
            st.setInt  (2, linkID);

            rs = st.executeQuery();
            if (rs.next()) {
                this.Status       = rs.getInt(1);
                this.DiscoverDate = rs.getDate(2);
                this.Age          = rs.getInt(3);
            } else {
                return false; // no result found for the linkID
            }
            st.close();
        } catch (SQLException e) {
            System.out.println("ERROR during DuplicateLink URL query Method 1:");
            System.out.println("General Exception: " + e.getMessage());

            control.getLogger().WriteErrMsg(e, this.URL, 0, "SpiderURL::getURLStatus (ERROR) Exception encountered during DuplicateLink URL query Method.",
                    " ", true);
            return false;
        }
        return true;
    } // getURLStatus


    public String[] getInvalidResourceTypes() {
        return this.invalidResourceType;
    }

    public String[] getValidResourceTypes() {
        return this.validResourceType;
    }
} // spiderURL
