package com.clt.backend.crawler;

import java.io.*;
import java.lang.ProcessBuilder;
import java.lang.ProcessBuilder.Redirect;
import java.util.Iterator;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * ScrapyCrawler :: Uses the python based scrapy crawler to download web pages (http & https).
 *                Currently the downloading of resource files is problematic.  Especially on
 *                sites that actively block spiders, such as USFS, FPJ, etc.
 *                The scrapy approach avoids many of the host blocking issues by using a database
 *                of web browser headers to mimic a variety of users, rather than self-identify as
 *                a spider/crawler from UMN.
 *
 * @author Ed Thomas
 * @since 14-January-2025
 */

public class ScrapyCrawler {
    private static final int NO_ERROR_CONDITION    =  1;
    private static final int PROCESS_FAILURE       = 10;
    private static final int IO_EXCEPTION          = 20;
    private static final int GENERAL_EXCEPTION     = 30;
    int exitCode, errorCode;

    private String docTitle;
    private String docAbstract;
    private String docAuthors;
    private String docSource;
    private String docSourceType;
    private String docYear;
    private String docDOI;
    private String docCitation;
    private List<String> Links = new ArrayList<String>();

    private static final String[] validResourceType = {".pdf", ".xls", ".doc", ".docx", ".rtf",
                                                       ".csv", ".ppt", ".xml", ".pptx", ".xlsx", ".ps"};


    public ScrapyCrawler(String url) {
        this.errorCode = NO_ERROR_CONDITION;
        ProcessBuilder pb = new ProcessBuilder();
        pb.command("scrapy", "crawl", "basic", "--nolog", "-a",url);

        // Working directory of scrapy spider definition
        // Update to reflect install directory on UMN server!!
        pb.directory(new File("/home/ed/UrbanWood/python/demoCrawler"));

        File log = new File("log");
        pb.redirectError(Redirect.appendTo(log));

        try {
            Process process = pb.start();
            InputStream is = process.getInputStream();
            InputStreamReader isr = new InputStreamReader(is);
            BufferedReader br = new BufferedReader(isr);

            /* Debug code to dump raw output from the python spider app
             * uncomment this to get unfiltered response from the scrapy
             * spider.
             *
	        String line;
            while ((line = br.readLine()) != null) {
                System.out.println(line);
            }
	        */

            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(br);

            docTitle = jsonNode.get("title").asText();
            docAbstract = jsonNode.get("abstract").asText();
            docAuthors = jsonNode.get("authors").asText();
            docSource = jsonNode.get("source").asText();
            docSourceType = jsonNode.get("sourceType").asText();
            docYear = jsonNode.get("year").asText();
            docDOI = jsonNode.get("DOI").asText();
            docCitation = jsonNode.get("citation").asText();
            Iterator<JsonNode> iterator = jsonNode.withArray("links").elements();

            Links = new ArrayList<String>();
            while (iterator.hasNext()) {
                JsonNode dataset = iterator.next();
                Links.add(dataset.toString());
            } // loop through links in JSON response

            System.out.println("\n--->     docTitle ="+docTitle);
            System.out.println("\n--->  docAbstract ="+docAbstract);
            System.out.println("\n--->   docAuthors ="+docAuthors);
            System.out.println("\n--->    docSource ="+docSource);
            System.out.println("\n--->docSourceType ="+docSourceType);
            System.out.println("\n--->      docYear ="+docYear);
            System.out.println("\n--->       docDOI ="+docDOI);
            System.out.println("\n--->  docCitation ="+docCitation);

            for (String element : Links)
                System.out.println("--------> "+element);

            // Wait for the process to finish
            exitCode = process.waitFor();

        } catch (InterruptedException E){
            this.errorCode = GENERAL_EXCEPTION;
        } catch (IOException E) {
            this.errorCode = IO_EXCEPTION;
        }

        /*
         * Nonzero exit code indicates a process / system execution failure associated
         * with running the python crawler process.
         */
        if (exitCode != 0) {
            this.errorCode = PROCESS_FAILURE;
        }
     } // ScrapyCrawler


    public String getTitle(){
        return this.docTitle;
    }
    public String getAbstract(){
        return this.docAbstract;
    }
    public String getAuthors(){
        return this.docAuthors;
    }
    public String getSource(){
        return this.docSource;
    }
    public String getSourceType(){
        return this.docSourceType;
    }
    public String getYear(){
        return this.docYear;
    }
    public String getDOI(){
        return this.docDOI;
    }
    public String getCitation(){
        return this.docCitation;
    }
    public List<String> getLinks() {
        return this.Links;
    }

    public boolean isErrorCondition() {
        return this.errorCode != NO_ERROR_CONDITION;
    }

    public String getErrorMessage() {
        String ErrorMessage = "";

        switch (this.errorCode){
            case NO_ERROR_CONDITION:
                ErrorMessage = "No trapped error occurred in the ";
                break;
            case IO_EXCEPTION:
                ErrorMessage = "An I/O exception occurred when invoking the scrapy-based crawler: ScrapyCrawler.java";
                break;
            case GENERAL_EXCEPTION:
                ErrorMessage = "A general exception occurred when invoking the scrapy-based crawler: ScrapyCrawler.java";
                break;
            case PROCESS_FAILURE:
                ErrorMessage = "Scrapy process failure occurred. Return code from python sub program was non-zero!";
        }
        return ErrorMessage;
    } // getErrorMessage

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
    public boolean isResource(String url) {

        for (String s : validResourceType) {
            if (url.contains(s))
                return true;
        }

        return false;
    } // isResource


    /*
     * Commented out functions are related to file downloads which is not currently being
     * implemented by the scrapy version of the crawler. Two reasons: Many host very hostile to
     * spiders downloading files so failure rate is high and methodology requires constant
     * updates. Secondly, scrapy method is efficient at getting information from standard web
     * pages to the point it may be unnecessary to implement a resource file method.
     *
    public boolean isResourceFileDownloaded() {
        return false;
    }

    public Path getResourceFilePath() {
        return this.downloadedFilePath;
    }
    */
}
