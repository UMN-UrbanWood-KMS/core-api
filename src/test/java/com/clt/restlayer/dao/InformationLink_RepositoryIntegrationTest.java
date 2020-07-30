package com.clt.restlayer.dao;

import com.clt.restlayer.model.InformationLink;
import com.clt.restlayer.model.Keywordlinkage;
import com.clt.restlayer.model.Referrertrack;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.junit4.SpringRunner;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@RunWith(SpringRunner.class)
@DataJpaTest
public class InformationLink_RepositoryIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private InformationLink_Repository informationLink_repository;

    @Test
    public void findLinkByMainUrlTest(){

        //Given
        InformationLink link = new InformationLink();
        link.setMainURL("www.google.com");
        entityManager.persist(link);
        entityManager.flush();

        //when
        List<InformationLink> found = informationLink_repository.getInformationLinkByMainURL("www.google.com");

        //then
        assertThat(found.get(0).getMainURL()).isEqualTo(link.getMainURL());
    }

    @Test
    public void getLivePapersTest(){

        //given
        InformationLink relevantLink = new InformationLink();
        relevantLink.setLinkID(1);
        relevantLink.setCategory("market");
        relevantLink.setKeywordCount(1);
        relevantLink.setMainURL("www.isRelevant.isLive.com");
        relevantLink.setGoLive(true);
        relevantLink.setIsRelevant(true);

        InformationLink relevantLink_withZeroKeywordCount = new InformationLink();
        relevantLink_withZeroKeywordCount.setLinkID(2);
        relevantLink_withZeroKeywordCount.setCategory("market");
        relevantLink_withZeroKeywordCount.setKeywordCount(0);
        relevantLink_withZeroKeywordCount.setMainURL("www.isRelevant.isLive.zeroKeywordCount.com");
        relevantLink_withZeroKeywordCount.setGoLive(true);
        relevantLink_withZeroKeywordCount.setIsRelevant(true);

        InformationLink irrelevantLink = new InformationLink();
        irrelevantLink.setLinkID(3);
        irrelevantLink.setCategory("market");
        irrelevantLink.setKeywordCount(1);
        irrelevantLink.setMainURL("www.notRelavant.isLive.com");
        irrelevantLink.setGoLive(true);
        irrelevantLink.setIsRelevant(false);

        InformationLink goLiveFalse = new InformationLink();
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
        List<InformationLink> found = informationLink_repository.getLivePapers();

        //then
        assertThat(found.size()).isEqualTo(1);
        if(found.size()!=0){
            assertThat(found.get(0).getMainURL()).isEqualTo("www.isRelevant.isLive.com");
        }
    }

    @Test
    public void getNotLivePapersTest(){

        //given
        InformationLink notLiveLink= new InformationLink();
        notLiveLink.setLinkID(1);
        notLiveLink.setCategory("market");
        notLiveLink.setKeywordCount(1);
        notLiveLink.setMainURL("www.isNotLive.com");
        notLiveLink.setGoLive(false);
        notLiveLink.setIsRelevant(true);
        entityManager.persist(notLiveLink);
        entityManager.flush();

        //when
        List<InformationLink> found = informationLink_repository.getNotLivePapers();
        //then
        assertThat(found.size()).isEqualTo(1);
        if(found.size()!=0){
            assertThat(found.get(0).getMainURL()).isEqualTo("www.isNotLive.com");
        }
    }

    @Test
    public void getAllJunkPapersTest() {

        //given
        InformationLink junkLink = new InformationLink();
        junkLink.setLinkID(1);
        junkLink.setCategory("market");
        junkLink.setKeywordCount(1);
        junkLink.setMainURL("www.isJunk.com");
        junkLink.setIsRelevant(false);

        InformationLink junkLink_NoKeywordCount = new InformationLink();
        junkLink_NoKeywordCount.setLinkID(2);
        junkLink_NoKeywordCount.setCategory("market");
        junkLink_NoKeywordCount.setKeywordCount(0);
        junkLink_NoKeywordCount.setMainURL("www.isJunk.NoKeywordCount.com");
        junkLink_NoKeywordCount.setIsRelevant(false);


        InformationLink isJunk_NullCategory= new InformationLink();
        isJunk_NullCategory.setLinkID(3);
        isJunk_NullCategory.setCategory(null);
        isJunk_NullCategory.setKeywordCount(0);
        isJunk_NullCategory.setMainURL("www.isJunk.NullCategory.com");
        isJunk_NullCategory.setIsRelevant(false);

        entityManager.persist(junkLink);
        entityManager.persist(junkLink_NoKeywordCount);
        entityManager.persist(isJunk_NullCategory);
        entityManager.flush();

        //when
        List<InformationLink> found = informationLink_repository.getAllJunkPapers();

        //then
        assertThat(found.size()).isEqualTo(1);
        if(found.size()!=0){
            assertThat(found.get(0).getMainURL()).isEqualTo("www.isJunk.com");
        }
    }


    @Test
    public void deleteInformationLinkByLinkIDsTest(){

        //given
        List<Integer> linksToBedeleted = new ArrayList<Integer>();

        InformationLink link1 = new InformationLink();
        link1.setLinkID(1);
        link1.setMainURL("www.linkID_1.com");
        link1.setCategory("market");
        link1.setKeywordCount(1);
        link1.setIsRelevant(true);

        linksToBedeleted.add(link1.getLinkID());

        InformationLink link2 = new InformationLink();
        link2.setLinkID(2);
        link2.setMainURL("www.linkID_2.com");
        link2.setCategory("market");
        link2.setKeywordCount(1);
        link2.setIsRelevant(true);


        //Not deleting linkID 2

        InformationLink link3 = new InformationLink();
        link3.setLinkID(3);
        link3.setMainURL("www.linkID_3.com");
        link3.setCategory("market");
        link3.setKeywordCount(1);
        link3.setIsRelevant(true);

        linksToBedeleted.add(link3.getLinkID());

        InformationLink link4 = new InformationLink();
        link4.setLinkID(4);
        link4.setMainURL("www.linkID_4.com");
        link4.setCategory("market");
        link4.setKeywordCount(1);
        link4.setIsRelevant(true);

        linksToBedeleted.add(link4.getLinkID());

        InformationLink link5 = new InformationLink();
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
        informationLink_repository.deleteInformationLinkByLinkIDs(linksToBedeleted);

        //then
        //Only linkID_2 should exist in the database as all others were deleted.
        List<InformationLink> found = informationLink_repository.getAllPapers();
        assertThat(found.size()).isEqualTo(1);
        if(found.size()!=0){
            assertThat(found.get(0).getMainURL()).isEqualTo("www.linkID_2.com");
        }

    }

    @Test
    public void deleteFromReferrerTrackTest(){

        //given
        Referrertrack refTrack_1 = new Referrertrack();
        refTrack_1.setSourceID(100);
        refTrack_1.setDestID(200);
        Referrertrack refTrack_2 = new Referrertrack();
        refTrack_2.setSourceID(100);
        refTrack_2.setDestID(201);
        entityManager.persist(refTrack_1);
        entityManager.persist(refTrack_2);
        entityManager.flush();

        //when
        informationLink_repository.deleteFromReferrerTrack(100);

        //then
        List<Referrertrack> found = informationLink_repository.getAllReferrerTracks();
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
        informationLink_repository.deleteFromkeywordlinkage(100);

        //then
        List<Keywordlinkage> found = informationLink_repository.getAllKeywordLinkage();
        assertThat(found.size()).isEqualTo(0);
    }
}
