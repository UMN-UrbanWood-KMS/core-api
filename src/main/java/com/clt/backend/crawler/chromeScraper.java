package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
//import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;

import org.apache.http.HttpResponse;
import org.apache.http.NameValuePair;
import org.apache.http.client.HttpClient;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.entity.StringEntity;

import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.html.HtmlParser;
import org.apache.tika.sax.BodyContentHandler;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * modified: 20-Dec-2019
 *
 * this version now returns a string document containing the webpage text.  Where the
 * webpage was downloaded using headless chrome and saved as a pdf file.  the string
 * document generated here, encapsulates the links, which will be extracted when processed
 * by the the main Spider class.
 */

public class chromeScraper { // extends Thread{
    private ChromeDriverService driverService;
    private int threadID=0;
    private String downloadFilepath;    // path to folder where resource files are stored
    private Path resourceFilePath=null; // full path to downloaded web resource file
    private boolean resourceURL=false;
    private String ResourceText=null;
    private boolean downloadFailure = false;
    private boolean contentLoaded;
    private boolean errorCondition;
    private boolean resourceFileDownloaded;
    private String ErrorMessage;
    private UW_Knowledgebase link;
    private String pdfText;
    private String pageTitle;

    chromeScraper(UW_Knowledgebase link, int threadID) {
        Integer sleepTime = 10 * 1000;  // 10 seconds
        resourceFileDownloaded = false;
        this.pageTitle = "";

		downloadFilepath = System.getProperty("user.dir") + "/download";
	    switch(threadID) {
			case 0:
				downloadFilepath += "/thread-0";
				break;
			case 1:
				downloadFilepath += "/thread-1";
				break;
			case 2:
				downloadFilepath += "/thread-2";
				break;
			case 3:
				downloadFilepath += "/thread-3";
				break;
		}
		System.out.println("Download Path:"+ downloadFilepath);

	    String url = link.getURL().getURL();

        try {
            System.out.println("Attempting to initialize WebDriver.....");
            WebDriver driver = getChromeDriver();
            System.out.println("Webdriver initialized");

            driver.navigate().to(url);
            System.out.println("Navigated to url <<<"+url+">>>");
            System.out.println("sleeping for 4 seconds ....");
            Thread.sleep(4000); // 4 seconds

            String PGSource=driver.getPageSource();
            System.out.println("Raw Content Received: <<<"+PGSource+">>>");
            this.pageTitle = driver.getTitle();
            System.out.println("Page Title: <<<"+pageTitle+">>>");

            if (PGSource.length() > 50) {
                System.out.println("NOT a resource file!!!");
                this.ResourceText = PGSource;
            } else {
                /*
                 * Working code to download a web resource file
                 */
                System.out.println("Attempting download of resource file");
                driver.get(url);
                System.out.println("Downloading: "+driver.getCurrentUrl());
                Thread.sleep(sleepTime);

                resourceFilePath = findRecentDownload();
                if (resourceFilePath != null) {
                    System.out.println("Downloaded: " + resourceFilePath.toString());
                    resourceFileDownloaded = true;
                    //Files.deleteIfExists(targetFile);
                }
            }
            this.contentLoaded = true;
            this.errorCondition = false;
            stopChromeProcess();
        } catch (Exception e) {
            this.ErrorMessage = e.getMessage() + e.getStackTrace();
            downloadFailure = true;
        }

        /*
         * See if the download or access process crashed.  If it did crash, attempt to cleanup
         * the running processes and set the state of the data accordingly.
         */
        if (downloadFailure) {
            try {
                Files.deleteIfExists(resourceFilePath);
                this.ResourceText = null;
                this.resourceFilePath = null;
                this.errorCondition = true;
                this.contentLoaded = false;
            } catch (Exception e){
                this.ErrorMessage = "Exception thrown while cleaning up failure during chromedriver download.";
            }
        } // downloadFailure
    } // chromeScraper



	/**
	 *
	 * @return WebDriver object for downloading resources or accessing the text at a URL.
	 * @since 9-June-2021
	 * @author Ed Thomas
	 * @throws IOException
	 */
    public WebDriver getChromeDriver() throws IOException {
	    ChromeOptions options = new ChromeOptions();
	    System.out.println("WebDriver: created ChromeOptions");
	    Map<String, Object> prefs = new HashMap<>();
        System.out.println("WebDriver: created hashmap");

	    prefs.put("safebrowsing.enabled", false);
		prefs.put("download.default_directory", downloadFilepath);
	    prefs.put("download.prompt_for_download", false);
	    prefs.put("download.directory_upgrade", true);
	    prefs.put("cmd", "Page.setDownloadBehavior");
	    prefs.put("profile.default_content_settings.popups", 0);
	    prefs.put("behavior", "allow");

	    System.out.println("WebDriver: prefs set");

	    options.setExperimentalOption("prefs", prefs);
	    options.addArguments("--disable-notifications");
	    options.addArguments("--start-maximized");
	    options.addArguments("disable-infobars");
	    options.addArguments("--disable-gpu");
	    options.addArguments("--headless");
	    options.addArguments("window-size=1980,1080");
	    options.addArguments("--allow-running-insecure-content");
	    options.addArguments("--disable-extensions");
	    options.addArguments("--no-sandbox");
	    options.addArguments("--test-type");
	    options.addArguments("--disable-web-security");

	    System.out.println("WebDriver: arguments set");

        String chromedriverPath = "/swadm/urbanwoodkms/core-api/chromedriver";
	    System.out.println(chromedriverPath);
	    System.setProperty("webdriver.chrome.driver", chromedriverPath);
        System.out.println("WebDriver: chromedriver path system property set.");

	    this.driverService = ChromeDriverService.createDefaultService();
	    System.out.println("WebDriver: defaultService created");

	    ChromeDriver driver = new ChromeDriver(driverService, options);
        System.out.println("WebDriver: ChromeDriver created");

	    ObjectMapper objectMapper = new ObjectMapper();
	    HttpClient httpClient = HttpClientBuilder.create().build();

	    System.out.println("WebDriver: httpCliemt created");

	    String command = null;
	    try {
		    command = objectMapper.writeValueAsString(prefs);
	    } catch (Exception e) {
		    e.printStackTrace();
	    }

	    String u = driverService.getUrl().toString() + "/session/" + driver.getSessionId() + "/chromium/send_command";
	    HttpPost request = new HttpPost(u);
	    request.addHeader("content-type", "application/json");
	    request.setEntity(new StringEntity(command));
	    httpClient.execute(request);

	    System.out.println("WebDriver successfully created!");
	    return driver;
    }

    /**
     * findRecentDownload returns a {PATH} to the most recently downloaded file for the current thread. Downloaded
     * files are stored in the downloads/thread-[id] directory in the crawler project directory.
     * @modified 9-June-2021
     * @return PATH to most recently downloaded file for the current thread, or null if no file found.
     * @throws IOException
     */
    public Path findRecentDownload() throws IOException {
        Path dir = Paths.get(this.downloadFilepath);
        if (Files.isDirectory(dir)) {
            Optional<Path> opPath = Files.list(dir)
                    .filter(p -> !Files.isDirectory(p))
                    .sorted((p1, p2)-> Long.valueOf(p2.toFile().lastModified())
                            .compareTo(p1.toFile().lastModified()))
                    .findFirst();

            if (opPath.isPresent()){
                return opPath.get();
            }
        } // findRecentDownload

        return null;
    }

    /**
     * Stop the chromedriver thread running in background.
     * @since 11, June 2021
     */
	public void stopChromeProcess() {
    	this.driverService.stop();
	}

    public boolean isContentLoaded() {
        return contentLoaded;
    }

	public String getPageContent(){
        return this.ResourceText;
    }

    public String getPageTitle() {
	    return this.pageTitle;
    }

    public boolean isResourceFileDownloaded() {
	    return this.resourceFileDownloaded;
    }

    public Path getResourceFilePath() {
	    return this.resourceFilePath;
    }

    public boolean isErrorCondition() {
        return this.errorCondition;
    }

    public String getErrorMessage() {
        return this.ErrorMessage;
    }
}

