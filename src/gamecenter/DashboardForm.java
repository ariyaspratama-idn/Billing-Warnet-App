package gamecenter;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.Timer;

/**
 *
 * @author Admin
 */
public class DashboardForm extends javax.swing.JFrame {

    private String username;
    private int sisaDetik;
    private Timer timer;
    private Timer pollingTimer;

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(DashboardForm.class.getName());

/**
     * Creates new form DashboardForm
     */
    public DashboardForm() {
        setUndecorated(true); // 1. BUANG hiasan border & tombol silang (X) bawaan Windows
        initComponents();
        
        // KITA SET UKURAN LEBIH BESAR DI SINI (Lebar: 450, Tinggi: 300)
        this.setSize(450, 300); 
        
        posisikanKananAtas(); // 2. Lempar posisi widget ke pojok kanan atas layar
        setAlwaysOnTop(true); // 3. Paksa selalu melayang di atas game/aplikasi lain
        aksiLogout();
    }

// Constructor khusus untuk menerima data dari LoginForm
    public DashboardForm(String username, int waktuSisaMenit) {
        setUndecorated(true); 
        initComponents();
        this.username = username;
        this.sisaDetik = waktuSisaMenit * 60; 
        
        lblUsername.setText("User: " + username);
        this.setSize(450, 300); 
        
        // --- LOGIKA BARU: SEMBUNYIKAN TOMBOL LOGOUT UNTUK USER BIASA ---
        if (!username.equalsIgnoreCase("admin")) {
            btnLogout.setVisible(false); // Tombol logout hilang total dari layar bocil!
        }
        
        posisikanKananAtas(); 
        setAlwaysOnTop(true); 
        
        aksiLogout(); 
        mulaiTimer(); 
        
        mulaiPollingDatabase();
    }

    // METHOD BARU: Menghitung resolusi layar & memaksa biling nempel di pojok kanan atas
    private void posisikanKananAtas() {
        java.awt.GraphicsEnvironment ge = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment();
        java.awt.Rectangle bounds = ge.getMaximumWindowBounds(); // Mendeteksi batas layar bersih (dikurangi taskbar)
        
        int x = bounds.width - this.getWidth() - 10; // Kasih jarak tipis 10 pixel dari kanan
        int y = bounds.y + 10; // Kasih jarak tipis 10 pixel dari atas
        
        this.setLocation(x, y);
    }


    // 1. METHOD BARU: Untuk sinkronisasi sisa waktu ke database MySQL
    private void simpanWaktuKeDatabase() {
        try {
            // Konversi sisa detik kembali ke menit (dibulatkan ke atas)
            int menitSisa = (int) Math.ceil((double) sisaDetik / 60); 
            
            // Query SQL untuk mengupdate sisa waktu berdasarkan username yang sedang login
            String sql = "UPDATE users SET waktu_sisa='" + menitSisa + "' WHERE username='" + this.username + "'";
            
            java.sql.Connection conn = (java.sql.Connection)Koneksi.configDB();
            java.sql.Statement stm = conn.createStatement();
            stm.executeUpdate(sql);
            
        } catch (Exception e) {
            System.out.println("Gagal sinkronisasi waktu ke database: " + e.getMessage());
        }
    }

private void aksiLogout() {
        btnLogout.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent evt) {
                if (timer != null) {
                    timer.stop();
                }
                // MATIKAN POLLING JUGA
                if (pollingTimer != null) {
                    pollingTimer.stop();
                }
                
                simpanWaktuKeDatabase(); 
                
                new LoginForm().setVisible(true); 
                dispose(); 
            }
        });
    }

    private void mulaiPollingDatabase() {
        // Polling berjalan setiap 5000ms (5 detik) sekali
        pollingTimer = new Timer(5000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    String sql = "SELECT waktu_sisa FROM users WHERE username='" + username + "'";
                    java.sql.Connection conn = (java.sql.Connection)Koneksi.configDB();
                    java.sql.Statement stm = conn.createStatement();
                    java.sql.ResultSet res = stm.executeQuery(sql);
                    
                    if (res.next()) {
                        int waktuSisaDiDatabase = res.getInt("waktu_sisa");
                        int sisaMenitLayar = (int) Math.ceil((double) sisaDetik / 60);
                        
                        // Scenario 1: Admin menambahkan waktu di database
                        if (waktuSisaDiDatabase > sisaMenitLayar) {
                            sisaDetik = waktuSisaDiDatabase * 60; // Update waktu di layar client secara real-time!
                            System.out.println("Waktu berhasil ditambah oleh Admin!");
                        }
                        
                        // Scenario 2: Admin melakukan Force Logout (set waktu ke 0)
                        if (waktuSisaDiDatabase <= 0) {
                            pollingTimer.stop();
                            timer.stop();
                            javax.swing.JOptionPane.showMessageDialog(null, "Durasi sewa telah dihentikan oleh Operator!");
                            new LoginForm().setVisible(true);
                            dispose();
                        }
                    }
                } catch (Exception ex) {
                    System.out.println("Gagal sinkronisasi data dari database: " + ex.getMessage());
                }
            }
        });
        pollingTimer.start();
    }
    
    // 3. METHOD TIMER YANG DI-UPDATE: Ditambah auto-save tiap 60 detik & saat habis
    private void mulaiTimer() {
        timer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (sisaDetik > 0) {
                    sisaDetik--;
                    
                    int jam = sisaDetik / 3600;
                    int menit = (sisaDetik % 3600) / 60;
                    int detik = sisaDetik % 60;
                    
                    String waktuFormat = String.format("%02d:%02d:%02d", jam, menit, detik);
                    lblTimer.setText(waktuFormat);
                    
                    // Tiap kelipatan 60 detik (1 menit), otomatis simpan ke DB
                    // Biar kalau PC mati lampu, sisa billing user gak hangus banyak
                    if (sisaDetik % 60 == 0) {
                        simpanWaktuKeDatabase();
                    }
                    
                } else {
                    timer.stop();
                    
                    // Waktu habis, set sisa waktu di database jadi 0
                    sisaDetik = 0;
                    simpanWaktuKeDatabase();
                    
                    javax.swing.JOptionPane.showMessageDialog(null, "Waktu billing Anda telah habis! PC otomatis terkunci.");
                    new LoginForm().setVisible(true);
                    dispose();
                }
            }
        });
        timer.start();
    }
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblUsername = new javax.swing.JLabel();
        lblTimer = new javax.swing.JLabel();
        btnLogout = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setBackground(new java.awt.Color(24, 24, 24));

        lblUsername.setForeground(new java.awt.Color(255, 255, 255));
        lblUsername.setText("User: admin");

        lblTimer.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        lblTimer.setForeground(new java.awt.Color(102, 255, 102));
        lblTimer.setText("02:00:00");

        btnLogout.setText("LOGOUT");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap(130, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(lblUsername)
                        .addGap(174, 174, 174))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(lblTimer)
                        .addGap(126, 126, 126))))
            .addGroup(layout.createSequentialGroup()
                .addGap(160, 160, 160)
                .addComponent(btnLogout)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblUsername)
                .addGap(18, 18, 18)
                .addComponent(lblTimer)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 183, Short.MAX_VALUE)
                .addComponent(btnLogout)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new DashboardForm().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnLogout;
    private javax.swing.JLabel lblTimer;
    private javax.swing.JLabel lblUsername;
    // End of variables declaration//GEN-END:variables
}
