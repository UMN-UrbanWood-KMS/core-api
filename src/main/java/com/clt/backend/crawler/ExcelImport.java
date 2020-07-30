/*
 *    class: ExcelImport
 * modified: 09-April-2018
 *  purpose: Reads in user-supplied link data from the excel file specified in 
 *           the argument list to the constructor.
 */

package com.clt.backend.crawler;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.util.Iterator;

//import java.util.HashMap;

public class ExcelImport {

    private String linkURL;
    private String linkTitle;
    private String category;
    private String authors;
    private String summary;
    private String keywords;
    private String resourceType;
    private String year;
    
    Iterator<Row> iterator;
    FileInputStream excelFile;
    CrawlerErrorLogger ErrorLog;
    
    public ExcelImport(String ImportPath,  CrawlerErrorLogger errLog) {
        this.ErrorLog = errLog;
        
        try {
            excelFile = new FileInputStream(new File(ImportPath));
            Workbook workbook = new XSSFWorkbook(excelFile);
            Sheet datatypeSheet = workbook.getSheetAt(0);
            iterator = datatypeSheet.iterator();
            iterator.next();//Skip the first rows of headers
        } catch (FileNotFoundException e) {
            ErrorLog.WriteErrMsg(e, ImportPath, 0, 
                    "File Not Found Exception raised in Excel file import.", 
                    e.getMessage(), true);
        } catch (IOException e) {
            ErrorLog.WriteErrMsg(e, ImportPath, 0, 
                    "File I/O Exception raised in Excel file import.", 
                    e.getMessage(), true);
        }
    } // ExcelImport constructor
    
    
    public void finish() { 
        try {
            excelFile.close();
        } catch (IOException e) {
            ErrorLog.WriteErrMsg(e, " ", 0, 
                    "File Exception raised while closing excel import file", 
                    e.getMessage(), true);
        }
    } // finish
    
    
    /*
     * modified: 09-April-2018
     *  returns: true upon success
     *    false: EOF or Error condition
     */
    public boolean next() {
        double yy;
        try {
            if (iterator.hasNext()) {
                Row currentRow = iterator.next();
                Iterator<Cell> cellIterator = currentRow.iterator();
            
                Cell currentCell = cellIterator.next();
                this.linkURL = currentCell.getStringCellValue();

                //Skip processing an empty row, whether at the end of the file or in the middle.
                if (!this.linkURL.isEmpty()){
                    currentCell = cellIterator.next();
                    this.linkTitle = currentCell.getStringCellValue();
                    System.out.println(this.linkTitle);
                
                    currentCell = cellIterator.next();
                    this.category = currentCell.getStringCellValue();
                
                    currentCell = cellIterator.next();
                    this.resourceType = currentCell.getStringCellValue();
                
                    currentCell = cellIterator.next();
                    this.authors = currentCell.getStringCellValue();
                
                    currentCell = cellIterator.next();
                    this.year = Double.toString(currentCell.getNumericCellValue());
                    if (this.year.length() >= 6)
                        this.year = year.substring(0,4);
                
                    currentCell = cellIterator.next();
                    this.summary = currentCell.getStringCellValue();
                
                    currentCell = cellIterator.next();
                    this.keywords = currentCell.getStringCellValue();
                }
            } else {
                return false; // no more data left to read
            }
        } catch (Exception E) {
            System.out.println("Excel Format Error: Record was not added!");
            //E.printStackTrace();
            return false;
        }
        return true; 
    } 
    
     public String getLinkURL() {
        return linkURL;
    }

    public void setLinkURL(String linkURL) {
        this.linkURL = linkURL;
    }

    public String getLinkTitle() {
        return linkTitle;
    }

    public void setLinkTitle(String linkTitle) {
        this.linkTitle = linkTitle;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        category = category;
    }

    public String getAuthors() {
        return authors;
    }

    public void setAuthors(String authors) {
        this.authors = authors;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getKeywords() {
        return keywords;
    }

    public void setKeywords(String keywords) {
        this.keywords = keywords;
    }
    
    public String getYear() {
        return year;
    }

    
    public void setYear(String year) {
        this.year = year;
    }
    
    
    public String getResourceType() {
        return resourceType;
    }

    
    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    } 
    
    
    public void printRow() {
        String shortSummary;
        if (summary.length() > 40)
            shortSummary = summary.substring(0,40)+"...";
        else 
            shortSummary = summary;
        
        System.out.print("----------------------------------------------------------------\r\n");
        System.out.print("| Title: "+linkTitle+"\r\n");
        System.out.print("| URL: "+linkURL+"\r\n");
        System.out.print("| Keywords: "+ keywords +"  Category: "+category +"\r\n");
        System.out.print("| Year: "+ year + " Resource Type:"+ resourceType+"\r\n");
        System.out.print("| Authors: "+authors+"\r\n");
        System.out.print("| Summary:"+shortSummary+"\r\n");
        System.out.print("----------------------------------------------------------------\r\n");
    } // printRow
    
    public void printRow(PrintWriter excelLog) {
        String shortSummary;
        if (summary.length() > 40)
            shortSummary = summary.substring(0,40)+"...";
        else 
            shortSummary = summary;
        
        try {
            excelLog.print("----------------------------------------------------------------\r\n");
            excelLog.print("| Record content loaded from file:\r\n");
            excelLog.print("| Title: "+linkTitle+"\r\n");
            excelLog.print("| URL: "+linkURL+"\r\n");
            excelLog.print("| Keywords: "+ keywords +"  Category: "+category +"\r\n");
            excelLog.print("| Year: "+ year + " Resource Type:"+ resourceType+"\r\n");
            excelLog.print("| Authors: "+authors+"\r\n");
            excelLog.print("| Summary:"+shortSummary+"\r\n");
            excelLog.print("| \r\n");
        } catch (Exception e) {
             System.out.print("ExcelImport::PrintRow IO Exception thrown continuing...\r\n");
        }
    } // printRow
    
} //ExcelImport