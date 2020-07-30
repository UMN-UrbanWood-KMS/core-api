package com.clt.backend.crawler;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;

public class DummyClass {

    private static final String FILE_NAME = "src/main/java/com/clt/crawler/sampleExcel.xlsx";

    public static void main(String[] args) {

        try {
            //HashMap to store the column Names
            HashMap<Integer, String> columnNames = new HashMap<>();
            columnNames.put(0,"linkURL");
            columnNames.put(1, "linkTitle");
            columnNames.put(2, "category");
            columnNames.put(3, "authors");
            columnNames.put(4, "summary");
            columnNames.put(5, "keywords");


            FileInputStream excelFile = new FileInputStream(new File(FILE_NAME));
            Workbook workbook = new XSSFWorkbook(excelFile);
            Sheet datatypeSheet = workbook.getSheetAt(0);
            Iterator<Row> iterator = datatypeSheet.iterator();

            //Skip the first rows of headers
            iterator.next();

            while (iterator.hasNext()) {

                Row currentRow = iterator.next();
                Iterator<Cell> cellIterator = currentRow.iterator();

                //Map to store a particular row.
                HashMap<String, String> rowValues = new HashMap<>();
                int count = 0; //to keep track of the column number.

                while (cellIterator.hasNext()) {
                    Cell currentCell = cellIterator.next();
                    rowValues.put(columnNames.get(count++), currentCell.getStringCellValue());
                }

                CrawlExcel excelRow = new CrawlExcel(rowValues);

                // you can now call the processURL methhod with the excellRow object;

            }
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

    }
}