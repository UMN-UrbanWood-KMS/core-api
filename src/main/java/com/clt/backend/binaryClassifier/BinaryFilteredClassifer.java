/**
 * A Java class that implements a simple text classifier, based on WEKA.
 * To be used with MyFilteredLearner.java.
 * WEKA is available at: http://www.cs.waikato.ac.nz/ml/weka/
 * Copyright (C) 2013 Jose Maria Gomez Hidalgo - http://www.esp.uem.es/jmgomez
 *
 * This program is free software: you can redistribute it and/or modify
 * it for any purpose.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 */
package com.clt.backend.binaryClassifier;

import weka.classifiers.meta.FilteredClassifier;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.FastVector;
import weka.core.Instances;

import java.io.*;

/**
 * This class implements a simple text classifier in Java using WEKA.
 * It loads a file with the text to classify, and the model that has been
 * learnt with MyFilteredLearner.java.
 * @author Jose Maria Gomez Hidalgo - http://www.esp.uem.es/jmgomez
 * @see BinaryFilteredLearner
 */
public class BinaryFilteredClassifer {

    /**
     * String that stores the text to classify
     */
    static String text;
    /**
     * Object that stores the instance.
     */
    Instances instances;
    /**
     * Object that stores the classifier.
     */
    FilteredClassifier classifier;

    /**
     * This method loads the text to be classified.
     * @param fileName The name of the file that stores the text.
     */
    public void load(String fileName) {
        try {
            BufferedReader reader = new BufferedReader(new FileReader(fileName));
            String line;
            text = "";
            while ((line = reader.readLine()) != null) {
                text = text + " " + line;
            }
            //System.out.println("===== Loaded text data: " + fileName + " =====");
            reader.close();
            //System.out.println(text);
        }
        catch (IOException e) {
            System.out.println("Problem found when reading: " + fileName);
        }
    }

    /**
     * This method loads the model to be used as classifier.
     * @param fileName The name of the file that stores the text.
     */
    public void loadModel(String fileName) {
        try {
            InputStream inc = this.getClass().getClassLoader().getResourceAsStream(fileName);
            ObjectInputStream in = new ObjectInputStream(inc);
            Object tmp = in.readObject();
            classifier = (FilteredClassifier) tmp;
            in.close();
            //System.out.println("===== Loaded model: " + fileName + " =====");
        }
        catch (Exception e) {
            // Given the cast, a ClassNotFoundException must be caught along with the IOException
            System.out.println("Problem found when reading: " + fileName);
        }
    }

    /**
     * This method performs the classification of the instance.
     * Output is done at the command-line.
     */
    public String classify() {
        double pred = 0D;
        try {
            pred = classifier.classifyInstance(instances.instance(0));
            //System.out.println("===== Classified instance =====");
            //System.out.println("Class predicted: " + instances.classAttribute().value((int) pred));
        }
        catch (Exception e) {
            System.out.println("Problem found when classifying the text"+e);
        }
        return instances.classAttribute().value((int) pred);
    }

    /**
     * Main method. It is an example of the usage of this class.
     * @param args Command-line arguments: fileData and fileModel.
     */
    public static void main (String[] args) {

    }

    public static boolean getBinaryRelevance(String textToClassify){
        boolean isRelevant = true;
        text = textToClassify;
        BinaryFilteredClassifer classifier;
        classifier = new BinaryFilteredClassifer();
        classifier.loadModel("binaryModel.model");
        /**
         * Handle the case where the text is empty
         * **/
        try{
            classifier.makeBinaryInstance();
            String classified = classifier.classify();
            isRelevant = (classified == "true") ? true : false;
        }catch(Exception e){
            System.out.println("Error in Binary Classifier"+e);
        }
        return isRelevant;
    }

    private void makeBinaryInstance() {
        // Create the attributes, class and text
        FastVector fvNominalVal = new FastVector(2);
        fvNominalVal.addElement("true");
        fvNominalVal.addElement("false");
        Attribute attribute1 =   new Attribute("class", fvNominalVal);
        Attribute attribute2 = new Attribute("text",(FastVector) null);
        // Create list of instances with one element
        FastVector fvWekaAttributes = new FastVector(2);
        fvWekaAttributes.addElement(attribute2);
        fvWekaAttributes.addElement(attribute1);
        instances = new Instances("Test relation", fvWekaAttributes, 1);
        // Set class index
        instances.setClassIndex(instances.numAttributes()-1);
        DenseInstance instance = new DenseInstance(2);
        instance.setValue(attribute2, text);
        instances.add(instance);
    }
}

