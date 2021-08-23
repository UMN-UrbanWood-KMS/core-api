package com.clt.backend.crawler;

import com.clt.restlayer.dao.KnowledgeBase_Repository;
import com.clt.restlayer.model.KnowledgeBase;
import com.clt.restlayer.dao.ErrorLogRepository;
import com.clt.restlayer.model.ErrorLog;

import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Date;

public class HibernateDataInjector {

    private KnowledgeBase_Repository informationLinkRepository;
    private ErrorLogRepository errorLogRepository;

    @Autowired
    public HibernateDataInjector(KnowledgeBase_Repository infoLink_repository,
                                 ErrorLogRepository errorLog_repository){
        this.informationLinkRepository = infoLink_repository;
        this.errorLogRepository = errorLog_repository;
    }


    public void saveLink(int linkID, String mainURL, String url, String title,
                        String synopsis, int level, String secondaryCategory,
                        Date discovered, Date explored, int keywordCount,
                        int status, String keywords, String authors,
                        String category, boolean goLive, boolean isRelevant,
                        String type, String year ){

        KnowledgeBase infoLink = new KnowledgeBase();

        infoLink.setLinkID(linkID);
        infoLink.setMainURL(mainURL);
        infoLink.setLinkURL(url);
        infoLink.setDiscovered(discovered);
        infoLink.setLastExplored(explored);
        infoLink.setKeywordCount(keywordCount);
        infoLink.setStatus(status);
        infoLink.setKeywords(keywords);
        infoLink.setAuthors(authors);
        infoLink.setLinkTitle(title);
        infoLink.setSynopsis(synopsis);
        infoLink.setLevel(level);
        infoLink.setSecondaryCategory(secondaryCategory);
        infoLink.setCategory(category);
        infoLink.setGoLive(goLive);
        infoLink.setIsRelevant(isRelevant);
        infoLink.setLinkType(type);
        infoLink.setYear(year);

        //infoLink.printInformationLink();

        informationLinkRepository.save(infoLink);
    } // saveLink

    public void updateLink(int linkID, String mainURL, String url, String title,
                        String synopsis, int level, String secondaryCategory,
                        Date discovered, Date explored, int keywordCount,
                        int status, String keywords, String authors,
                        String category, boolean goLive, boolean isRelevant,
                        String type, String year ){

        KnowledgeBase infoLink = new KnowledgeBase();

        infoLink.setLinkID(linkID);
        infoLink.setMainURL(mainURL);
        infoLink.setLinkURL(url);
        infoLink.setDiscovered(discovered);
        infoLink.setLastExplored(explored);
        infoLink.setKeywordCount(keywordCount);
        infoLink.setStatus(status);
        infoLink.setKeywords(keywords);
        infoLink.setAuthors(authors);
        infoLink.setLinkTitle(title);
        infoLink.setSynopsis(synopsis);
        infoLink.setLevel(level);
        infoLink.setSecondaryCategory(secondaryCategory);
        infoLink.setCategory(category);
        infoLink.setGoLive(goLive);
        infoLink.setIsRelevant(isRelevant);
        infoLink.setLinkType(type);
        infoLink.setYear(year);

        //infoLink.printInformationLink();

        informationLinkRepository.update(infoLink);
    } // saveLink

    /**
     *  note: date/time encountered is automatically set to the current time when the record is
     *        stored in the database.
     */
    public void SaveErrorLogMessage(int linkID, String linkURL,
                                    boolean isError, String message) {
        ErrorLog errLog = new ErrorLog();

        errLog.setLinkID(linkID);
        errLog.setLinkURL(linkURL);
        errLog.setIsError(isError);
        errLog.setMessage(message);

        errorLogRepository.save(errLog);
    }


    public void updateLinkStatus(int linkID, Date explored, int status) {
        KnowledgeBase infoLink = new KnowledgeBase();

        infoLink.setLinkID(linkID);
        infoLink.setStatus(status);
        infoLink.setLastExplored(explored);

        System.out.println("HibernateDataInjector::UpdateLinkStatus");
        infoLink.printInformationLink();

        informationLinkRepository.save(infoLink);
    } // saveLinkStatus

}
