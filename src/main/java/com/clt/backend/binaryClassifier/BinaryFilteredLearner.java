package com.clt.backend.binaryClassifier;

import weka.classifiers.Evaluation;
import weka.classifiers.functions.SMO;
import weka.classifiers.meta.FilteredClassifier;
import weka.core.Instances;
import weka.core.converters.ArffLoader;
import weka.core.tokenizers.AlphabeticTokenizer;
import weka.filters.unsupervised.attribute.StringToWordVector;

import java.io.*;
import java.util.Random;

public class BinaryFilteredLearner {


    /**
     * Object that stores training data.
     */
    Instances trainData;
    /**
     * Object that stores the filter
     */
    StringToWordVector filter;
    /**
     * Object that stores the classifier
     */
    FilteredClassifier classifier;

    /**
     * This method loads a dataset in ARFF format. If the file does not exist, or
     * it has a wrong format, the attribute trainData is null.
     * @param fileName The name of the file that stores the dataset.
     */
    public void loadDataset(String fileName) {
        try {
            BufferedReader reader = new BufferedReader(new FileReader(fileName));
            ArffLoader.ArffReader arff = new ArffLoader.ArffReader(reader);
            trainData = arff.getData();
            System.out.println("===== Loaded dataset: " + fileName + " =====");
            reader.close();
        }
        catch (IOException e) {
            System.out.println("Problem found when reading: " +e);
        }
    }

    /**
     * This method evaluates the classifier. As recommended by WEKA documentation,
     * the classifier is defined but not trained yet. Evaluation of previously
     * trained classifiers can lead to unexpected results.
     */
    public void evaluate() {
        try {
            trainData.setClassIndex(trainData.numAttributes()-1);
            filter = new StringToWordVector();
            filter.setAttributeIndices("First");
            filter.setTokenizer(new AlphabeticTokenizer());
            //filter.setStopwordsHandler(new Rainbow());
            filter.setMinTermFreq(15);
            filter.setWordsToKeep(100000);
            classifier = new FilteredClassifier();
            classifier.setFilter(filter);
            classifier.setClassifier(new SMO());
            Evaluation eval = new Evaluation(trainData);
            eval.crossValidateModel(classifier, trainData, 3, new Random(1));
            System.out.println(eval.toSummaryString());
            System.out.println(eval.toClassDetailsString());
            System.out.println("===== Evaluating on filtered (training) dataset done =====");
        }
        catch (Exception e) {
            System.out.println("Problem found when evaluating"+e);
        }
    }

    /**
     * This method trains the classifier on the loaded dataset.
     */
    public void learn() {
        try {
            trainData.setClassIndex(trainData.numAttributes()-1);
            filter = new StringToWordVector();
            filter.setAttributeIndices("First");
            filter.setTokenizer(new AlphabeticTokenizer());
            //filter.setStopwordsHandler(new Rainbow());
            filter.setMinTermFreq(15);
            filter.setWordsToKeep(100000);
            classifier = new FilteredClassifier();
            classifier.setFilter(filter);
            classifier.setClassifier( new SMO());
            classifier.buildClassifier(trainData);
            // Uncomment to see the classifier
            // System.out.println(classifier);
            System.out.println("===== Training on filtered (training) dataset done =====");
        }
        catch (Exception e) {
            System.out.println("Problem found when training"+e);
        }
    }

    /**
     * This method saves the trained model into a file. This is done by
     * simple serialization of the classifier object.
     * @param fileName The name of the file that will store the trained model.
     */
    public void saveModel(String fileName) {
        try {
            ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(fileName));
            out.writeObject(classifier);
            out.close();
            System.out.println("===== Saved model: " + fileName + " =====");
        }
        catch (IOException e) {
            System.out.println("Problem found when writing: " + fileName);
        }
    }

    public static void main (String[] args) {

        BinaryFilteredLearner learner;
        learner = new BinaryFilteredLearner();
        // clt.train.arff contains the Training set for the Binary Classifier.
        learner.loadDataset("src/main/resources/clt.train.arff");
        // Evaluation must be done before training
        learner.evaluate();
        learner.learn();
        learner.saveModel("src/main/resources/binaryModel.model");
    }

}
