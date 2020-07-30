/**
 *
 * @author
 */

package com.clt.restlayer.dao;

import com.clt.restlayer.model.RelevantCountByCategoryByUrl;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RelevantCountByCategoryByUrlRepository extends CrudRepository<RelevantCountByCategoryByUrl, Long> {

    @Query("SELECT relevantCount FROM RelevantCountByCategoryByUrl relevantCount where relevantCount.mainURL = :#{#mainURL}")
    List<RelevantCountByCategoryByUrl> getRelevantCountByCategoryByUrlRepositories(@Param("mainURL") String mainURL);

}