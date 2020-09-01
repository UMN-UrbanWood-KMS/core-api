package com.clt.backend.ClassifyService;
//package umn.edu.urbandb.ClassifyService;

import umn.edu.urbandb.ClassifyService.Predict.Prediction;

import java.util.ArrayList;

public class Util {

    public static ArrayList<String> getMostProbableClasses(ArrayList<Prediction> predictions) {
        ArrayList<String> predictedClasses = new ArrayList<>();
        if (predictions.size() == 0) {
            return predictedClasses;
        }
        predictedClasses.add(predictions.get(0).getCategory());
        if (predictions.size() == 1) {
            return predictedClasses;
        }
        Float highestProbability = predictions.get(0).getProbability();
        Float secondHighestProbability = predictions.get(1).getProbability();
        Float predictionDifference = highestProbability - secondHighestProbability;
        if (predictionDifference / highestProbability < 0.3) {
            predictedClasses.add(predictions.get(1).getCategory());
        }
        return predictedClasses;
    }

}
