/**
 *
 * @author
 */

package com.clt.restlayer.dao;

//import hello.InformationLink;

import com.clt.restlayer.model.ExcludedSubUrl;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExcludedSubUrlRepository extends CrudRepository<ExcludedSubUrl, String> {

    @Query("SELECT url FROM ExcludedSubUrl url")
    List<ExcludedSubUrl> getExcludedSubUrls();

}