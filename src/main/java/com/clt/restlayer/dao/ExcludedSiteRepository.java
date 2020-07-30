/**
 *
 * @author
 */

package com.clt.restlayer.dao;

//import hello.InformationLink;

import com.clt.restlayer.model.ExcludedSite;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExcludedSiteRepository extends CrudRepository<ExcludedSite, String> {

    @Query("SELECT site FROM ExcludedSite site")
    List<ExcludedSite> getExcludedSites();

}