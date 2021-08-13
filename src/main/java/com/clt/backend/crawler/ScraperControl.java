package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 * Controller class for Integrating URL Scraper methods
 * <p>
 * ScraperControl employs two different methods of downloading the web page from
 * a URL. JSoup returns a Document containing the webpage in html format.  The second
 * method uses the selenium/chrome crawler. The selenium methods are housed in a server
 * app on the local host that listens on port 4000. The selenium method returns a text
 * blob of the content and a List object containing any links on the page. Alternatively,
 * the selenium method will return a path to a downloaded resource file.
 *
 * The source code for the crawler/server project that houses the selenium crawler methods
 * can be found at: https://github.umn.edu/thom6435/crawler-server
 * </p>
 * @version 1.2 3-August-2021
 * @author Ed Thomas
 */

import org.jsoup.nodes.Document;
import java.nio.file.Path;
import java.io.*;
import java.net.*;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class ScraperControl {
    Document doc;
    //String pdfdoc;
    jsScraper jsScraperThread;
    int threadID;
    String ErrorMessage = "ScraperControl: Unknown Error";
    private static int TimeOut = 60; // timeout in  2 second Intervals (60 seconds total)
    private boolean jsScraperError, chromeScraperError;
    private boolean chromeDownload, resourceFileDownloaded;
    private Path ResourceFilePath;
    private String pageTitle;
    private Boolean isWebPage=false;
    private String rawStrlinks;
    private String content;

    private static int SETUP            = 0;
    private static int FILE_MODE        = 1;
    private static int WEB_MODE_LINKS   = 2;
    private static int WEB_MODE_CONTENT = 3;
    private static int PAGE_TITLE       = 4;
    private static int DONE             = 5;
    private static int port = 4000;
    private static String host ="localhost";

    ScraperControl(UW_Knowledgebase link, boolean chromeOnly, int threadID){
        boolean done;
        chromeDownload = false;
        resourceFileDownloaded = false;
        int count, jsoupBodyLength=0;
        this.doc=null;
        this.threadID = threadID;
        this.ErrorMessage = "";
        jsScraperError = false;
        chromeScraperError = false;

        if (/*!link.getURL().isSSL() && */ !chromeOnly && !link.getURL().isPHP()) {
            try {
                jsScraperThread = new jsScraper(link);
                jsScraperThread.run();

                done = false;
                count = 0;
                while (!done) {  // wait/monitor the jsoup scraper thread
                    if (!jsScraperThread.isAlive()) {
                        done = true;
                        //System.out.println("jsScraper thread finished");
                    } else {
                        //System.out.println("jsScraper Tick: "+count);
                        if (count > TimeOut) {
                            jsScraperThread.stop();
                            jsScraperError = true;
                            done = true;
                        } else {
                            TimeOut++;
                            Thread.sleep(2000L);
                        }
                    }
                } // done

                if (!jsScraperError) {
                    if (jsScraperThread.isContentLoaded() && !jsScraperThread.isErrorCondition()) {
                        doc = jsScraperThread.getSoupDoc();
                        //this.content = doc.body().text();
                    } else {
                        jsScraperError = true;
                    }
                }

                jsoupBodyLength = this.content.length();

            } catch (Exception e) {
                jsScraperError = true;
            }
        }

        System.out.println("jsoupBodyLength "+jsoupBodyLength);

        /*
         * If document load via jsoup failed or uses https, then try to obtain the file using the
         * Selenium ChromeDriver.
         */
        if (jsScraperError || link.getURL().isSSL() || chromeOnly || doc == null || jsoupBodyLength < 1024) {
            String fromServer;

            chromeDownload = true;

            try (
                Socket crawlerSocket = new Socket(host, port);
                    PrintWriter out = new PrintWriter(crawlerSocket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(
                        new InputStreamReader(crawlerSocket.getInputStream()));
                )
            {
                BufferedReader stdIn =
                new BufferedReader(new InputStreamReader(System.in));


	            boolean ResultWaitState = false;
	            int processState = SETUP;

                while ((fromServer = in.readLine()) != null) {
                    System.out.println("Server: " + fromServer);
		            if (processState == SETUP) {
		                if (!ResultWaitState) {
			                if (fromServer.equals("Ready. Thread?"))
			                out.println(threadID);

			                if (fromServer.equals("URL?"))
			                    out.println(link.getURL().getURL());

			                if (fromServer.equals("URL ACCEPTED: Processing!"))
			                    ResultWaitState = true;
		                } else { // URL and threadID have been submitted and the server has sent an
			                // ACK message back.  Just need to wait on the results
			                if (fromServer.equals("RESOURCE FILE")) {
			                    resourceFileDownloaded = true;
			                    isWebPage = false;
			                    processState = FILE_MODE;
			                    out.println("ACK");
			                }
			                if (fromServer.equals("WEBPAGE")) {
                                resourceFileDownloaded = false;
			                    isWebPage = true;
			                    processState = WEB_MODE_LINKS;
			                    out.println("ACK");
			                }
		                }
		            }
		            else if (processState == FILE_MODE) {
		                ResourceFilePath = Paths.get(fromServer);
		                processState = PAGE_TITLE;
		                out.println("ACK");
		            }
		            else if (processState == WEB_MODE_LINKS) {
		                this.rawStrlinks = fromServer;
		                processState = WEB_MODE_CONTENT;
		                out.println("ACK");
		            }
		            else if (processState == WEB_MODE_CONTENT) {
		                content = fromServer;
		                processState = PAGE_TITLE;
		                out.println("ACK");
		            }
		            else if (processState == PAGE_TITLE) {
		                pageTitle = fromServer;
		                processState = DONE;
		                out.println("ACK");
		            }

                    if (fromServer.equals("Bye.") || processState == DONE)
                        break;
                } // while

                /*
                if (isWebPage) {
		            System.out.println("WEB PAGE");
		            System.out.println("LINKS===========================================");
		            System.out.println(rawStrlinks);
		            System.out.println("CONTENT=========================================");
		            System.out.println(content);
	            } else {
		            System.out.println("RESOURCE FILE");
	                System.out.println("PATH: "+ResourceFilePath);
	            }

                */
            } catch (UnknownHostException e) {
                this.ErrorMessage = "Unknown host: " + host;
                this.ErrorMessage += e.getMessage();
                chromeScraperError = true;
            } catch (IOException e) {
                this.ErrorMessage = "Couldn't get I/O for the connection to " + host;
                this.ErrorMessage += e.getMessage();
                chromeScraperError = true;
            }
        }

        if (jsScraperError) {
            if (this.ErrorMessage.length() > 1)
                this.ErrorMessage += jsScraperThread.getErrorMessage();
            else
                this.ErrorMessage = jsScraperThread.getErrorMessage();
        }
    } // ScraperControl


    /**
     * A true error condition exists only when both the jsoup and the chrome scraper attempts
     * failed to accomplish the download.
     * @modified 11, June 2021
     * @return boolean true if error condition, false if scrape was successful.
     */
    public boolean isErrorCondition() {
        if (this.chromeScraperError && this.jsScraperError)
            return true;

        return false;
    }

    public String getErrorMessage() {
        return this.ErrorMessage;
    }

    public Document gethttpDoc() {
        return this.doc;
    }

    public boolean isChromeDownload() {
        return chromeDownload;
    }

    public String getBodyText() {
        return this.content;
    }

    public String getPageTitle() {
        return this.pageTitle;
    }


    /**
     * Parses the unformatted text blob of links, separating the links and storing them into an
     * arraylist where they can easily be traversed and processed by the crawler program.
     * @since 3-August-2021
     */
    public List<String> getLinks() {
        List<String> links = new ArrayList<String>();

        int startpos = 0;
        int endpos =  this.rawStrlinks.indexOf(" | ", startpos);
        while(endpos > 0) {
            links.add(this.rawStrlinks.substring(startpos, endpos));
            startpos = endpos + 3;
            endpos =  this.rawStrlinks.indexOf(" | ", startpos);
        }

        //for(int i = 0; i < links.size(); i++)
        //  System.out.println(links.get(i));

        return links;
    }  // getLinks


    /**
     * Used to determine if the chromedriver downloaded a web resource file.
     * @return boolean true if a web resource file was successfully downloaded and saved.
     */
    public boolean isResourceFileDownloaded() {
        return this.resourceFileDownloaded;
    }

    /**
     * When a web resource file downloaded, this method is used to obtain the download path to the stored
     * file. Note, for some web links, the type of the content at the link is not known.  It is becoming
     * more common to provide a url path with the end source being served not being disclosed.
     * @since 11, June 2021
     * @return Path to stored downloaded resource file.
     */
    public Path getResourceFilePath() {
        return this.ResourceFilePath;
    }
}
