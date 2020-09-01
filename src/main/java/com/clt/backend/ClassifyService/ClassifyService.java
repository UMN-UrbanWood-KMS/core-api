package com.clt.backend.ClassifyService;
//package umn.edu.urbandb.ClassifyService;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.clt.backend.ClassifyService.Predict.Data;
import com.clt.backend.ClassifyService.Predict.Params;
import com.clt.backend.ClassifyService.Predict.Response;

import java.net.URI;
import java.net.http.HttpClient;  // java.net phased out in 2017.
import java.net.http.HttpRequest; // java.net not present in Java 14.
import java.net.http.HttpResponse;
import java.util.ArrayList;


public class ClassifyService {

    private HttpClient httpClient;
    private ObjectMapper mapper;
    private final String ENDPOINT = "http://127.0.0.1:8000/";

    public ClassifyService() {
        httpClient = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_2)
                    .build();
        mapper = new ObjectMapper();
    }

    private Response callPredict(String params) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .POST(HttpRequest.BodyPublishers.ofString(params))
                .uri(URI.create(ENDPOINT + "documents/predict/"))
                .setHeader("Content-Type", "application/json")
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return mapper.readValue(response.body(), Response.class);
    }

    public Response predict(Params params) throws Exception {
        return callPredict(mapper.writeValueAsString(params));
    }

    public Response predict(String bodyText) throws Exception {
        Params params = new Params();
        Data data = new Data();
        ArrayList<String> document = new ArrayList<>();
        document.add(bodyText);
        data.setDocument(document);
        params.setData(data);
        params.setType("distribution");
        return predict(params);
    }
}