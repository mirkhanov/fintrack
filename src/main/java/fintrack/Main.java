package fintrack;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Entry point. The placeholder window is replaced by ui.MainFrame in feature/ui. */
public class Main {

    public static void main(String[] args) {
        // Theme: colors, corner radius etc. are tuned in src/main/resources/themes/FlatLaf.properties
        FlatLaf.registerCustomDefaultsSource("themes");
        FlatLightLaf.setup(); // FlatDarkLaf.setup() for dark mode

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("FinTrack");
            frame.add(new JLabel("FinTrack — work in progress", SwingConstants.CENTER));
            frame.setSize(800, 500);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setVisible(true);
        });
    }
}
