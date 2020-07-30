/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.clt.restlayer.model;

import javax.persistence.Entity;
import javax.persistence.Id;
import java.io.Serializable;


@Entity
public class Keywords implements Serializable {
    @Id
    private int keywordID;
    private String keyword;

    //private Keywords() {

    //}

    //public Keywords(int ID, String keyword) {
    //    this.keywordID = ID;
    //    this.keyword = keyword;
    //}


    public void setkeywordID(int ID) {
        this.keywordID = ID;
    }
    public int getkeywordID(){
        return this.keywordID;
    }


    public void setkeyword(String keyword){
        this.keyword = keyword;
    }
    public String getkeyword(){
        return this.keyword;
    }
}