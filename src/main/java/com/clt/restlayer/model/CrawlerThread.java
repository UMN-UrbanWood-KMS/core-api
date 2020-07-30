package com.clt.restlayer.model;

import java.io.Serializable;

public class CrawlerThread implements Serializable {

    private int threadNumber;
    private String crawlMode;
    private String processingOption;
    private String elapsedTime;
    private int linksExplored;
    private int unexploredLinks;
    private String elapasedUpdateTime;

    private String processingTime;

    public String getCrawlMode() {
        return crawlMode;
    }

    public void setCrawlMode(String crawlMode) {
        this.crawlMode = crawlMode;
    }

    public String getProcessingOption() {
        return processingOption;
    }

    public void setProcessingOption(String processingOption) {
        this.processingOption = processingOption;
    }

    public String getElapsedTime() {
        return elapsedTime;
    }

    public void setElapsedTime(String elapsedTime) {
        this.elapsedTime = elapsedTime;
    }

    public int getLinksExplored() {
        return linksExplored;
    }

    public void setLinksExplored(int linksExplored) {
        this.linksExplored = linksExplored;
    }

    public int getUnexploredLinks() {
        return unexploredLinks;
    }

    public void setUnexploredLinks(int unexploredLinks) {
        this.unexploredLinks = unexploredLinks;
    }

    public String getElapasedUpdateTime() {
        return elapasedUpdateTime;
    }

    public void setElapasedUpdateTime(String elapasedUpdateTime) {
        this.elapasedUpdateTime = elapasedUpdateTime;
    }

    public int getThreadNumber() {
        return threadNumber;
    }

    public void setThreadNumber(int threadNumber) {
        this.threadNumber = threadNumber;
    }

    public String getProcessingTime() {
        return processingTime;
    }

    public void setProcessingTime(String processingTime) {
        this.processingTime = processingTime;
    }


}
