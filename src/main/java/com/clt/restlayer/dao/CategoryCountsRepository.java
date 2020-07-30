/**
 *
 * @author
 */

package com.clt.restlayer.dao;

//import hello.InformationLink;

import com.clt.restlayer.model.Categories;
import com.clt.restlayer.model.CategoryCounts;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryCountsRepository extends CrudRepository<CategoryCounts, Long> {

    @Query("SELECT category FROM CategoryCounts category")
    List<CategoryCounts> getCategoryCounts();

}