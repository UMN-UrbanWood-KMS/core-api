package com.clt.backend.ClassifyService.Predict;
//package umn.edu.urbandb.ClassifyService.Predict;

import java.util.ArrayList;

public class Response {

    private ArrayList<Prediction> categories;

    public Response() {
        categories = new ArrayList<>();
    }

    public ArrayList<Prediction> getCategories() {
        return categories;
    }

    public void setCategories(ArrayList<Prediction> categories) {
        this.categories = categories;
    }
}
