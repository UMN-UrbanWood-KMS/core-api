package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

/**
 *  Provides a common interface for the reporting and storing of error messages
 *  encountered by the web crawler and appends the error messages to the
 *  "Crawler-Error.log" file.
 *
 * @Version 1.5, 31-October-2018
 * @author Ed Thomas
 *
 */



import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ErrorLogger {
    boolean append = true;
    HibernateDataInjector dataInjector;
    SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
    StatusMonitor statusMonitor;


    public ErrorLogger(StatusMonitor monitor) {
        this.statusMonitor = monitor;

        try {
            String stamp  = dateFormat.format(new Date());
            statusMonitor.appendToProcessLog(stamp + " Error logging for Crawler started\n");
            statusMonitor.appendToErrorLog(stamp + " Error logging for Crawler started\n");
        } catch (Exception e) {
            System.out.print("ERROR: Unable to start crawler error logging!\r\n");
            System.out.print("General Exception: " + e.getMessage()+"\r\n");
        }
    } // constructor


    public ErrorLogger(HibernateDataInjector di, StatusMonitor monitor) {
        this.statusMonitor = monitor;
        this.dataInjector = di;

        try {
            String stamp  = dateFormat.format(new Date());
            statusMonitor.appendToProcessLog(stamp + " Error logging for Crawler started\n");
            statusMonitor.appendToErrorLog(stamp + " Error logging for Crawler started\n");
        } catch (Exception e) {
            System.out.print("ERROR: Unable to start crawler error logging!\r\n");
            System.out.print("General Exception: " + e.getMessage()+"\r\n");
        }
    } // constructor


    public ErrorLogger() {
        String stamp  = dateFormat.format(new Date());

        System.out.println(stamp + " Error logging for Crawler started\n");
    }


    /*
     *   method: WriteErrMsg
     *   author: Ed Thomas
     * modified: 09-April-2018
     *     uses: Global var ErrorStream
     *  purpose: Writes errors encounted by the crawler to the log file.  This
     *           provides a record of errors and problems encountered by the
     *           crawler and can be used to improve the behaviour and performance]
     *           of the crawler.
     */
    public void WriteErrMsg(Exception e, String URL, int linkID, String msg1,
                            String msg2, boolean isError)
    {
        String stamp  = dateFormat.format(new Date());
        String url = "N/A";


        if (e != null)
            statusMonitor.appendToErrorLog(stamp+ " "+ e.getMessage()+"\n");
        statusMonitor.appendToErrorLog(stamp+" LinkID:"+String.valueOf(linkID)+" :: "+URL+"\n");
        statusMonitor.appendToErrorLog(stamp+" "+ msg1+"\n");
        statusMonitor.appendToErrorLog(stamp+" "+ msg2+"\n\n");

        try {
            if (URL != null)
                url = URL.substring(0, Integer.min(256, URL.length()));

            String ErrMessage = "  " + msg1 + " " + msg2;
            String message = ErrMessage.substring(0, Integer.min(256, ErrMessage.length()));
            dataInjector.SaveErrorLogMessage(linkID, url, isError, message);
        } catch (NullPointerException E) {
            statusMonitor.appendToErrorLog("Null Pointer Exception raised during Insertion of error message into database!\r\n");
            statusMonitor.appendToErrorLog(stamp+" "+ E.getMessage()+"\r\n");
            statusMonitor.appendToErrorLog("URL: "+ URL + "\r\n");
            statusMonitor.appendToErrorLog("linkID " + linkID + "\r\n");
            statusMonitor.appendToErrorLog("msg1 " + msg1 + "\r\n");
            statusMonitor.appendToErrorLog("msg2 " + msg2 + "\r\n");
            E.printStackTrace();
        } catch (Exception dbException) {
            statusMonitor.appendToErrorLog(stamp+" "+ dbException.getMessage()+"\r\n");
            statusMonitor.appendToErrorLog(" Insertion of error message into mysql database failed!\r\n");
            dbException.printStackTrace();
        } // try/catch block
    } // WriteErrMsg
} // CrawlerErrorLogger
