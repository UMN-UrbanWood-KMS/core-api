package com.clt.restlayer.model;

public class LinkCount {

    private int newLinks;
    private int liveLinks;
    private int junkLinks;
    private int allLinks;

    public void setNewLinks(int newLinks) {
        this.newLinks = newLinks;
    }

    public void setLiveLinks(int liveLinks) {
        this.liveLinks = liveLinks;
    }

    public void setJunkLinks(int junkLinks) {
        this.junkLinks = junkLinks;
    }

    public void setAllLinks(int allLinks) {
        this.allLinks = allLinks;
    }

    public int getNewLinks() {
        return newLinks;
    }

    public int getLiveLinks() {
        return liveLinks;
    }

    public int getJunkLinks() {
        return junkLinks;
    }

    public int getAllLinks() {
        return allLinks;
    }

}
