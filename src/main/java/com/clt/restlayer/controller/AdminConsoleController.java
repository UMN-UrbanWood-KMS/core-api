package com.clt.restlayer.controller;

//import com.clt.restlayer.dao.ExcludedUrlRepository;
import com.clt.backend.crawler.*;
import com.clt.restlayer.dao.*;
//import com.clt.restlayer.model.ExcludedUrl;
import com.clt.restlayer.model.*;
import com.clt.restlayer.model.Keywords;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping(path="/restlayer")
public class AdminConsoleController {

    @Autowired
    private KnowledgeBase_Repository infoLinkRespository;

    @Autowired
    private KeywordsRepository keywordsRepository;

    @Autowired
    private ErrorLogRepository errorLogRepositoy;

    @Autowired
    private ExcludedUrlRepository excludedUrlRepository;

    @Autowired
    private ExcludedSubUrlRepository excludedSubUrlRepository;

    @Autowired
    private ExcludedSiteRepository excludedSiteRepository;

    @Autowired
    private UiInfoRepository uiInfoRepository;

    @Autowired
    private ContactMessageRepository contactMessageRepository;

    @Autowired
    private CategoryCountsRepository categoryCountsRepository;

    @Autowired
    private KeywordCountsRepository keywordCountsRepository;

    @Autowired
    private RelevantCountByCategoryByUrlRepository relevantCountByCategoryByUrlRepository;

    mysqlConnect dBase = new mysqlConnect();
    Connection connection = dBase.dbConnect();
    StatusMonitor statusMonitor = new StatusMonitor(1, 2, 0);
    CrawlerControl control = new CrawlerControl(dBase, statusMonitor);
    DB_Interface crawlerDB = new DB_Interface(control);
    spiderData spiderDB = new spiderData(control);




    //get all papers that are
    @GetMapping(path = "/info")
    public @ResponseBody
    List<KnowledgeBase> getLinks(@RequestParam(value = "option") String option) {
        if (option.equals("new")) {
            return infoLinkRespository.getNotLivePapers();
        } else if (option.equals("live")) {
            return infoLinkRespository.getLivePapers();
        } else if (option.equals("junk")) {
            return infoLinkRespository.getAllJunkPapers();
        }
        return infoLinkRespository.getAllPapers();
    }

    //get all papers that are
    @GetMapping(path = "/infoPaginated")
    public @ResponseBody
    List<KnowledgeBase> getLinks(@RequestParam(value = "option") String option, Pageable pageable) {
        if (option.equals("new")) {
            return infoLinkRespository.getNotLivePapersPaginated(pageable);
        } else if (option.equals("live")) {
            return infoLinkRespository.getLivePapersPaginated(pageable);
        } else if (option.equals("junk")) {
            return infoLinkRespository.getAllJunkPapersPaginated(pageable);
        }
        return infoLinkRespository.getAllPapersPaginated(pageable);
    }

    //----------Update the Information Link---------------------

    @RequestMapping(value = "/info/{id}", method = RequestMethod.PUT)
    public ResponseEntity<KnowledgeBase> updateInformationLink(@PathVariable("id") int linkId, @RequestBody KnowledgeBase link) {
        KnowledgeBase currentLink = infoLinkRespository.findOne(linkId);
        if (currentLink == null) {
            return new ResponseEntity(HttpStatus.NOT_FOUND);
        }

        if (link.getLinkTitle() != null) {
            currentLink.setLinkTitle(link.getLinkTitle());
        }
        if (link.getAuthors() != null) {
            currentLink.setAuthors(link.getAuthors());
        }
        if (link.getLinkType() != null) {
            currentLink.setLinkType(link.getLinkType());
        }
        if (link.getCategory() != null) {
            currentLink.setCategory(link.getCategory());
        }
        if (link.getSynopsis() != null) {
            currentLink.setSynopsis(link.getSynopsis());
        }
        if (link.getKeywords() != null) {
            currentLink.setKeywords(link.getKeywords());
        }
        if (link.getYear() != null) {
            currentLink.setYear(link.getYear());
        }
        if (link.getgoLive() != null) {
            currentLink.setGoLive(link.getgoLive());
        }
        if (link.getIsRelevant() != null) {
            currentLink.setIsRelevant(link.getIsRelevant());
        }
        infoLinkRespository.save(currentLink);
        return new ResponseEntity<KnowledgeBase>(currentLink, HttpStatus.OK);
    }

    /****** Original singleurlupload
    @RequestMapping(value = "/singleurlupload", method = RequestMethod.POST)
    public @ResponseBody
    KnowledgeBase addSingleUrl(@RequestBody KnowledgeBase knowledgeBase) {
        UW_Knowledgebase link = new UW_Knowledgebase(control, spiderDB);
        int linkId = link.getNewLinkID();
        System.out.println(linkId);
        knowledgeBase.setLinkID(linkId);
        return infoLinkRespository.save(knowledgeBase);
    }

    //API to add a multiple URLs to the database
     @RequestMapping(value = "/multipleurlupload", method = RequestMethod.POST)
     public @ResponseBody
     int[] addSingleUrl(@RequestBody KnowledgeBase[] knowledgeBases) {
     int[] linkIds = new int[knowledgeBases.length];
     for (int i=0; i<linkIds.length; i++) {
     UW_Knowledgebase link = new UW_Knowledgebase(control, spiderDB);
     int linkId = link.getNewLinkID();
     System.out.println(linkId);
     knowledgeBases[i].setLinkID(linkId);
     infoLinkRespository.save(knowledgeBases[i]);
     linkIds[i] = linkId;
     }
     return linkIds;
     }
     ******/


    //API to add a single URL to the database
    @RequestMapping(value = "/singleurlupload", method = RequestMethod.POST)
    public @ResponseBody
    String addSingleUrl(@RequestBody String url) {
        try {
            CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
            HibernateDataInjector dataInjector = new HibernateDataInjector(infoLinkRespository, errorLogRepositoy);
            return ctm.addThread(4, 0, url, dataInjector);
        } catch (Exception e) {
            e.printStackTrace();
            return e.getMessage();
        }
    }


    // Adding links via Excel File upload :
    @RequestMapping(value = "/exceluploadlink", method = RequestMethod.POST)
    public @ResponseBody
    String addBulkLinks(@RequestBody MultipartFile file) {
        try {

            if (!Files.exists(Paths.get("Upload")))
                Files.createDirectory(Paths.get("Upload"));

            Path path = Paths.get("Upload" + "/" + file.getName() + ".csv");
            Files.write(path, file.getBytes());
            CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
            HibernateDataInjector dataInjector = new HibernateDataInjector(infoLinkRespository, errorLogRepositoy);
            return ctm.addThread(3, 0, "Upload/file.csv", dataInjector);

        } catch (Exception e) {
            e.printStackTrace();
            return e.getMessage();
        }
    }

    //Method to retrieve the logs of the Excel Upload
    @RequestMapping(value = "/getexcelupload", method = RequestMethod.GET)
    public @ResponseBody
    String getExcelUploadOutput() {
        String fileName = "Excel-Upload-Output.txt";
        try (BufferedReader br = Files.newBufferedReader(Paths.get(fileName))) {
            return br.lines().collect(Collectors.joining(System.lineSeparator()));
        } catch (IOException e) {
            e.printStackTrace();
            return e.getMessage();
        }
    }

    // -------------to update go Live status in bulk----------------
    @Transactional
    @RequestMapping(value = "/bulkupdate", method = RequestMethod.PUT)
    public ResponseEntity<?> bulkUpdateGoLive(@RequestBody Integer[] keywordIds, @RequestParam(value = "option") String option) {
        for (int i = 0; i < keywordIds.length; i++) {
            KnowledgeBase currentLink = infoLinkRespository.findOne(keywordIds[i]);
            boolean status = option.equals("live") ? true : false;
            currentLink.setGoLive(status);
            infoLinkRespository.save(currentLink);
        }
        return new ResponseEntity<KnowledgeBase>(HttpStatus.OK);
    }

    //---------to update relevant status in bulk
    @Transactional
    @RequestMapping(value = "/bulkrelevancechange", method = RequestMethod.PUT)
    public ResponseEntity<?> bulkRelevanceChange(@RequestBody Integer[] linkIds){
        for(int i = 0; i < linkIds.length; i++){
            KnowledgeBase currentLink = infoLinkRespository.findOne(linkIds[i]);
            //Cuurently making them junk
            currentLink.setIsRelevant(false);
            infoLinkRespository.save(currentLink);
        }
        return new ResponseEntity<KnowledgeBase>(HttpStatus.OK);
    }

    //-------------Call to get link statistics
    //get all papers that are
    @GetMapping(path = "/linkcount")
    public @ResponseBody
    LinkCount getAllLinkCount() {
        LinkCount linkCount = new LinkCount();
        int relevantLinkCount = 0;
        int junkLinkCount = 0;
        List<CountsByRelevance> countsByRelevance = infoLinkRespository.getCountsByRelevance();
        for (CountsByRelevance row: countsByRelevance) {
            if (row.getIsRelevant() == false) {
                junkLinkCount = row.getCounts();
            } else if (row.getIsRelevant() == true) {
                relevantLinkCount = row.getCounts();
            }
        }
        linkCount.setAllLinks(relevantLinkCount);
        linkCount.setJunkLinks(junkLinkCount);

        List<CountsByLive> countsByLive = infoLinkRespository.getCountsByLive();
        int liveLinks = 0;
        int notLiveLinks = 0;
        for (CountsByLive row: countsByLive) {
            if (row.getGoLive()) {
                liveLinks = row.getCounts();
            } else if (!row.getGoLive()) {
                notLiveLinks = row.getCounts();
            }
        }
        linkCount.setLiveLinks(liveLinks);
        linkCount.setNewLinks(notLiveLinks);
        return linkCount;
    }

    @GetMapping(path = "/junklinkcount")
    public @ResponseBody
    LinkCount getJunkLinkCount() {
        LinkCount linkCount = new LinkCount();
        linkCount.setJunkLinks(infoLinkRespository.getAllJunkPapers().size());
        return linkCount;
    }

    @RequestMapping(value = "/refreshjunklinkcount", method = RequestMethod.GET)
    @CacheEvict(value = "junk")
    public @ResponseBody
    ResponseEntity<?> refreshJunkLinks() {
        LinkCount linkCount = new LinkCount();
        linkCount.setJunkLinks(infoLinkRespository.getAllJunkPapers().size());
        return new ResponseEntity<>(HttpStatus.OK);
    }

    // ---------------Keywords-----------------------------
    @RequestMapping(value = "/keywords", method = RequestMethod.GET)
    public @ResponseBody
    List<Keywords> getKeywords() {
        return keywordsRepository.getKeywords();
    }


    @RequestMapping(value = "/keywords/{id}", method = RequestMethod.PUT)
    public ResponseEntity<?> updateKeywords(@PathVariable("id") int keywordID, @RequestBody Keywords keyword) {
        Keywords currentKeyword = keywordsRepository.findOne(keywordID);
        if (currentKeyword == null) {
            return new ResponseEntity(HttpStatus.NOT_FOUND);
        }
        if (keyword.getkeyword() != null) {
            currentKeyword.setkeyword(keyword.getkeyword());
        }
        keywordsRepository.save(currentKeyword);
        return new ResponseEntity<Keywords>(currentKeyword, HttpStatus.OK);
    }

    @Transactional
    @RequestMapping(value = "/keywords", method = RequestMethod.DELETE)
    public ResponseEntity<?> deleteKeywords(@RequestBody Integer[] keywordIds) {
        keywordsRepository.deleteKeywordsByIds(Arrays.asList(keywordIds));
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @RequestMapping(value = "/keywords", method = RequestMethod.POST)
    public ResponseEntity<?> addKeywords(@RequestBody Keywords keyword) {
        try {
            keywordsRepository.save(keyword);
        } catch (Exception e) {
            //Spomt   : Do something with your custom class
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }


    //-----------------ExcludedUrls----------------------------------

    @RequestMapping(value = "/excludedurls", method = RequestMethod.GET)
    public @ResponseBody
    List<ExcludedUrl> getExcludedUrls() {
        return excludedUrlRepository.getExcludedUrls();
    }

    @RequestMapping(value = "/excludedurls", method = RequestMethod.POST)
    public ResponseEntity<?> addExcludedUrl(@RequestBody ExcludedUrl excludedurl) {
        try {
            List<KnowledgeBase> links = infoLinkRespository.getInformationLinkByLinkURL(excludedurl.getURL());
            //delete from keywordlinkage and referrer track.
            safeDeleteFromInfolink(links);
            excludedUrlRepository.save(excludedurl);
        } catch (Exception e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.OK);
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    //--------------ExcludedSubUrls--------------------------
    @RequestMapping(value = "/excludedsuburls", method = RequestMethod.GET)
    public @ResponseBody
    List<ExcludedSubUrl> getExcludedSubUrls() {
        return excludedSubUrlRepository.getExcludedSubUrls();
    }

    @RequestMapping(value = "/excludedsuburls", method = RequestMethod.POST)
    public ResponseEntity<?> addExcludedSubUrl(@RequestBody ExcludedSubUrl excludedSubUrl) {
        try {
            excludedSubUrlRepository.save(excludedSubUrl);
        } catch (Exception e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.OK);
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }


    //-----------------ExcludedSites--------------------------
    @RequestMapping(value = "/excludedsites", method = RequestMethod.GET)
    public @ResponseBody
    List<ExcludedSite> getExcludedSites() {
        return excludedSiteRepository.getExcludedSites();
    }

    @Transactional
    @RequestMapping(value = "/excludedsites", method = RequestMethod.POST)
    public ResponseEntity<?> addExcludedSites(@RequestBody String excludedSite) {
        try {
            List<KnowledgeBase> links = infoLinkRespository.getInformationLinkByMainURL(excludedSite);
            //delete from keywordlinkage and referrer track.
            safeDeleteFromInfolink(links);
            excludedSiteRepository.save(new ExcludedSite(excludedSite));
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return new ResponseEntity<>("Excluded sites were successfully added", HttpStatus.OK);
    }

    @Transactional
    @RequestMapping(value = "/deleteLink", method = RequestMethod.DELETE)
    public ResponseEntity<?> deleteInformationLink(@RequestBody Integer[] links, @RequestParam(value = "hardDelete") Boolean isHardDelete) {
        try {
            List<Integer> idList =  Arrays.stream(links).collect(Collectors.toList());
            idList.forEach((linkId)->{
                if(infoLinkRespository.exists(linkId)){
                    String excludedUrl = infoLinkRespository.findOne(linkId).getLinkURL();
                    infoLinkRespository.deleteFromReferrerTrack(excludedUrl);
                    infoLinkRespository.deleteFromkeywordlinkage(linkId);
                    infoLinkRespository.delete(linkId);
                    if((isHardDelete != null) && !isHardDelete){
                        excludedUrlRepository.save(new ExcludedUrl(excludedUrl));
                    }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return new ResponseEntity<>("Hard Deletion was successful", HttpStatus.OK);
    }

    @GetMapping(path = "/errorlogs")
    public @ResponseBody
    Iterable<ErrorLog> getErrorLogs() {
        return errorLogRepositoy.getErrorLogs();
    }

    //Rest API for Displaying List of Crawlers :
    @GetMapping(path = "/crawler")
    @ResponseBody
    public List<CrawlerThread> listAllThreads(Model model) {
        CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
        return ctm.processTable();
    }

    //Rest API for stopping Crawler
    @GetMapping(path = "/stopCrawler")
    @ResponseBody
    public String stopCrawlers(@RequestParam("tid") String tid) {
        try {
            CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
            int threadID = Integer.parseInt(tid);
            String message;
            if (ctm.isActive(threadID)) {
                ctm.stopThread(threadID);
                message = "Thread " + threadID + " successfully stopped";
            } else {
                message = "Specified thread " + tid + " is not currently running";
            }
            return message;
        } catch (Exception e) {
            return HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase();
        }
    }

    //Rest API for starting Crawlers
    @GetMapping(path = "/startCrawler")
    @ResponseBody
    public ResponseEntity<?> startCrawlers(@RequestParam("mode") String Mode,
                                           @RequestParam("option") String Option) {
        try {
            int mode = Integer.parseInt(Mode);
            int option = Integer.parseInt(Option);
            CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
            HibernateDataInjector dataInjector = new HibernateDataInjector(infoLinkRespository, errorLogRepositoy);
            String crawlerMessage = ctm.addThread(mode, option, " ", dataInjector);
            return new ResponseEntity<>(crawlerMessage, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    //Rest API to get the Process Logs
    @GetMapping(value = "/getProcessLog")
    public @ResponseBody
    String getProcessLogTail(@RequestParam("thread") String tid) {
        int threadID = Integer.parseInt(tid);

        CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
        if (ctm.isActive(threadID)) {
            return ctm.getThreadProcessLog(threadID);
        }

        return "<h3>Process Log not available! Specified thread " + tid + " is not currently running!</h3>";
    } // getProcessLog

    //Rest API to get the Error Logs
    @GetMapping(value = "/getErrorLog")
    public @ResponseBody
    String getErrorLog(@RequestParam("thread") String tid) {
        int threadID = Integer.parseInt(tid);
        CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
        if (ctm.isActive(threadID)) {
            return ctm.getThreadErrorLog(threadID);
        }
        return "<h3>Process Log not available! Specified thread " + tid + " is not currently running!</h3>";
    } // getProcessLog

    //----------------Rest-API for UI info
    @RequestMapping(value = "/uiinfo", method = RequestMethod.GET)
    public @ResponseBody
    List<UiInfo> getUiInfo() {
        return uiInfoRepository.getUiInfo();
    }

    @RequestMapping(value = "/uiinfo", method = RequestMethod.PUT)
    public ResponseEntity<?> updateUiInfo(@RequestBody UiInfo uiInfo) {
        UiInfo uiInfo_current = uiInfoRepository.findOne(1);
        if (uiInfo_current == null) {
            return new ResponseEntity(HttpStatus.NOT_FOUND);
        }
        if (uiInfo.getMessage() != null) {
            uiInfo_current.setMessage(uiInfo.getMessage());
        }
        uiInfoRepository.save(uiInfo_current);
        return new ResponseEntity<UiInfo>(uiInfo_current, HttpStatus.OK);
    }

    //----------------Rest-API for ContactMessages
    @RequestMapping(value = "/contactMessages", method = RequestMethod.GET)
    public @ResponseBody
    List<ContactMessage> getContactMessages() {
        return contactMessageRepository.getAllContactMessages();
    }

    //----------------Rest-API for ContactMessages
    @RequestMapping(value = "/contactMessages", method = RequestMethod.DELETE)
    public @ResponseBody
    ResponseEntity<?> deleteContactMessage(@RequestBody Integer[] messageIds) {
        try{
            List<Integer> idList =  Arrays.stream(messageIds).collect(Collectors.toList());
            for (Integer id : idList) {
                if(contactMessageRepository.exists(id)){
                    contactMessageRepository.delete(id);
                }
            }
        }catch(Exception e){
            return new ResponseEntity(HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    private void safeDeleteFromInfolink(List<KnowledgeBase> links) {
        List<Integer> idList = new ArrayList<>();
        links.forEach((link) -> {
            infoLinkRespository.deleteFromReferrerTrack(link.getLinkURL());
            infoLinkRespository.deleteFromkeywordlinkage(link.getLinkID());
            idList.add(link.getLinkID());
        });
        if (idList.size() > 0) {
            infoLinkRespository.deleteInformationLinkByLinkIDs(idList);
        }
    }

    /**
    * Custom Views
    * */
    @RequestMapping(value = "/customViews", method = RequestMethod.GET)
    public @ResponseBody
    ResponseEntity<?> getCustomViews(@RequestParam(value = "option") String option) {

        List<CategoryCounts> categoryCountList = categoryCountsRepository.getCategoryCounts();
        List<KeywordCounts> keywordCountList = keywordCountsRepository.getKeywordCounts();
        if(option.equals("categoryCounts")){
            return new ResponseEntity(categoryCountList, HttpStatus.OK);
        }else if(option.equals("keywordCounts")){
            return new ResponseEntity(keywordCountList, HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.NOT_FOUND);

    }

    /**
     * Get relevant Count By Category By Url
     * */
    @RequestMapping(value = "/countmainurl", method = RequestMethod.GET)
    public @ResponseBody
    ResponseEntity<?> getRelevantCountByCategoryByUrls(@RequestParam(value = "mainUrl") String mainUrl) {
        List<RelevantCountByCategoryByUrl> relevantCountByCategoryByUrls = relevantCountByCategoryByUrlRepository.getRelevantCountByCategoryByUrlRepositories(mainUrl);
        return new ResponseEntity(relevantCountByCategoryByUrls, HttpStatus.NOT_FOUND);
    }
}
