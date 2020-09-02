/*
 *    Class: SpiderSQLConnect
 *   Author: Ed Thomas
 * Modified: 28-December-2017
 *  Purpose:
 *
 *
 */

package com.clt.backend.crawler;
//package umn.edu.urbandb.crawler;

import org.springframework.beans.factory.annotation.Value;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;


public class mysqlConnect
{

    @Value("${spring.datasource.url}")
    //public static final String URL = "jdbc:mysql://cfans-oaespino-urbanwood.cafqkrtnkxou.us-west-2.rds.amazonaws.com/cfans_oaespino_urbanwood";
    private static final String URL = "jdbc:mysql://mysql-prod3.oit.umn.edu/cfans_oaespino_urbanwood?useLegacyDatetimeCode=false&serverTimezone=America/Chicago";

    @Value("${spring.datasource.user}")
    //private static String USER = "SpiderRoot";
    public static final String USER = "cfansoaespinourbanwood";

    @Value("${spring.datasource.password}")
    public static final String PASSWORD = "2sMh$x7gyx";

    @Value("${spring.datasource.driverClassName}")
    public static String DRIVER_CLASS = "com.mysql.jdbc.Driver";


    Connection connection;

    /*
     *   method: SpiderSQLConnect
     * modified: 15-January-2015
     *  purpose: Simple constructor that creates the class and sets the
     *           connection variable to null.
     */
    public mysqlConnect() {
	connection = null;
    } // SpiderSQLConnect constructor


    /*
     *   method: dbConnect
     *   author: Ed Thomas
     * modified: 15-January-2015
     *  purpose: Creates and returns a connection to the MySql CLT_KBdatabase
     *
     */
    public Connection dbConnect() {
	try {
            Class.forName(DRIVER_CLASS);
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
	try {
	    this.connection = DriverManager.getConnection(URL, USER, PASSWORD);
	} catch (SQLException e) {
            System.out.println("ERROR: Unable to Connect to Database."); 
	    System.out.println("Exception: " + e.getMessage());
        }
	return this.connection;
    } //dbConnect


    public Connection getConnection() {
        return this.connection;
    }

    /*
     *   method: dbClose
     *   author: Ed Thomas
     * modified: 15-January-2015
     *  purpose: Closes the connection to the MySql Spider database
     *
     */
    public void dbClose() {
	try {
	    connection.close();
	} catch (SQLException e) {
            System.out.println("ERROR: Unable to close database connection.");
	    System.out.println("Exception: " + e.getMessage());
        }	
    } // dbClose

} // SpiderSQLConnect class
