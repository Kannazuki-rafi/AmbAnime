package animelist;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

// Program utama untuk menjalankan aplikasi GUI AMBANIME
// Class ini dipakai sebagai pintu masuk awal saat aplikasi dibuka
public class Main {
    public static void main(String[] args) {
        // Jalankan GUI di thread khusus Swing biar tampilannya aman dan lancar
        SwingUtilities.invokeLater(() -> {
            try {
                // Pakai tema Nimbus biar tampilan Swing terlihat lebih modern
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ignored) {
                // Fallback to default LookAndFeel
            }

            AnimeListFrame frame = new AnimeListFrame();
            frame.setVisible(true);
        });
    }
}
