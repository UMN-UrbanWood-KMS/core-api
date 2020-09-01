package com.clt.backend.ClassifyService.Predict;
//package umn.edu.urbandb.ClassifyService.Predict;

public class Prediction {

    private String category;
    private Float probability;

    @Override
    public String toString() {
        return "Prediction{" +
                "category='" + category + '\'' +
                ", probability=" + probability +
                '}';
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Float getProbability() {
        return probability;
    }

    public void setProbability(Float probability) {
        this.probability = probability;
    }
}
