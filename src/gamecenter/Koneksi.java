package gamecenter;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.swing.JOptionPane;

public class Koneksi {
    private static Connection mysqlconfig;
    
    public static Connection configDB() throws SQLException {
        try {
            // Port 3308 sesuai konfigurasi XAMPP lu
            String url = "jdbc:mysql://localhost:3308/db_warnet"; 
            String user = "root"; 
            String pass = ""; // Default XAMPP kosong
            
            DriverManager.registerDriver(new com.mysql.cj.jdbc.Driver());
            mysqlconfig = DriverManager.getConnection(url, user, pass);            
        } catch (Exception e) {
            System.err.println("Koneksi gagal: " + e.getMessage());
            JOptionPane.showMessageDialog(null, "Koneksi Database Gagal: " + e.getMessage());
        }
        return mysqlconfig;
    }
}