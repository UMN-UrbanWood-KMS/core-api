package com.clt.backend.crawler;

import com.clt.restlayer.model.CrawlerThread;
import com.clt.restlayer.dao.InformationLink_Repository;
import com.clt.backend.crawler.HibernateDataInjector;

import com.aylien.textapi.TextAPIClient;
import org.apache.cxf.jaxrs.client.WebClient;
import java.lang.ProcessBuilder.*;
import java.util.ArrayList;
import java.util.List;

public class CrawlerThreadManager {

    private static CrawlerThreadManager obj;

    private static int MAX_CRAWLER_THREADS = 4;

    CrawlerStatus[] crawlerStatus;
    CLT_Spider[]  crawlerThread;
    boolean active[];
    int crawlerCount = 0;


    public CrawlerThreadManager() {
        crawlerStatus = new CrawlerStatus[MAX_CRAWLER_THREADS];
        crawlerThread = new CLT_Spider[MAX_CRAWLER_THREADS];
        active = new boolean[MAX_CRAWLER_THREADS];
        crawlerCount = 0;
        System.out.println("thread manager instance created!");
    }


    public static CrawlerThreadManager getInstance(){
       if (obj==null)
           obj = new CrawlerThreadManager();
       return obj;
    }


    public int getCrawlerCount() {
        return this.crawlerCount;
    }


    public String addThread(int mode, int option, String Path, HibernateDataInjector dataInjector ) {
         int i;

         checkThreadStatus();

         /*
          * Test to make sure that crawler can connect to aylien,
          */
         try {
             TextAPIClient client = new TextAPIClient(" f6e5b506", "d6bd68f7e2045b9959ed9fc7f53942d1");
             TextAPIClient.RateLimits RL = client.getRateLimits();
         } catch (Exception e) {
             return("Unable to start new Crawler! Unable to contact Aylien API!");
         }

         System.out.println("Connection test to Aylien: OK");

         /*
          * Test to make sure that the grobid server is up and running by checking the isAlive page
          */
         try {
             // for desktop/test computer   http://localhost:8070/api/isalive
             // for UMN server it should be the same, given the grobid connection utilized
             // by the crawler
            WebClient connectionTest = WebClient.create("http://localhost:8070/api/isalive");
            connectionTest.get();
         } catch (Exception e) {
            return("Unable to start new Crawler! GROBID server is down!");
         }
         System.out.println("Connection test to GROBID: OK");

         /*
          * Test to see if chromium is installed and operating by doing a test connect to google.
          */
         try {
             ProcessBuilder pb =
                    new ProcessBuilder("chromium-browser", "-headless", "-dump-dom", "localhost");
             Process p = pb.start(); // headless chrome will start, read the page, then automatically stop
         } catch (Exception e) {
             return("Unable to start new Crawler! Unable to verify presence of Chromium browser on system!");
         }
         System.out.println("Connection test to chromium: OK");


         if (crawlerCount < MAX_CRAWLER_THREADS) {
            for (i=0; i<MAX_CRAWLER_THREADS; i++) {
                if (active[i] == false) {
                    try {
                        crawlerStatus[i] = new CrawlerStatus(mode,option, i);
                        crawlerStatus[i].start();
                        crawlerStatus[i].setPath_to_Process(Path);

                        crawlerThread[i] = new CLT_Spider(mode, option, Path, crawlerStatus[i], dataInjector);
                        crawlerThread[i].start();
                        crawlerCount++;

                        active[i] = true;
                        return ("New crawler processes started successfully as thread "+ i);
                    } catch (Exception E) {
                        String message =" Unable to start crawler thread and monitor: "+E.getMessage();
                        return message;
                    }
                } // available thread slot
            } // i
        } // ! too many crawlers?

        return("Unable to start new Crawler! Maximum number ("+MAX_CRAWLER_THREADS+") of threads are already running on system!");
    }

    private void checkThreadStatus() {
        int i;
        crawlerCount = 0;

        for (i=0;i<MAX_CRAWLER_THREADS; i++) {
            if (active[i] == true) {
                try {
                    if (!crawlerThread[i].isAlive()) {
                        active[i] = false;
                        crawlerStatus[i].stop();
                        crawlerThread[i].stop();
                    } else { // the thread is still alive!
                        crawlerCount++;
                    }
                } catch (Exception E) {
                    System.out.println("Exception thrown in checkThreadStatus!");
                    System.out.println(E.getMessage());
                }
            } // thread listed as active in manager
        } // i
    } // checkThreadStatus

    public String stopThread(int threadID) {
        if (active[threadID] == true) {
            crawlerThread[threadID].stop();
            crawlerStatus[threadID].stop();

            crawlerCount--;
            active[threadID] = false;

            return("Specified Crawler has been stopped!");
        } else {
            return("Error: Invalid Crawler thread ID specified!");
        }
    }


    public String listAllThreads(){
        String message ="<div>";
        int i;

        checkThreadStatus();

        if (crawlerCount > 0) {
            for (i = 0; i < MAX_CRAWLER_THREADS; i++) {
                if (active[i] == true) {
                    message += "Thread "+i+":";
                    message += crawlerStatus[i].statusReport();
                } // active thread
            } // i
        } else {
            message += "<h3>No web crawlers are currently running!</h3><br>";
        }
        message += "</div>";

        return message;
    }


    public List<CrawlerThread> processTable() {
        List <CrawlerThread> crawlerList = new ArrayList<>();
        int i;
        String message ="<div><table><tr><th>Thread</th> <th>Operating</th> <th>Processing</th> "+
                        "<th>RunTime</th> <th>Explored</th> <th>Unexplored</th> <th>Reported</th> " +
                        "<th> </th><th> </th> <th> </th> </tr>";

               message +="<tr><th>ID</th> <th>Mode</th><th>Option</th>" +
                         "<th>(minutes)</th> <th>Count</th> <th>Count</th> <th>(minutes ago)</th>"+
                        "<th> </th><th> </th><th> </th> </tr>";

               message +="<tr><th>-----------</th> <th>------------</th> <th>--------------</th> " +
                          "<th>-------------</th> <th>------------</th> <th>--------------</th>" +
                          "<th>------------------</th> <th>-------</th> <th>------</th> <th>---------</th></tr>";

        checkThreadStatus();

        if (crawlerCount > 0) {
             for (i = 0; i < MAX_CRAWLER_THREADS; i++) {
                 if (active[i] == true) {
                     CrawlerThread crawlerThread = new CrawlerThread();
                     crawlerThread.setThreadNumber(i);
                     crawlerThread.setCrawlMode(crawlerStatus[i].getCrawlModeDescription());
                     crawlerThread.setProcessingOption(crawlerStatus[i].getProcessingOptionDescription());
                     crawlerThread.setElapsedTime(crawlerStatus[i].getElapsedRunTime());
                     crawlerThread.setLinksExplored(crawlerStatus[i].getLinksExplored());
                     crawlerThread.setUnexploredLinks(crawlerStatus[i].getUnexploredLinksFound());
                     crawlerThread.setElapsedTime(crawlerStatus[i].getElapsedUpdateTime());
                     crawlerThread.setProcessingTime(String.valueOf(crawlerStatus[i].getProcessingTime()));
                     crawlerList.add(crawlerThread);

                     message +="<tr><td style=\"text-align: center;\">" +i+ "</td>";
                     message += "<td style=\"text-align: center;\">" + crawlerStatus[i].getCrawlModeDescription() + "</td>";
                     message += "<td style=\"text-align: center;\">" + crawlerStatus[i].getProcessingOptionDescription()+ "</td>";
                     message += "<td style=\"text-align: center;\">" + crawlerStatus[i].getElapsedRunTime() + "</td>";
                     message += "<td style=\"text-align: center;\">" + crawlerStatus[i].getLinksExplored() + "</td>";
                     message += "<td style=\"text-align: center;\">" + crawlerStatus[i].getUnexploredLinksFound() + "</td>";
                     message += "<td style=\"text-align: center;\">" + crawlerStatus[i].getElapsedUpdateTime() + "</td>";
                     message += "<td style=\"text-align: center;\"> <a href=\"/demo/stopCrawler?thread="+i+"\"> Stop </a></td>";
                     message += "<td style=\"text-align: center;\"> <a href=\"/demo/getProcessLog?thread="+i+"\"> Log </a></td>";
                     message += "<td style=\"text-align: center;\"> <a href=\"/demo/getErrorLog?thread="+i+"\"> Errors </a></td></tr>";
                 } // active is true
             } // i
        } else {
           return crawlerList;
        }

        message += "</table></div>";

        return crawlerList;
    } // processTable


    public boolean isActive(int threadID) {

        checkThreadStatus();

        return this.active[threadID];
    }

    public String getThreadErrorLog(int threadID) {
        return this.crawlerStatus[threadID].getErrorLog();
    }

    public String getThreadProcessLog(int threadID) {
        return this.crawlerStatus[threadID].getProcessLog();
    }

    public String getThreadErrorLogTail(int threadID) {
        return this.crawlerStatus[threadID].getErrorLogTail();
    }

    public String getThreadProcessLogTail(int threadID) {
        return this.crawlerStatus[threadID].getProcessLogTail();
    }

} //CrawlerThreadManager
