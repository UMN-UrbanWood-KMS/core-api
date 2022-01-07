package com.clt.restlayer.dao;

import com.clt.restlayer.model.KnowledgeBase;
import com.clt.restlayer.model.Keywordlinkage;
import com.clt.restlayer.model.Referrertrack;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.junit4.SpringRunner;

import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@RunWith(SpringRunner.class)
@DataJpaTest
public class KnowledgeBase_RepositoryIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private KnowledgeBase_Repository knowledgeBase_repository;

    @Test
    public void findLinkByMainUrlTest(){

        //Given
        KnowledgeBase link = new KnowledgeBase();
        link.setMainURL("www.google.com");
        entityManager.persist(link);
        entityManager.flush();

        //when
        List<KnowledgeBase> found = knowledgeBase_repository.getInformationLinkByMainURL("www.google.com");

        //then
        assertThat(found.get(0).getMainURL()).isEqualTo(link.getMainURL());
    }

    @Test
    public void getLivePapersTest(){

        //given
        KnowledgeBase relevantLink = new KnowledgeBase();
        relevantLink.setLinkID(1);
        relevantLink.setCategory("market");
        relevantLink.setKeywordCount(1);
        relevantLink.setMainURL("www.isRelevant.isLive.com");
        relevantLink.setGoLive(true);
        relevantLink.setIsRelevant(true);

        KnowledgeBase relevantLink_withZeroKeywordCount = new KnowledgeBase();
        relevantLink_withZeroKeywordCount.setLinkID(2);
        relevantLink_withZeroKeywordCount.setCategory("market");
        relevantLink_withZeroKeywordCount.setKeywordCount(0);
        relevantLink_withZeroKeywordCount.setMainURL("www.isRelevant.isLive.zeroKeywordCount.com");
        relevantLink_withZeroKeywordCount.setGoLive(true);
        relevantLink_withZeroKeywordCount.setIsRelevant(true);

        KnowledgeBase irrelevantLink = new KnowledgeBase();
        irrelevantLink.setLinkID(3);
        irrelevantLink.setCategory("market");
        irrelevantLink.setKeywordCount(1);
        irrelevantLink.setMainURL("www.notRelavant.isLive.com");
        irrelevantLink.setGoLive(true);
        irrelevantLink.setIsRelevant(false);

        KnowledgeBase goLiveFalse = new KnowledgeBase();
        goLiveFalse.setLinkID(4);
        goLiveFalse.setCategory("market");
        goLiveFalse.setKeywordCount(1);
        goLiveFalse.setMainURL("www.isRelevant.notLive.com");
        goLiveFalse.setGoLive(false);
        goLiveFalse.setIsRelevant(true);

        entityManager.persist(relevantLink);
        entityManager.persist(irrelevantLink);
        entityManager.persist(goLiveFalse);
        entityManager.persist(relevantLink_withZeroKeywordCount);
        entityManager.flush();

        //when
        List<KnowledgeBase> found = knowledgeBase_repository.getLivePapers();

        //then
        assertThat(found.size()).isEqualTo(1);
        if(found.size()!=0){
            assertThat(found.get(0).getMainURL()).isEqualTo("www.isRelevant.isLive.com");
        }
    }

    @Test
    public void saveRecordToKnowledgeBaseTest() {
        KnowledgeBase link10 = new KnowledgeBase();
        link10.setLinkID(10);
        link10.setMainURL("www.linkID_5.com");
        link10.setCategory("market");
        link10.setKeywordCount(1);
        link10.setLinkURL("https:://www.linkID_5.com/test.html");
        link10.setDiscovered(Date.valueOf("2021-01-08"));
        link10.setLastExplored(Date.valueOf("2021-01-08"));
        link10.setStatus(88);
        link10.setKeywords("URBAN FORESTRY MARKETS DEVELOPMENT HARDWOOD");
        link10.setAuthors("Dr. Omar Espinoza");
        link10.setLinkTitle("Developing Markets for Hardwood Urban Forest Products");
        link10.setSynopsis("This is sample text. This is sample text. This is sample text. This is sample text.");
        link10.setLevel(2);
        link10.setSecondaryCategory("business development");
        link10.setGoLive(true);
        link10.setIsRelevant(true);
        link10.setLinkType("Journal Article");
        link10.setYear("2021");

        link10.printInformationLink();

        knowledgeBase_repository.save(link10);
    }

    @Test
    public void getNotLivePapersTest(){

        //given
        KnowledgeBase notLiveLink= new KnowledgeBase();
        notLiveLink.setLinkID(1);
        notLiveLink.setCategory("market");
        notLiveLink.setKeywordCount(1);
        notLiveLink.setMainURL("www.isNotLive.com");
        notLiveLink.setGoLive(false);
        notLiveLink.setIsRelevant(true);
        entityManager.persist(notLiveLink);
        entityManager.flush();

        //when
        List<KnowledgeBase> found = knowledgeBase_repository.getNotLivePapers();
        //then
        assertThat(found.size()).isEqualTo(1);
        if(found.size()!=0){
            assertThat(found.get(0).getMainURL()).isEqualTo("www.isNotLive.com");
        }
    }

    @Test
    public void getAllJunkPapersTest() {
/*
        //given
        KnowledgeBase junkLink = new KnowledgeBase();
        junkLink.setLinkID(1);
        junkLink.setCategory("market");
        junkLink.setKeywordCount(1);
        junkLink.setMainURL("www.isJunk.com");
        junkLink.setIsRelevant(false);

        KnowledgeBase junkLink_NoKeywordCount = new KnowledgeBase();
        junkLink_NoKeywordCount.setLinkID(2);
        junkLink_NoKeywordCount.setCategory("market");
        junkLink_NoKeywordCount.setKeywordCount(0);
        junkLink_NoKeywordCount.setMainURL("www.isJunk.NoKeywordCount.com");
        junkLink_NoKeywordCount.setIsRelevant(false);


        KnowledgeBase isJunk_NullCategory= new KnowledgeBase();
        isJunk_NullCategory.setLinkID(3);
        isJunk_NullCategory.setCategory(null);
        isJunk_NullCategory.setKeywordCount(2);
        isJunk_NullCategory.setMainURL("www.isJunk.NullCategory.com");
        isJunk_NullCategory.setIsRelevant(false);

        entityManager.persist(junkLink);
        entityManager.persist(junkLink_NoKeywordCount);
        entityManager.persist(isJunk_NullCategory);
        entityManager.flush();

        //when
        List<KnowledgeBase> found = knowledgeBase_repository.getAllJunkPapers();

        //then
        assertThat(found.size()).isEqualTo(1);
        if(found.size()!=0){
            assertThat(found.get(0).getMainURL()).isEqualTo("www.isJunk.com");
        }

 */
    }


    @Test
    public void deleteInformationLinkByLinkIDsTest(){

        //given
        List<Integer> linksToBedeleted = new ArrayList<Integer>();

        KnowledgeBase link1 = new KnowledgeBase();
        link1.setLinkID(1);
        link1.setMainURL("www.linkID_1.com");
        link1.setCategory("market");
        link1.setKeywordCount(1);
        link1.setIsRelevant(true);

        linksToBedeleted.add(link1.getLinkID());

        KnowledgeBase link2 = new KnowledgeBase();
        link2.setLinkID(2);
        link2.setMainURL("www.linkID_2.com");
        link2.setCategory("market");
        link2.setKeywordCount(1);
        link2.setIsRelevant(true);


        //Not deleting linkID 2

        KnowledgeBase link3 = new KnowledgeBase();
        link3.setLinkID(3);
        link3.setMainURL("www.linkID_3.com");
        link3.setCategory("market");
        link3.setKeywordCount(1);
        link3.setIsRelevant(true);

        linksToBedeleted.add(link3.getLinkID());

        KnowledgeBase link4 = new KnowledgeBase();
        link4.setLinkID(4);
        link4.setMainURL("www.linkID_4.com");
        link4.setCategory("market");
        link4.setKeywordCount(1);
        link4.setIsRelevant(true);

        linksToBedeleted.add(link4.getLinkID());

        KnowledgeBase link5 = new KnowledgeBase();
        link5.setLinkID(5);
        link5.setMainURL("www.linkID_5.com");
        link5.setCategory("market");
        link5.setKeywordCount(1);
        link5.setIsRelevant(true);

        linksToBedeleted.add(link5.getLinkID());

        entityManager.persist(link1);
        entityManager.persist(link2);
        entityManager.persist(link3);
        entityManager.persist(link4);
        entityManager.persist(link5);
        entityManager.flush();

        //when
        knowledgeBase_repository.deleteInformationLinkByLinkIDs(linksToBedeleted);

        //then
        //Only linkID_2 should exist in the database as all others were deleted.
        List<KnowledgeBase> found = knowledgeBase_repository.getAllPapers();
        assertThat(found.size()).isEqualTo(1);
        if(found.size()!=0){
            assertThat(found.get(0).getMainURL()).isEqualTo("www.linkID_2.com");
        }

    }

    @Test
    public void deleteFromReferrerTrackTest(){

        //given
        Referrertrack refTrack_1 = new Referrertrack();
        refTrack_1.setSourceURL("www.linkID_2.com");
        refTrack_1.setDestID(200);
        Referrertrack refTrack_2 = new Referrertrack();
        refTrack_2.setSourceURL("www.linkID_2.com");
        refTrack_2.setDestID(201);
        entityManager.persist(refTrack_1);
        entityManager.persist(refTrack_2);
        entityManager.flush();

        //when
        knowledgeBase_repository.deleteFromReferrerTrack("www.linkID_2.com");

        //then
        List<Referrertrack> found = knowledgeBase_repository.getAllReferrerTracks();
        assertThat(found.size()).isEqualTo(0);
    }

    @Test
    public void deleteFromkeywordlinkage(){

        //given
        Keywordlinkage keywordLinkage_1 = new Keywordlinkage();
        keywordLinkage_1.setLinkID(100);
        keywordLinkage_1.setKeywordID(200);
        Keywordlinkage keywordLinkage_2 = new Keywordlinkage();
        keywordLinkage_2.setLinkID(100);
        keywordLinkage_2.setKeywordID(201);
        entityManager.persist(keywordLinkage_1);
        entityManager.persist(keywordLinkage_2);
        entityManager.flush();

        //when
        knowledgeBase_repository.deleteFromkeywordlinkage(100);

        //then
        List<Keywordlinkage> found = knowledgeBase_repository.getAllKeywordLinkage();
        assertThat(found.size()).isEqualTo(0);
    }
}
