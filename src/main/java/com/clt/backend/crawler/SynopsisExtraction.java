package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 * SynopsisExtraction
 * <p>Class runs the Open Text Summarization program which is used to generate an accurate, brief summarization
 * of a web document.  The document is passed in as plain text with html tags removed. The binary 'ots' must be
 * in the path.</p>
 * <p>Note the crawler previously used the Aylien interface to submit the text to their server and then
 * download the summarization.  This was abandoned due to difficulties with conflicting dependencies.</p>
 * @Since Version 1.0, 18-June-2020
 */

import java.io.*;
import java.util.Random;

public class SynopsisExtraction {
    String SourceText;
    String synopsis;
    String tempSourcePath;
    String tempOutputPath;
    int summaryPercent;
    CrawlerControl control;
    boolean errorState = false;
    StatusMonitor monitor;


    public SynopsisExtraction(CrawlerControl control) {
        this.control = control;
        this.monitor = control.getMonitor();
        this.summaryPercent = 20;
    }


    public SynopsisExtraction(CrawlerControl control, int percent) {
        this.control = control;
        this.monitor = control.getMonitor();
        this.summaryPercent = percent;
    }


    /**
     * process
     * <p>
     *  The ots tool is an external command-line driven program.  process coordinates the storage of the
     *  source document to a temporary file, the running of the ots tool, and the reading of the summary
     *  from a second temporary file.
     * </p>
     * @param source String containing the document to be summarized
     */
    public void process(String source)
    {
        this.SourceText = source;
        Random r = new Random();
        int fileID = r.nextInt();
        tempSourcePath = "/swadm/Download/ots-in"+fileID+".txt";
        tempOutputPath = "/swadm/Download/ots-out"+fileID+".txt";

        writeSourceText();
        runOTS();
        readSynopsis();
        control.removeResourceFile(tempOutputPath);
        control.removeResourceFile(tempSourcePath);
    } // process


    private void writeSourceText() {
        BufferedWriter writer;
        try {
            File sourceFile = new File(tempSourcePath);
            writer = new BufferedWriter(new FileWriter(sourceFile));
            writer.write(this.SourceText);
            writer.close();
        } catch (Exception e) {
            monitor.appendToErrorLog("Error: exception thrown attempting to write source text!");
            monitor.appendToErrorLog(e.getMessage());
            e.printStackTrace();
            errorState = true;
        }
    } // writeSourceText

    /**
     *
     */
    private void readSynopsis() {
        BufferedReader reader;
        String line;
        StringBuilder synopsisBuild = new StringBuilder();
        String ls = System.getProperty("line.separator");

        if (errorState) return;

        try {
            reader = new BufferedReader(new FileReader (tempOutputPath));
            while((line = reader.readLine()) != null) {
                synopsisBuild.append(line);
                synopsisBuild.append(ls);
            }

            synopsis = synopsisBuild.toString();

            reader.close();
        } catch (Exception e) {
            monitor.appendToErrorLog("Error: exception thrown attempting to read synopsis text!");
            monitor.appendToErrorLog(e.getMessage());
            synopsis = "OTS ERROR encountered. synopsis unavailable!";
            errorState = true;
            return;
        }

        // remove leading and trailing white space
        synopsis = synopsis.stripLeading();
        synopsis = synopsis.stripTrailing();

        // remove new lines (Windows and Unix)
        synopsis = synopsis.replace("\r\n", " ").replace("\n", " ");

        // remove tabs
        synopsis = synopsis.replace("\t", " ");

        // remove extra spaces
        synopsis = synopsis.replace("  ", " ");
    } // readSynopsis


    /**
     * runOTS
     * <p>
     *     builds the commandline and runs the ots tool. the command line for running ots looks like:
     *       ots <<tempSourcePath>>  -r <<summaryPercent>> -o <<tempOutputPath>>
     * </p>
     */
    private void runOTS() {
        String commandLine = "ots "+tempSourcePath+" -r "+summaryPercent+" -o "+tempOutputPath;

        //System.out.println("<<"+commandLine+">>");

        try {
            final Process p = Runtime.getRuntime().exec(commandLine);

            new Thread(new Runnable() {
                public void run() {

                    BufferedReader input = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    String line;

                    try {
                        while ((line = input.readLine()) != null)
                            System.out.println(line);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                }
            }).start();
            p.waitFor();
        } catch (Exception e) {

            monitor.appendToErrorLog("Error: exception thrown during ots process execution!");
            monitor.appendToErrorLog(e.getMessage());
            synopsis = "OTS ERROR encountered. synopsis unavailable!";
            errorState = true;
        }
    } // runOTS

    /**
     * setSummaryPercent
     * <p>
     *     Controls the size of the summary created based on a percentage of the size of the
     *     orginal document.
     * </p>
     * @param pct integer target size of summary in percent of source document.
     */
    public void setSummaryPercent(int pct) {
        this.summaryPercent = pct;
    }

    public String getSynopsis() {
        return this.synopsis;
    }
}
