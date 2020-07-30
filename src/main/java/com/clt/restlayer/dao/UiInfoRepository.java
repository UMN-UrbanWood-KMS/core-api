/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.clt.restlayer.dao;

//import hello.Keywords;

//import java.util.List;

import com.clt.restlayer.model.Keywords;
import com.clt.restlayer.model.UiInfo;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UiInfoRepository extends CrudRepository<UiInfo, Integer> {

    @Query("SELECT info from UiInfo info")
    List<UiInfo> getUiInfo();

}