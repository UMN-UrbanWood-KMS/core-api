package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

import org.apache.cxf.jaxrs.client.WebClient;
import org.apache.cxf.jaxrs.ext.multipart.Attachment;
import org.apache.cxf.jaxrs.ext.multipart.ContentDisposition;
import org.apache.cxf.jaxrs.ext.multipart.MultipartBody;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.ContentHandler;
import org.apache.tika.parser.journal.TEIDOMParser; // was not needed in old project?

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class GrobidRESTParser {

    private static final Logger LOG = LoggerFactory.getLogger(GrobidRESTParser.class);
    private static final String GROBID_REST_HOST = "http://localhost:8070";
    private static final String GROBID_ISALIVE_PATH = "/api/isalive"; // isalive
    private static final String GROBID_PROCESSHEADER_PATH = "/processHeaderDocument";
    private String restHostUrlStr;

    public GrobidRESTParser() {
        String restHostUrlStr = null;
        try {
            restHostUrlStr = readRestUrl();
        } catch (IOException e) {
            LOG.warn("can't read rest url", e);
        }

        if (restHostUrlStr == null
                || (restHostUrlStr != null && restHostUrlStr.equals(""))) {
            this.restHostUrlStr = GROBID_REST_HOST;
        } else {
            this.restHostUrlStr = restHostUrlStr;
        }
    }

    public Map<String, String> parse(String filePath, ContentHandler handler, Metadata metadata,
                                     ParseContext context) {
        String abs = null;
        Map <String, String>resultMap = new HashMap<String, String>();
        Response response = null;

        try {

            File pdfFile = new File(filePath);

            ContentDisposition cd = new ContentDisposition(
                    "form-data; name=\"input\"; filename=\"" + pdfFile.getName() + "\"");
            Attachment att = new Attachment("input", new FileInputStream(pdfFile), cd);

            if (att == null) System.out.println("att is null!");


            MultipartBody body = new MultipartBody(att);


            response = WebClient
                    .create(restHostUrlStr + GROBID_PROCESSHEADER_PATH)
                    .accept(MediaType.APPLICATION_XML).type(MediaType.MULTIPART_FORM_DATA)
                    .post(body);
        } catch (Exception e) {
            System.out.println("RestParser Exception file path =" + filePath + "\n");
            System.out.println("RestParser message:"+ e.getMessage());
            return null;
        }

        try {
            String resp = response.readEntity(String.class);
            Metadata teiMet = new TEIDOMParser().parse(resp, context);
            for (String key : teiMet.names()) {
                metadata.add(key, teiMet.get(key));
                String val = teiMet.get(key);
                if(key=="Abstract" || key=="Authors" || key=="Title" || key=="Keywords"){
                    resultMap.put(key,teiMet.get(key));
                } //Keyword Authors Title
            }
        } catch (Exception e) {
            LOG.warn("Couldn't read response", e);
        }
        return resultMap ;
    }

    private static String readRestUrl() throws IOException {
        return "http://localhost:8070/api";
    }

    protected static boolean canRun() {
        Response response = null;

        try {
            response = WebClient.create(readRestUrl() + GROBID_ISALIVE_PATH)
                    .accept(MediaType.TEXT_HTML).get();
            String resp = response.readEntity(String.class);
            return resp != null && !resp.equals("") && resp.startsWith("<h4>");
        } catch (Exception e) {
            //swallow...can't run
            return false;
        }
    }
}