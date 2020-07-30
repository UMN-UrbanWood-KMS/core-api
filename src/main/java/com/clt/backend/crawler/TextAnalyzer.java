package com.clt.backend.crawler;

import com.aylien.textapi.TextAPIClient;
import com.aylien.textapi.TextAPIException;
import com.aylien.textapi.parameters.SummarizeParams;
import com.aylien.textapi.responses.Summarize;

import java.net.MalformedURLException;

public class TextAnalyzer {
    public static String extractSummary(String urlString) {
        StringBuilder result = new StringBuilder();
        try{
            // Modifiy the next line to update the Aylien User Account# and key.
            TextAPIClient client = new TextAPIClient(" f6e5b506", "d6bd68f7e2045b9959ed9fc7f53942d1");
            SummarizeParams.Builder builder = SummarizeParams.newBuilder();
            java.net.URL url = new java.net.URL(urlString);
            
            builder.setUrl(url);
            builder.setNumberOfSentences(10);
            Summarize summary = client.summarize(builder.build());
            for (String sentence: summary.getSentences()) {
                result.append(" "+sentence);
            }
        }catch (MalformedURLException | TextAPIException e){
            e.printStackTrace();
        }
        return result.toString();
    } // extractSummary
    
    /*
     *  Modified: 28-June-2018
     *      Note: Aylien suggests that summarization works better on String documents 
     *            when a title is also supplied.
     */
    public static String extractSummaryFromText(String Document, String Title) {
        StringBuilder result = new StringBuilder(); 
        
        try {
            // Modifiy the next line to update the Aylien User Account# and key.
            TextAPIClient client = new TextAPIClient(" f6e5b506", "d6bd68f7e2045b9959ed9fc7f53942d1");
            SummarizeParams.Builder builder = SummarizeParams.newBuilder();
            
            builder.setText(Document);
            builder.setTitle(Title);
            builder.setNumberOfSentences(10);
            Summarize summary = client.summarize(builder.build());
            for (String sentence: summary.getSentences()) {
                result.append(" "+sentence);
            }
        } catch (TextAPIException e){
            e.printStackTrace();
        }
        
        return result.toString();
    } // extractSummaryFromText  
}
