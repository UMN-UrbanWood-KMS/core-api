/**
 *
 * @author
 */

package com.clt.restlayer.dao;

//import hello.InformationLink;

import com.clt.restlayer.model.ExcludedUrl;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExcludedUrlRepository extends CrudRepository<ExcludedUrl, String> {

    @Query("SELECT URL FROM ExcludedUrl URL")
    List<ExcludedUrl> getExcludedUrls();

}