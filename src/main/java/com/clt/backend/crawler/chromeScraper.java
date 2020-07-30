package com.clt.backend.crawler;

/**
 * modified: 20-Dec-2018
 *
 * this version now returns a string document containing the webpage text.  Where the
 * webpage was downloaded using headless chrome and saved as a pdf file.  the string
 * document generated here, encapsulates the links, which will be extracted when processed
 * by the the main CLT_Spider class.
 */

import java.awt.*;
import java.io.IOException;
import java.io.File;
import java.lang.ProcessBuilder.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;


public class chromeScraper extends Thread{
    private boolean contentLoaded;
    //private Document chromeDoc;
    private boolean errorCondition;
    String ErrorMessage;
    spiderURL URL;
    int LinkID;
    String pdfText;
    Process p = null;

    chromeScraper(spiderURL url, int linkID) {
        //this.chromeDoc = null;
        this.pdfText = null;
        this.LinkID = linkID;
        this.URL = url;
        this.contentLoaded = false;
        this.errorCondition = false;
    }

    chromeScraper() {
        //this.chromeDoc = null;
        this.pdfText = null;
        this.LinkID = 0;
        this.URL = null;
        this.contentLoaded = false;
        this.errorCondition = false;
    }


    @Override
    public void run() {
        boolean done;
        int count;

        try {
            this.contentLoaded = false;

            /* old method to retrieve web page as html doc -- potentially incomplete rendering
            ProcessBuilder pb =
                    new ProcessBuilder("chromium-browser",
                            "-headless",
                            "-dump-dom",
                            "-disable-breakpad",
                            URL.path());
            */

            //chromium-browser --headless --disable-gpu --print-to-pdf=temp-1.pdf https://archinect.com/news/article/150090451/proposed-21-story-timber-tower-in-milwaukee-would-be-western-hemisphere-s-tallest-wood-building

            File chrome_output = new File("Download/temp"+this.LinkID+".pdf");
            String pdf_Option = "--print-to-pdf="+chrome_output.getPath();

            System.out.println("Download Path: "+ chrome_output.getPath());

            ProcessBuilder pb =
                    new ProcessBuilder("chromium-browser",
                            "--headless",
                            "--disable-gpu",
                            pdf_Option,
                            URL.path());

            //System.out.println("CMD: <<<"+pb.command()+">>>");

            //File log = new File(this.LinkID+".html");
            //pb.redirectOutput(Redirect.appendTo(log));
            p = pb.start();

            //System.out.println("Headless chrome started!");

            count = 0;
            done = false;
            while (!done && p.isAlive()) {
                //System.out.println("Chrome wait: "+count+"...");
                Thread.sleep(2000L);//2 second pause
                count++;
                if (count >= 15)
                    done = true;
            } // while


            //System.out.println("Web doc downloaded via headless chrome!");

            //this.chromeDoc = Jsoup.parse(log, null);

            TikaParse tikaParser = new TikaParse();
            this.pdfText = tikaParser.parseStream(chrome_output.getPath());

            //System.out.println(this.pdfText);

            this.contentLoaded = true;
            this.errorCondition = false;

            chrome_output.delete(); // cleanup the temporary file.
            System.out.println("chrome completed successfully!");

            p.destroy();
        } catch (IOException E) {
            if (p != null)
                p.destroyForcibly();
            System.out.println("ChromeScraper IOException!");
            this.ErrorMessage =  "ChromeScraper(Warning) IOException encountered retrieving web document from "+
                    URL.path();
            E.printStackTrace();
            this.close();
        } catch (Exception E) {
            if (p != null)
                p.destroyForcibly();
             System.out.println("ChromeScraper General Exception!");
             this.ErrorMessage =  "ChromeScraper(Warning) General Exception encountered retrieving web document from "+
                    URL.path();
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

