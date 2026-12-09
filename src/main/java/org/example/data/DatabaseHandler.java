package org.example.data;
import java.sql.*;
public class DatabaseHandler {
    static Connection conn = null;
   static private String user;
    static private String pwd;
    static private String serverUrl;

    public DatabaseHandler(String user, String pwd, String serverUrl) {
        this.user = user;
        this.pwd = pwd;
        this.serverUrl = serverUrl;
    }

    static public void executeQuery(String queryStr) throws SQLException
    {
        try {
            // open a connection
            conn = DriverManager.getConnection(serverUrl, user, pwd);
            System.out.println("Connected!");
            // execute a query
            Query(queryStr);
        } finally {
            if (conn != null) conn.close();
            System.out.println("Connection closed.");
        }
    }
    private static void Query(String queryStr)
            throws SQLException {
        try (Statement statement = conn.createStatement()) {
            // execute the query
            ResultSet rs = statement.executeQuery(queryStr);
            // get the attribute names
            ResultSetMetaData metaData = rs.getMetaData();
            int colCount = metaData.getColumnCount();
            for (int c = 1; c <= colCount; c++) {
                System.out.printf("%-12s", metaData.getColumnName(c));
            }
            System.out.printf("\n");

            // for each tuple, get the attribute values
            while (rs.next()) {
                int bno = rs.getInt(1);
                String name = rs.getString(2);
                Date dob = rs.getDate(3);
                String isbn = rs.getString(4);
                // NB! In a "real" application this data (each tupel) would be converted into an object
                System.out.printf("%-12s%-12s%-12s%-12s\n", bno, name, dob, isbn);
            }
        } // at this point, the statement will automatically be closed (try-with-resources)
    }

    public void exec(String query) {
        
    }
}
