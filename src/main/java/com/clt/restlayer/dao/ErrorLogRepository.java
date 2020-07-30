/**
 *
 * @author
 */

package com.clt.restlayer.dao;

//import hello.InformationLink;

import com.clt.restlayer.model.ErrorLog;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ErrorLogRepository extends CrudRepository<ErrorLog, Long> {

    @Query("SELECT error FROM ErrorLog error")
    List<ErrorLog> getErrorLogs();

}