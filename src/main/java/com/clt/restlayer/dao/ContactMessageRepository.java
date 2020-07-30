/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.clt.restlayer.dao;

//import hello.Keywords;

//import java.util.List;

import com.clt.restlayer.model.ContactMessage;
import com.clt.restlayer.model.UiInfo;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContactMessageRepository extends CrudRepository<ContactMessage, Integer> {

    @Query("SELECT message from ContactMessage message order by id desc")
    List<ContactMessage> getAllContactMessages();

}