/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.clt.restlayer.dao;

//import hello.Keywords;

//import java.util.List;

import com.clt.restlayer.model.Keywords;
import org.apache.lucene.analysis.miscellaneous.KeepWordFilter;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KeywordsRepository extends CrudRepository<Keywords, Integer> {

    @Query("SELECT key from Keywords key WHERE key.keyword like 'C%'")
    List<Keywords> getCLTKeywords();

    //APIs for OLD UI integration
    @Query("SELECT key from Keywords key")
    List<Keywords> getKeywords();

    @Modifying
    @Query("delete from Keywords keyword where keyword.keywordID in ?1")
    void deleteKeywordsByIds(List<Integer> ids);
}