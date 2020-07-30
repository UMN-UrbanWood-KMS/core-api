/**
 *
 * @author
 */

package com.clt.restlayer.dao;

import com.clt.restlayer.model.InformationLink;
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
public interface InformationLink_Repository extends CrudRepository<InformationLink, Integer> {


    @Query("SELECT link FROM InformationLink link "+
            "WHERE status = 30 ORDER BY RAND()")
    List<InformationLink> UnexploredQuery();


    @Query("SELECT link from InformationLink link "+
            "WHERE to_days(now())- to_days(discovered) > 30 " +
            "ORDER BY RAND()")
    List<InformationLink> ExpiredQuery();

    @Query("SELECT link from InformationLink link "+
            "WHERE status = 30 and mainURL !='academia.edu' and " +
            "mainURL !='deepdyve.com' and mainURL != 'ascelibrary.org' and mainURL in "+
            "(select mainURL from InformationLink where keywordCount > 30 and goLive is true) " +
            "ORDER BY RAND()")
    List<InformationLink> HighYieldQuery();

    @Query("SELECT link from InformationLink link "+
            "WHERE status = 50 ORDER BY RAND()")
    List<InformationLink> ErrorCorrectQuery();


    @Query("SELECT link from InformationLink link WHERE link.authors like '%espinoza%'")
    List<InformationLink> OmarsPapers();

/*
    @Query("SELECT link from InformationLink link WHERE link.keywordCount > 0 and goLive is true")
    Page<InformationLink> AllPapers(Pageable pageable);
*/


    @Query("SELECT link from InformationLink link WHERE link.keywordCount > 0 and link.category in :#{#category} and link.goLive is true")
    Page<InformationLink> AllPapers_category(Pageable pageable, @Param("category") String[] category);

    @Query("SELECT link from InformationLink link WHERE link.keywordCount > 0 and (link.linkType in :#{#linktype}) and link.goLive is true")
    Page<InformationLink> AllPapers_linkType(Pageable pageable, @Param("linktype") String[] linktype);

    @Query("SELECT link from InformationLink link WHERE link.keywordCount > 0 and " +
            "link.linkType in (:linktype) and link.category in (:category)  and link.goLive is true")
    Page<InformationLink> AllPapers_bothFilters(Pageable pageable, @Param("linktype") String []linktype,  @Param("category") String []category);

    @Query("SELECT link from InformationLink link WHERE link.keywordCount > 0 " +
            "and link.goLive is true")
    Page<InformationLink> AllPapers(Pageable pageable);

    @Query("SELECT link from InformationLink link WHERE link.keywordCount > 0 " +
            "and link.goLive is true ORDER BY link.lastExplored desc")
    Page<InformationLink> AllPapers_SortByLastExplored(Pageable pageable);

    @Query("SELECT link from InformationLink link WHERE link.keywordCount > 0 and " +
            "(:linktype is not null and link.linkType = :linktype) and (:category is not null and link.category = :category)  and link.goLive is true")
    Page<InformationLink> AllPapersMagic(Pageable pageable, @Param("linktype") String linktype,  @Param("category") String category);


    //All the APIs needed for the old UI

    //Get All papers ( No pagination for old UI )
    @Query("SELECT link from InformationLink link where link.category is not null and link.keywordCount > 0 and link.isRelevant = true order by link.lastExplored desc")
    List<InformationLink> getAllPapers();

    @Query("SELECT link from InformationLink link where link.category is not null and link.keywordCount > 0 and link.isRelevant = true and link.goLive = false order by link.lastExplored desc")
    List<InformationLink> getNotLivePapers();

    @Query("SELECT link from InformationLink link where link.category is not null and link.keywordCount > 0 and link.isRelevant = true and link.goLive = true order by link.lastExplored desc")
    List<InformationLink> getLivePapers();

    @Query("SELECT link from InformationLink link where link.category is not null and link.keywordCount > 0 and link.isRelevant = false order by link.lastExplored desc")
    @Cacheable("junk")
    List<InformationLink> getAllJunkPapers();

    // New APIs

    @Query("SELECT link from InformationLink link where link.category is not null and link.isRelevant = true order by link.lastExplored desc")
    List<InformationLink> getAllPapersPaginated(Pageable pageable);

    @Query("SELECT link from InformationLink link where link.category is not null and link.isRelevant = true and link.goLive = false order by link.lastExplored desc")
    List<InformationLink> getNotLivePapersPaginated(Pageable pageable);

    @Query("SELECT link from InformationLink link where link.category is not null and link.isRelevant = true and link.goLive = true order by link.lastExplored desc")
    List<InformationLink> getLivePapersPaginated(Pageable pageable);

    @Query("SELECT link from InformationLink link where link.category is not null and link.isRelevant = false order by link.lastExplored desc")
    @Cacheable("junk")
    List<InformationLink> getAllJunkPapersPaginated(Pageable pageable);

    @Modifying
    @Query("delete from InformationLink link where link.linkID in ?1")
    void deleteInformationLinkByLinkIDs(List<Integer> ids);

    @Query("SELECT link from InformationLink link where link.mainURL = :#{#mainURL}")
    List<InformationLink>  getInformationLinkByMainURL(@Param("mainURL") String mainURL);

    @Query("SELECT link from InformationLink link where link.linkURL = :#{#linkURL}")
    List<InformationLink>  getInformationLinkByLinkURL(@Param("linkURL") String linkURL);

    @Modifying
    @Query(value = "delete from Referrertrack where sourceID = :#{#sourceID}")
    int deleteFromReferrerTrack(@Param("sourceID") int sourceID);

    @Query(value= "SELECT refferer from Referrertrack refferer")
    List<Referrertrack> getAllReferrerTracks();

    @Modifying
    @Query(value = "delete from Keywordlinkage where linkID = :#{#linkID}")
    int deleteFromkeywordlinkage(@Param("linkID") int linkID);

    @Query(value= "SELECT keywordLinkage from Keywordlinkage keywordLinkage")
    List<Keywordlinkage> getAllKeywordLinkage();

    /*@Query("SELECT link from InforamtionLink link where link.linkID = :id")
    InformationLink findByLinkID(@Param("id") Long id);
*/
}