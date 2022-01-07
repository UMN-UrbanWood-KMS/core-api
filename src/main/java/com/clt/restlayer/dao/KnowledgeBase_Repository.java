/**
 *
 * @author
 */

package com.clt.restlayer.dao;

import com.clt.restlayer.model.KnowledgeBase;
import com.clt.restlayer.model.Keywordlinkage;
import com.clt.restlayer.model.Referrertrack;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KnowledgeBase_Repository extends CrudRepository<KnowledgeBase, Integer> {


    @Query("SELECT link FROM KnowledgeBase link "+
            "WHERE status = 30 ORDER BY RAND()")
    List<KnowledgeBase> UnexploredQuery();


    @Query("SELECT link from KnowledgeBase link "+
            "WHERE to_days(now())- to_days(discovered) > 30 " +
            "ORDER BY RAND()")
    List<KnowledgeBase> ExpiredQuery();

    @Query("SELECT link from KnowledgeBase link "+
            "WHERE status = 30 and mainURL !='academia.edu' and " +
            "mainURL !='deepdyve.com' and mainURL != 'ascelibrary.org' and mainURL in "+
            "(select mainURL from KnowledgeBase where keywordCount > 30 and goLive is true) " +
            "ORDER BY RAND()")
    List<KnowledgeBase> HighYieldQuery();

    @Query("SELECT link from KnowledgeBase link "+
            "WHERE status = 50 ORDER BY RAND()")
    List<KnowledgeBase> ErrorCorrectQuery();


    @Query("SELECT link from KnowledgeBase link WHERE link.authors like '%espinoza%'")
    List<KnowledgeBase> OmarsPapers();

/*
    @Query("SELECT link from KnowledgeBase link WHERE link.keywordCount > 0 and goLive is true")
    Page<KnowledgeBase> AllPapers(Pageable pageable);
*/


    @Query("SELECT link from KnowledgeBase link WHERE link.keywordCount > 0 and " + "" +
            "(link.category in :#{#category} or link.secondaryCategory in :#{#category})" +
            "and link.goLive is true")
    Page<KnowledgeBase> AllPapers_category(Pageable pageable, @Param("category") String[] category);

    @Query("SELECT link from KnowledgeBase link WHERE link.keywordCount > 0 and (link.linkType in :#{#linktype}) and link.goLive is true")
    Page<KnowledgeBase> AllPapers_linkType(Pageable pageable, @Param("linktype") String[] linktype);

    @Query("SELECT link from KnowledgeBase link WHERE link.keywordCount > 0 and " +
            "link.linkType in (:linktype) and (link.category in (:category) or link.secondaryCategory in (:category)) and link.goLive is true")
    Page<KnowledgeBase> AllPapers_bothFilters(Pageable pageable, @Param("linktype") String []linktype, @Param("category") String []category);

    @Query("SELECT link from KnowledgeBase link WHERE link.keywordCount > 0 " +
            "and link.goLive is true")
    Page<KnowledgeBase> AllPapers(Pageable pageable);

    @Query("SELECT link from KnowledgeBase link WHERE link.keywordCount > 0 " +
            "and link.goLive is true ORDER BY link.lastExplored desc")
    Page<KnowledgeBase> AllPapers_SortByLastExplored(Pageable pageable);

    @Query("SELECT link from KnowledgeBase link WHERE link.keywordCount > 0 and " +
            "(:linktype is not null and link.linkType = :linktype) and (:category is not null and link.category = :category)  and link.goLive is true")
    Page<KnowledgeBase> AllPapersMagic(Pageable pageable, @Param("linktype") String linktype, @Param("category") String category);


    //All the APIs needed for the old UI

    //Get All papers ( No pagination for old UI )
    @Query("SELECT link from KnowledgeBase link where link.category is not null and link.keywordCount > 0 and link.isRelevant = true order by link.lastExplored desc, link.linkID desc")
    List<KnowledgeBase> getAllPapers();

    @Query("SELECT link from KnowledgeBase link where link.category is not null and link.keywordCount > 0 and link.isRelevant = true and link.goLive = false order by link.lastExplored desc")
    List<KnowledgeBase> getNotLivePapers();

    @Query("SELECT link from KnowledgeBase link where link.category is not null and link.keywordCount > 0 and link.isRelevant = true and link.goLive = true order by link.lastExplored desc")
    List<KnowledgeBase> getLivePapers();

    @Query("SELECT link from KnowledgeBase link where link.category is not null and link.keywordCount > 1 and link.isRelevant = false order by link.lastExplored desc")
    @Cacheable("junk")
    List<KnowledgeBase> getAllJunkPapers();

    @Query("select link.isRelevant, count(link.linkID) as counts from KnowledgeBase link where link.keywordCount > 0 and link.isRelevant is not null group by link.isRelevant")
    List<CountsByRelevance> getCountsByRelevance();

    @Query("select link.goLive, count(link.linkID) as counts from KnowledgeBase link where link.keywordCount > 0 and link.isRelevant = true group by link.goLive")
    List<CountsByLive> getCountsByLive();

    // New APIs

    @Query("SELECT link from KnowledgeBase link where link.category is not null and link.isRelevant = true order by link.lastExplored desc")
    List<KnowledgeBase> getAllPapersPaginated(Pageable pageable);

    @Query("SELECT link from KnowledgeBase link where link.category is not null and link.isRelevant = true and link.goLive = false order by link.lastExplored desc")
    List<KnowledgeBase> getNotLivePapersPaginated(Pageable pageable);

    @Query("SELECT link from KnowledgeBase link where link.category is not null and link.isRelevant = true and link.goLive = true order by link.lastExplored desc")
    List<KnowledgeBase> getLivePapersPaginated(Pageable pageable);

    @Query("SELECT link from KnowledgeBase link where link.category is not null and link.isRelevant = false order by link.lastExplored desc")
    @Cacheable("junk")
    List<KnowledgeBase> getAllJunkPapersPaginated(Pageable pageable);

    @Modifying
    @Query("delete from KnowledgeBase link where link.linkID in ?1")
    void deleteInformationLinkByLinkIDs(List<Integer> ids);

    @Query("SELECT link from KnowledgeBase link where link.mainURL = :#{#mainURL}")
    List<KnowledgeBase>  getInformationLinkByMainURL(@Param("mainURL") String mainURL);

    @Query("SELECT link from KnowledgeBase link where link.linkURL = :#{#linkURL}")
    List<KnowledgeBase>  getInformationLinkByLinkURL(@Param("linkURL") String linkURL);

    @Modifying
    @Query(value = "delete from Referrertrack where sourceURL = :#{#sourceURL}")
    int deleteFromReferrerTrack(@Param("sourceURL") String sourceURL);

    @Query(value= "SELECT refferer from Referrertrack refferer")
    List<Referrertrack> getAllReferrerTracks();

    @Modifying
    @Query(value = "delete from Keywordlinkage where linkID = :#{#linkID}")
    int deleteFromkeywordlinkage(@Param("linkID") int linkID);

    @Query(value= "SELECT keywordLinkage from Keywordlinkage keywordLinkage")
    List<Keywordlinkage> getAllKeywordLinkage();

    @Query("SELECT link from KnowledgeBase link where link.linkID = :id")
    KnowledgeBase findByLinkID(@Param("id") Long id);
}
