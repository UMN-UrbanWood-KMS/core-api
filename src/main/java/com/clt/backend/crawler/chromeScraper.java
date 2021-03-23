package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

import java.io.IOException;
import java.io.File;
import java.util.Random;


/**
 * modified: 20-Dec-2019
 *
 * this version now returns a string document containing the webpage text.  Where the
 * webpage was downloaded using headless chrome and saved as a pdf file.  the string
 * document generated here, encapsulates the links, which will be extracted when processed
 * by the the main CLT_Spider class.
 */

public class chromeScraper extends Thread{
    private boolean contentLoaded;
    private boolean errorCondition;
    private String ErrorMessage;
    private UW_Knowledgebase link;
    private String pdfText;
    private Process p = null;

    chromeScraper(UW_Knowledgebase link) {
        this.pdfText = null;
        this.link = link;
        this.contentLoaded = false;
        this.errorCondition = false;
    }


    @Override
    public void run() {
        boolean done;
        int count;

        try {
            this.contentLoaded = false;
            Random r = new Random();
            int fileID = r.nextInt();

            //chromium-browser --headless --disable-gpu --print-to-pdf=temp-1.pdf https://archinect.com/news/article/150090451/proposed-21-story-timber-tower-in-milwaukee-would-be-western-hemisphere-s-tallest-wood-building

            File chrome_output = new File("Download/temp"+fileID+".pdf");
            String pdf_Option = "--print-to-pdf="+chrome_output.getPath();

            System.out.println("Download Path: "+ chrome_output.getPath());

            ProcessBuilder pb =
                    new ProcessBuilder("chromium-browser",
                            "--headless",
                            "--disable-gpu",
                            pdf_Option,
                            link.getURL().getURL());

            //System.out.println("CMD: <<<"+pb.command()+">>>");

            //File log = new File(this.LinkID+".html");
            //pb.redirectOutput(Redirect.appendTo(log));
            p = pb.start();

            System.out.println("Headless chrome started!");

            count = 0;
            done = false;
            while (!done && p.isAlive()) {
                System.out.println("Chrome wait: "+count+"...");
                Thread.sleep(4000L);//4 second pause
                count++;
                if (count >= 15)
                    done = true;
            } // while

            TikaParse tikaParser = new TikaParse();
            this.pdfText = tikaParser.parseStream(chrome_output.getPath());
            this.contentLoaded = true;
            this.errorCondition = false;
            chrome_output.delete(); // cleanup the temporary file.
            System.out.println("chrome completed successfully!");

            p.destroyForcibly();
        } catch (IOException E) {
            if (p != null)
                p.destroyForcibly();
            System.out.println("ChromeScraper IOException!");
            this.ErrorMessage =  "ChromeScraper(Warning) IOException encountered retrieving web document from "+
                    link.getURL().getURL();
            E.printStackTrace();
            this.close();
        } catch (Exception E) {
            if (p != null)
                p.destroyForcibly();
            System.out.println("ChromeScraper General Exception!");
            this.ErrorMessage =  "ChromeScraper(Warning) General Exception encountered retrieving web document from "+
                    link.getURL().getURL();
            E.printStackTrace();
            this.close();
        }
    }


    public void close() {
        this.pdfText = null;
        this.contentLoaded = false;

        if (p != null)
            p.destroyForcibly();
    }


    public boolean chromeContentLoaded() {
        return this.contentLoaded;
    }

    public String getChromeDoc(){
        return this.pdfText;
    }

    public boolean isErrorCondition() {
        return this.errorCondition;
    }

    public boolean isContentLoaded() {
        return contentLoaded;
    }

    public String getErrorMessage() {
        return this.ErrorMessage;
    }
}

