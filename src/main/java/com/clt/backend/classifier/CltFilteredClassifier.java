/**
 * A Java class that implements a simple text classifier, based on WEKA.
 * To be used with CltFilteredLearner.java.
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
package com.clt.backend.classifier;

import weka.classifiers.meta.FilteredClassifier;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.FastVector;
import weka.core.Instances;

import java.io.*;

/**
 * This class implements the Classifier.
 * @author rahul bora
 */
public class CltFilteredClassifier {

    /**
     * String that stores the text to classify
     */
    String text;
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
            System.out.println("===== Loaded model: " + fileName + " =====");
        }
        catch (Exception e) {
            // Given the cast, a ClassNotFoundException must be caught along with the IOException
            System.out.println("Problem found when reading: " + fileName);
        }
    }

    /**
     * This method creates the instance to be classified, from the text that has been read.
     */
    public void makeInstance() {
        // Create the attributes, class and text
        FastVector fvNominalVal = new FastVector(7);
        fvNominalVal.addElement("fireperformance");
        fvNominalVal.addElement("seismic");
        fvNominalVal.addElement("rawmaterial");
        fvNominalVal.addElement("moisture");
        fvNominalVal.addElement("market");
        fvNominalVal.addElement("vibration");
        fvNominalVal.addElement("connectors");
        Attribute attribute1 = new Attribute("class", fvNominalVal);
        Attribute attribute2 = new Attribute("text",(FastVector) null);
        // Create list of instances with one element
        FastVector fvWekaAttributes = new FastVector(2);
        fvWekaAttributes.addElement(attribute2);
        fvWekaAttributes.addElement(attribute1);
        instances = new Instances("Test relation", fvWekaAttributes, 1);
        instances.setClassIndex(instances.numAttributes()-1);
        DenseInstance instance = new DenseInstance(2);
        instance.setValue(attribute2, text);
        instances.add(instance);
    }

    /**
     * This method performs the classification of the instance.
     * Output is returned as a string.
     */
    public String classify() {
        double pred = 0L;
        try {
            pred = classifier.classifyInstance(instances.instance(0));
            System.out.println("===== Classified instance =====");
            System.out.println("Class predicted: " + instances.classAttribute().value((int) pred));
        }
        catch (Exception e) {
            System.out.println("Problem found when classifying the text"+e);
        }
        return ( instances.classAttribute().value((int) pred));
    }

    /**
     * Main method. It is an example of the usage of this class.
     * @param args Command-line arguments: fileData and fileModel.
     * This is present only for testing purpose. classifyCLT will be called to classify the document.
     */
    public static void main (String[] args) {

        CltFilteredClassifier classifier;
        classifier = new CltFilteredClassifier();
        classifier.loadModel("src/main/java/trainer/saveModel.model");
        File folder = new File( "src/main/java/trainer/textDocs");
        File listofFiles[] = folder.listFiles();
        for(int i=0; i<listofFiles.length; i++){
            System.out.println(listofFiles[i].getName());
            classifier.load("src/main/java/trainer/textDocs/"+listofFiles[i].getName());
            classifier.makeInstance();
            classifier.classify();
            System.out.println("=========================");
        }
    }

    public static String classifyCLT(String resourceText){
        String classifiedClass = null;
        try {
            CltFilteredClassifier classifier;
            classifier = new CltFilteredClassifier();
            //FileUtils.cleanDirectory(new File("tmp"));
            String prefix = "classify";
            String suffix = ".txt";
            File tempFile = File.createTempFile(prefix, suffix);
            tempFile.deleteOnExit();
            PrintWriter writer = new PrintWriter(tempFile);
            writer.print(resourceText);
            writer.close();
            classifier.loadModel("saveModel.model");
            classifier.load(tempFile.getPath());
            classifier.makeInstance();
            classifiedClass = classifier.classify();
            System.out.println("=========================");
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return classifiedClass;
    }


}