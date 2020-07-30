/*
 *    class: Robots
 * modified: 09-November-2018
 *  purpose: Contains methods to read, parse robots.txt files and compare urls
 *           to off-limit links as specified in the robots file.
 *
 * Note: A typical robots.txt file looks much like the following
 * User-agent: *
 * Disallow: /search
 * Disallow: /sdc
 * Disallow: /groups
 * Disallow: /images
 * Disallow: /catalogs
 */

package com.clt.backend.crawler;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.sql.Connection;

public class Robots {
    private static final int MAX_DISALLOWS = 400;
    
    String [] forbiddenLink = new String[MAX_DISALLOWS];
    int disallowCount;
    String RobotFile;
    CrawlerErrorLogger ErrorLog;
    
    public Robots(String rootURL, spiderData SD, SpiderSQLConnect db, 
            Connection con, CrawlerErrorLogger err, CrawlerStatus statusMonitor) {
        
        String line, Agent="*", disallow=null;
        int index, agentIndex, space, disallowIndex;
        boolean done; 
        
        this.ErrorLog = err;
        disallowCount = 0;
        RobotFile = rootURL + "/robots.txt";
        
        spiderURL rURL = new spiderURL(RobotFile, SD, db, con, err);
        if (rURL.isNotLocatable()) { // See if the server has a robots.txt before trying to read it.
            disallowCount = 0;
            return;
        }
                
        //System.out.println("Robots URL=<<"+RobotFile+">>");
        
        try{
            //System.out.println("Opening robots.txt...");
            URL robotURL  = new URL(RobotFile);
            URLConnection yc = robotURL.openConnection();
            yc.setConnectTimeout(5000); // 5 second timeout
            BufferedReader in = new BufferedReader(new InputStreamReader(yc.getInputStream()));

            done = false;
            //System.out.println("robots.txt connected: Starting Read!");
            while((line = in.readLine()) != null && !done) {
                agentIndex = line.toLowerCase().indexOf("user-agent:", 0);
                if (agentIndex >= 0) {
                    if (line.length() > agentIndex + 11) {
                        space = line.indexOf(" ", agentIndex+10);
                        if (space < 0) // space not found
                            Agent = line.substring(agentIndex+10, line.length());
                        else           // space found
                            Agent = line.substring(space+1, line.length());
                    }
                } // agentIndex

                disallowIndex = line.toLowerCase().indexOf("disallow:", 0);
                if (disallowIndex >= 0) {
                    if (line.length() > disallowIndex + 11) {
                        space = line.indexOf(" ", disallowIndex+10);
                        if (space < 0) { // space not found
                            if (disallowIndex+10 < line.length())
                                disallow = line.substring(disallowIndex+10, line.length());
                            else 
                                disallow = "";
                        } else {           // space found
                            if (space+1 < line.length()) 
                                disallow = line.substring(space+1, line.length());
                            else 
                                disallow = "";
                        }
                    }
                } 

                if (disallowIndex >=0 && (Agent.equals("*") || 
                    Agent.toLowerCase().equals("woodbot"))) {
                    if (disallowCount < MAX_DISALLOWS) {
                        forbiddenLink[disallowCount] = rootURL+disallow;
                        disallowCount++;
                    } // if
                }

                if (disallowCount >= MAX_DISALLOWS){
                    done = true;
                    //System.out.println("Maximum disallow count reached, robots.txt file read halted.");
                    statusMonitor.appendToProcessLog(" ROBOTS.TXT: Maximum disallow count reached, file read halted.");
                }
            } // while
            in.close();
            
            //System.out.println(" robot file read/processing complete!");
            //statusMonitor.appendToProcessLog("ROBOTS.TXT file read/processing complete!\n");
        } catch (MalformedURLException e) {
            statusMonitor.appendToErrorLog("ROBOTS.TXT: malformed URL Exception: "+rootURL+"\n");
            statusMonitor.appendToErrorLog(e.getMessage());
            //System.out.println("Malformed URL Exception: "+rootURL);
            //System.out.println("Error: " + e.getMessage());

            ErrorLog.WriteErrMsg(e, rootURL, 0, "readRobotsFile (WARNING): Malformed URL Exception", " ", false);
        } catch (IOException e) { // Ignore missing robots file exception.
           this.disallowCount = 0;
        } catch (Exception e) {
            //System.out.println("Error: Possible syntax error in robots.txt file at line:");
            //System.out.println(e.getMessage());

            statusMonitor.appendToErrorLog("ROBOTS.TXT: Possible syntax error in file\n");
            statusMonitor.appendToErrorLog(e.getMessage());

            
            ErrorLog.WriteErrMsg(e, rootURL, 0, "readRobotsFile (WARNING): Syntax error in robots.txt file",
                    " ", false);
        }
    } // main constructor
    
    
    public Robots() {
        disallowCount=0;
    } // null constructor
    
    
    /*
     *   method: isOffLimits
     * modified: 7-February-2016
     *  purpose: Returns true if the link is on the robots.txt exclude list for all or our
     */
    public boolean isOffLimits(String URL) {
        int i = 0;

        while (i < disallowCount) {
            if (forbiddenLink[i].equals("*") || URL.startsWith(forbiddenLink[i])) return true;
            i++;
        } // i

        return false;
    }// isOffLimits


    public void printDisallows() {
        int i = 0;

        System.out.println("ROBOTS.TXT Disallow List");
        for (i=0; i < disallowCount; i++) {
            System.out.println(" -->"+forbiddenLink[i]);
        } // i

    } // printDisallows

} // robots