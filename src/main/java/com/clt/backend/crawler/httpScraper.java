package com.clt.backend.crawler;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.*;
//import java.util.regex.Matcher;
//import java.util.regex.Pattern;
import java.io.File;
import java.nio.file.Path;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.apache.http.HttpResponse;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
//import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.client.HttpClients;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.html.HtmlParser;
import org.apache.tika.sax.BodyContentHandler;
import org.apache.commons.io.FileUtils;

/**
 * httpScraper :: Uses the Apache httpClient classes to download web pages (http & https)
 *                and resource files.
 *                This revised approach replaces the problematic jsoup / chrome hybrid web
 *                page crawling method.
 *
 * @author Ed Thomas
 * @since 9-June-2022
 */
@SuppressWarnings({"StringConcatenationInLoop", "DuplicatedCode"})
public class httpScraper {
    private static final int NO_ERROR_CONDITION     = 1;
    private static final int MALFORMED_URL_CODE     = 10;
    private static final int IO_EXCEPTION_CODE      = 20;
    private static final int GENERAL_EXCEPTION_CODE = 30;
    private static final int NO_SUCH_ELEMENT_CODE   = 40;

    private String ResourceText="";
    private String PageTitle = "";
    private String links;
    private String body;
    private Path   downloadedFilePath;
    private int errorCode = NO_ERROR_CONDITION;

    private static final int CONNECTION_TIMEOUT         =   5000; // 5 seconds
    private static final int CONNECTION_REQUEST_TIMEOUT =  10000; // 10 seconds
    private static final int SOCKET_TIMEOUT             =   5000; // 5 seconds
    private static final int HARD_TIMEOUT               =  60000; // 1 minute

    private static final String[] validResourceType = {".pdf", ".xls", ".doc", ".docx", ".rtf",
                                                        ".csv", ".ppt", ".xml", ".pptx", ".xlsx", ".ps"};

    private String baseURL;

    public httpScraper(String url) {
        String filePath;
        String strippedURL = stripWebArgs(url.toLowerCase());

        int Index = url.indexOf("/", url.indexOf("://") + 3); // Find the end of the root URL
        if (Index <0)
            baseURL = url;
        else
            baseURL = url.substring(0, Index);

        if (isResource(strippedURL)) {
            filePath = this.getResourceFileName(strippedURL);
            if (filePath == null)
                filePath = "temp.tmp";
            errorCode = downloadWebResourceFile(url, filePath);
        } else {
            downloadWebPage(url);
        }
     }


    /**
     * downloadWebPage: method uses the Apache httpClient classes to connect to a web server and
     *     download the webpage pointed to by the url argument.
     * Note, the timeout procedures used in the method are based on the examples found at
     * https://www.baeldung.com/httpclient-timeout
     * May also want to add features from: https://www.baeldung.com/httpclient-connection-management
     * @param url String: address of web page to attempt to download.
     */
      public void downloadWebPage(String url) {
            try {
                RequestConfig config = RequestConfig.custom()
                                                    .setConnectTimeout(CONNECTION_TIMEOUT)
                                                    .setConnectionRequestTimeout(CONNECTION_REQUEST_TIMEOUT)
                                                    .setSocketTimeout(SOCKET_TIMEOUT).build();

                /* start of attempt to bound total time using a thread */
                CloseableHttpClient httpclient = HttpClients.createDefault(); // Create HttpClient object

                HttpGet getMethod = new HttpGet(url); // Create HttpGet object
                TimerTask task = new TimerTask() {
                    @Override
                    public void run() {
                        if (getMethod != null) {
                            getMethod.abort();
                        }
                    }
                };
                new Timer(true).schedule(task, HARD_TIMEOUT);

                HttpResponse httpresponse = httpclient.execute(getMethod);
                Scanner sc = new Scanner(httpresponse.getEntity().getContent());
                /* end of thread specific code */

                /* non-threaded approach
                CloseableHttpClient httpclient =  HttpClientBuilder.create().setDefaultRequestConfig(config).build();
                HttpGet httpget = new HttpGet(url); // Create HttpGet object
                System.out.println("Request Type: "+httpget.getMethod()); // Echo get method used
                HttpResponse httpresponse = httpclient.execute(httpget);
                Scanner sc = new Scanner(httpresponse.getEntity().getContent());

                *** end non-threaded approach */

                System.out.println("HTTP Status Response: " + httpresponse.getStatusLine());
                System.out.println("HTTP Status Code: " + httpresponse.getStatusLine().getStatusCode());
                while (sc.hasNext()) {
                    this.ResourceText+=sc.nextLine();
                }
            } catch (java.io.IOException e) {
                System.out.println(e.getMessage());
                this.errorCode = IO_EXCEPTION_CODE;
            } catch (java.util.NoSuchElementException e) {
                System.out.println(e.getMessage());
                this.errorCode = NO_SUCH_ELEMENT_CODE;
                //e.printStackTrace();
            } catch (Exception e) {
                System.out.println(e.getMessage());
                this.errorCode = GENERAL_EXCEPTION_CODE;
                System.out.println("GENERIC httpConnection failure: Check preceding log messages!");
            }

            //System.out.println("======================\n=============================\n=================\n");
            //System.out.println(this.ResourceText);
            //System.out.println("======================\n=============================\n=================\n");

            this.ResourceText = this.ResourceText.replaceAll("[\\n\\t]", " ");


            this.links = this.extractLinks();
            this.PageTitle = extractPageTitle();
            this.body = extractBody();


        System.out.println("httpScraper::downloadWebPage============================================================");
        System.out.println(this.PageTitle);
        System.out.println("- - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - ");
        System.out.println(this.body);
        //System.out.println("- - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - ");
        //System.out.println(this.links);
        System.out.println("========================================================================================");

    } //downloadWebPage


    /**
     * downloadWebResourceFile
     * Test bed code for development of new file download methodology
     * Note, may need to expand/refine the exception handling and messaging.
     * @param url String: url pointing to file to download
     * @return int: 10, 20, or 30 if error occurred during download
     *              1 upon success
     */
    public int downloadWebResourceFile(String url, String filePath)  {

        try {
            FileUtils.copyURLToFile(new URL(url), new File(filePath), CONNECTION_TIMEOUT, CONNECTION_REQUEST_TIMEOUT);
        } catch (MalformedURLException ex) {
            System.out.println(ex.getMessage());
            return MALFORMED_URL_CODE;
        } catch (IOException ex) {
            System.out.println(ex.getMessage());
            return IO_EXCEPTION_CODE;
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return GENERAL_EXCEPTION_CODE;
        }

        return 1;
    } // downloadWebResourceFile


    public String extractBody() {
        String htmlBody = null;

        try {
            Metadata metadata = new Metadata();
            BodyContentHandler handler = new BodyContentHandler();
            ParseContext pcontext = new ParseContext();

            InputStream is = new ByteArrayInputStream(this.ResourceText.getBytes(StandardCharsets.UTF_8));

            HtmlParser htmlparser = new HtmlParser();
            htmlparser.parse(is, handler, metadata, pcontext);
            //System.out.println("Contents of the document:" + handler.toString());
            htmlBody = handler.toString();
            is.close();
        } catch (Exception e) {
            System.out.println("extraction of html body failed!");
        }

        if (htmlBody == null)
            return " ";

        SynopsisExtraction extractor = new SynopsisExtraction();
        return extractor.process(htmlBody, 1024);
    } // extractBody

    /**
     * based on source code from:
     * https://www.howtobuildsoftware.com/index.php/how-do/buko/java-href-how-can-i-extract-all-links-href-in-an-html-file-closed
     * @since 9-June-2021
     */
    public String extractLinks() {
        int i, startPos, stopPos;
        String link;
        char C;
        StringBuilder linkBuffer = new StringBuilder(32768);

        System.out.println("ExtractLinks------> Searching!");

        i = this.ResourceText.indexOf("href");
        while (i > 0) {
            //c += 1;

            //S = this.ResourceText.substring(i, i+128);
            //System.out.println(" ");

            // given starting point of I, find the next " or '

            C = this.ResourceText.charAt(i);
            while (C != '\'' && C != '\"') {
                i++;
                C = this.ResourceText.charAt(i);
            }
            startPos = i+1;
            i++;

            // find the trailing " or '

            C = this.ResourceText.charAt(i);
            while (C != '>') {
                i++;
                C = this.ResourceText.charAt(i);
            }
            stopPos = i-1;

            link = this.ResourceText.substring(startPos, stopPos);
            //System.out.println(c+" :: " + link);

            if (link.charAt(0) !='#' && link.charAt(0) !='?') {
                if (link.charAt(0) == '/') {
                    link = this.baseURL + link;
                }

                // back track through the link and clean spaces and extraneous arguments
                // look for <<" >> Quote+Space character combination

                int QS = link.indexOf("\" ");
                if (QS > 0) {
                    link = link.substring(0, QS);
                } // QS

                //System.out.println(link);
                if (linkBuffer.length() + link.length() + 3 < 32768) {
                    linkBuffer.append(link);
                    linkBuffer.append(" | ");
                } else {
                    System.out.println("Error: linkbuffer overflow in httpScraper.extractLinks!");
                }
            }
            i = this.ResourceText.indexOf("href", i+64);
        } // i

        System.out.println(linkBuffer);
        System.out.println("------> Done!");

        return linkBuffer.toString();
    } // extractLinks

    /**
     * Parses the unformatted text blob of links, separating the links and storing them into an
     * arraylist where they can easily be traversed and processed by the crawler program.
     * @since 3-August-2021
     */
    public List<String> getLinks() {
        List<String> LinkList = new ArrayList<String>();

        int startpos = 0;
        int endpos =  this.links.indexOf(" | ", startpos);
        while(endpos > 0) {
            LinkList.add(this.links.substring(startpos, endpos));
            startpos = endpos + 3;
            endpos =  this.links.indexOf(" | ", startpos);
        }

        return LinkList;
    }  // getLinks


    public boolean isErrorCondition() {
        return this.errorCode != NO_ERROR_CONDITION;
    }


    public int getErrorCode() {
        return this.errorCode;
    }


    public String getBodyText() {
        return this.body;
    }


    public String getPageTitle() {
        return this.PageTitle;
    }


    public String extractPageTitle() {
       String lowerCaseText = this.ResourceText.toLowerCase();
        String title = "";
        int foundPos;

        foundPos = lowerCaseText.indexOf("<title");
        if (foundPos == -1)
            foundPos = lowerCaseText.indexOf("< title");

        if (foundPos > -1) {  // title tag was found
            foundPos = lowerCaseText.indexOf('>', foundPos);
            int endPos = lowerCaseText.indexOf('<', foundPos + 1);

            title = this.ResourceText.substring(foundPos + 1, endPos);
        } else {
            System.out.println("title tag not found on page!");
        }

        return title.trim();
    } // extractPageTitle

    /**
     *   method: isResource
     * modified: 6-November-2018
     *     note: Added code to clean web arguments off the end of the url -- to avoid confusion by mistakenly
     *           identifying non-resource links as potential resources to be downloaded.
     *  purpose: returns true if url ends in a resource file type extension,
     *           false otherwise.
     * @param url String: lowercase URL with any web arguments removed.
     * @return  boolean: true if url directly points to a valid resource file
     *                   false otherwise
     */
    @SuppressWarnings("ControlFlowStatementWithoutBraces")
    public boolean isResource(String url) {

        for (String s : validResourceType) {
            if (url.contains(s))
                return true;
        }

        return false;
    } // isResource

    /**
     * getResourceFileName
     *
     * @param url String containing a lowercase converted url with all web args removed.
     * @return String containing the resource file name from the url
     */
    public String getResourceFileName(String url) {
        String path = null;
        int extensionPos;

        for (int i = 0; i < validResourceType.length; i++) {
            extensionPos = url.indexOf(validResourceType[i]);
            if (extensionPos >= 0) {
                // The extension name for the resource file was found
                int trailerPos = extensionPos + validResourceType[i].length();
                int startPos = url.lastIndexOf("/", extensionPos);

                path = url.substring(startPos+1, trailerPos);
                System.out.println("path = <<" + path + ">>");
            } // if
        } // i

        return path;
    } // getResourceFileName

    public boolean isResourceFileDownloaded() {
        return false;
    }

    public Path getResourceFilePath() {
        return this.downloadedFilePath;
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
}
