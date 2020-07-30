package com.clt.restlayer.controller;

import com.clt.backend.crawler.CrawlerThreadManager;
import com.clt.backend.crawler.HibernateDataInjector;
import com.clt.restlayer.dao.ErrorLogRepository;
import com.clt.restlayer.dao.InformationLink_Repository;
import com.clt.restlayer.model.InformationLink;
import com.clt.restlayer.model.LinkCount;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.BDDMockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.hamcrest.core.Is.is;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 
* AdminConsoleController Tester. 
* 
* @author <rabora>
* @since <pre>Dec 20, 2018</pre> 
* @version 1.0 
*/

@RunWith(SpringRunner.class)
@SpringBootTest
@AutoConfigureMockMvc
public class AdminConsoleControllerTest {


    @Autowired
    private MockMvc mvc;

    @MockBean
    private AdminConsoleController adminConsoleController;


    private AdminConsoleController adminConsoleController_actual = new AdminConsoleController();

    @MockBean
    private InformationLink_Repository informationLink_repository;

    @MockBean
    private ErrorLogRepository errorLogRepository;



    @Before
    public void before() throws Exception {
    }

    @After
    public void after() throws Exception {
    }

    /**
     * Method: getLinks(@RequestParam(value="option") String option)
     */
    @Test
    public void testGetLinks() throws Exception {
        //TODO: Test goes here...
        LinkCount linkCount = new LinkCount();
        linkCount.setAllLinks(10);
        linkCount.setLiveLinks(10);
        linkCount.setNewLinks(10);
        linkCount.setJunkLinks(0);

        given(adminConsoleController.getAllLinkCount()).willReturn(linkCount);

        this.mvc.perform(get("/restlayer/linkcount")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allLinks", is(10)))
                .andExpect(jsonPath("$.liveLinks", is(10)))
                .andExpect(jsonPath("$.newLinks", is(10)))
                .andExpect(jsonPath("$.junkLinks", is(0)));
    }

    /**
     * Method: updateInformationLink(@PathVariable("id") int linkId, @RequestBody InformationLink link)
     */
    @Test
    public void testUpdateInformationLink() throws Exception {
        //TODO: Test goes here...
        InformationLink link = new InformationLink();
        link.setMainURL("www.dumyUrl.com");

        ResponseEntity<?> response =  new ResponseEntity<InformationLink>(link, HttpStatus.OK);

        BDDMockito.willReturn(response).given(adminConsoleController).updateInformationLink(20, link);
        Assert.assertEquals(response, adminConsoleController.updateInformationLink(20, link));

        MockHttpServletRequestBuilder builder = MockMvcRequestBuilders.put("/restlayer/info/20")
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .accept(MediaType.APPLICATION_JSON)
                .characterEncoding("UTF-8")
                .content("{\"mainURL\":\"www.dumyUrl.com\"}");

        this.mvc.perform(builder)
                .andExpect(status().isOk());
    }

    @Test
    public void testStopCrawler() throws Exception {

        //Given
        int mode = 1; int option = 2;
        CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
        HibernateDataInjector dataInjector = new HibernateDataInjector(informationLink_repository, errorLogRepository);

        ctm.addThread(mode, option, " ", dataInjector);

        //Test stopping a crawler under normal case.
        Assert.assertEquals(adminConsoleController_actual.stopCrawlers("0"), "Thread 0 successfully stopped");

        //Test Stopping when specified thread is not running
        Assert.assertEquals(adminConsoleController_actual.stopCrawlers("3"), "Specified thread 3 is not currently running");

        //mock MVC test to make sure nobody changes the Api by mistake.
        this.mvc.perform(get("/restlayer/stopCrawler?tid=1"))
                .andExpect(status().isOk());

    }

    @Test
    public void testStartCrawlerSuccess() throws Exception {

        String crawlerMessage = "New crawler processes started successfully as thread 0";
        ResponseEntity<?> responseEntity = new ResponseEntity<>(crawlerMessage,HttpStatus.OK);
        Assert.assertEquals(adminConsoleController_actual.startCrawlers("1", "2"), responseEntity);

        //mock MVC test
        this.mvc.perform(get("/restlayer/startCrawler?mode=1&option=3"))
                .andExpect(status().isOk());

    }

    @Test
    public void testStartCrawlerFail() throws Exception {

        String crawlerMessage = "Unable to start new Crawler! Maximum number (4) of threads are already running on system!";
        ResponseEntity<?> responseEntity = new ResponseEntity<>(crawlerMessage,HttpStatus.OK);

        //Initiating Thread Manager
        int mode = 1; int option = 2;
        CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
        HibernateDataInjector dataInjector = new HibernateDataInjector(informationLink_repository, errorLogRepository);

        //4 Crawlers already started.
        ctm.addThread(mode, option, " ", dataInjector);
        ctm.addThread(mode, option, " ", dataInjector);
        ctm.addThread(mode, option, " ", dataInjector);
        ctm.addThread(mode, option, " ", dataInjector);

        //Start Crawler fails as 4 crawlers already started.
        Assert.assertEquals(adminConsoleController_actual.startCrawlers("1", "2"), responseEntity);

    }

    @Test
    public void testStartCrawlerRobustness() throws Exception {

        CrawlerThreadManager ctm = CrawlerThreadManager.getInstance();
        HibernateDataInjector dataInjector = new HibernateDataInjector(informationLink_repository, errorLogRepository);

        int i = 0 ;

        while(i<4){
            ctm.addThread(1, 3, " ", dataInjector);
            i++;
        }

        i = 0;
        while(i<4){
            ctm.stopThread(i);
            i++;
        }

        String crawlerMessage = "New crawler processes started successfully as thread 0";
        ResponseEntity<?> responseEntity = new ResponseEntity<>(crawlerMessage,HttpStatus.OK);
        Assert.assertEquals(adminConsoleController_actual.startCrawlers("4", "2"), responseEntity);



    }

    @Test
    public void testBulkUpload() throws Exception {
        //TODO
    }
}