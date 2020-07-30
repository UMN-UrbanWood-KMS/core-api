/*
 *    Class: SpiderSQLConnect
 *   Author: Ed Thomas
 * Modified: 28-December-2017
 *  Purpose:
 *
 *
 */

package com.clt.backend.crawler;

import org.springframework.beans.factory.annotation.Value;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;


public class SpiderSQLConnect
{

    @Value("${spring.datasource.url}")
    //private static String URL = "jdbc:mysql://localhost:3306/mini_clt_schema";
    public static final String URL = "jdbc:mysql://cfans-oaespino-urbanwood.cafqkrtnkxou.us-west-2.rds.amazonaws.com/cfans_oaespino_urbanwood";

    @Value("${spring.datasource.user}")
    //private static String USER="mini";
    public static final String USER = "cfansoaespinourbanwood";

    @Value("${spring.datasource.password}")
    //private static String PASSWORD="mini";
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
    public SpiderSQLConnect() {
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
	    connection = DriverManager.getConnection(URL, USER, PASSWORD);
	} catch (SQLException e) {
            System.out.println("ERROR: Unable to Connect to Database."); 
	    System.out.println("Exception: " + e.getMessage());
        }
	return connection;
    } //dbConnect


    /*
     *   method: dbConnect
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
