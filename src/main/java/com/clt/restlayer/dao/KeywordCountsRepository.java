/**
 *
 * @author
 */

package com.clt.restlayer.dao;

//import hello.InformationLink;

import com.clt.restlayer.model.CategoryCounts;
import com.clt.restlayer.model.KeywordCounts;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KeywordCountsRepository extends CrudRepository<KeywordCounts, Long> {

    @Query("SELECT keyword FROM KeywordCounts keyword")
    List<KeywordCounts> getKeywordCounts();

}