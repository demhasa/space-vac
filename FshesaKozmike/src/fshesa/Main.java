package fshesa;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * FSHESA KOZMIKE – Space Vacuum Cleaner
 * Një lojë 2D në Java (Swing + Java 2D), pa biblioteka të jashtme.
 *
 * Autori: Agim Demhasaj – Kolegji AAB
 *
 * Kompilimi dhe ekzekutimi:
 *     javac -d out src/fshesa/*.java
 *     java -cp out fshesa.Main
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Fshesa Kozmike – Space Vacuum Cleaner  ·  Agim Demhasaj");
            GamePanel panel = new GamePanel();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);   // në qendër të ekranit
            frame.setResizable(true);
            frame.setVisible(true);
            panel.start();
        });
    }
}
