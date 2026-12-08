package fshesa;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Transparency;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

/**
 * JPanel-i ku vizatohet loja dhe ku rreh "zemra" e saj: game loop-i.
 *
 * Double buffering: vizatojmë çdo frame në një imazh të fshehur (back buffer)
 * dhe e shfaqim vetëm kur është gati – kështu ekrani nuk dridhet (pa flicker).
 */
public class GamePanel extends JPanel implements Runnable {

    private static final int FPS = 60;

    private final Game game;
    private final Input input;
    private BufferedImage front, back;
    private final Object bufferLock = new Object();
    private Thread loop;
    private volatile boolean running;

    public GamePanel() {
        setPreferredSize(new Dimension(Game.W, Game.H));
        setBackground(Color.BLACK);
        setDoubleBuffered(true);
        setFocusable(true);

        input = new Input();
        addKeyListener(input);

        Sprites.init();
        Sound sound = new Sound();
        sound.initAsync();
        game = new Game(input, sound);

        front = createBuffer();
        back = createBuffer();
    }

    private static BufferedImage createBuffer() {
        if (GraphicsEnvironment.isHeadless()) {
            return new BufferedImage(Game.W, Game.H, BufferedImage.TYPE_INT_RGB);
        }
        GraphicsConfiguration gc = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDefaultConfiguration();
        return gc.createCompatibleImage(Game.W, Game.H, Transparency.OPAQUE);
    }

    public void start() {
        running = true;
        loop = new Thread(this, "GameLoop");
        loop.start();
        requestFocusInWindow();
    }

    /** Game loop: një cikël i pafund, 60 herë në sekondë. */
    @Override
    public void run() {
        final double NS = 1_000_000_000.0 / FPS;   // ≈16.7 ms për frame
        long last = System.nanoTime();
        double delta = 0;
        while (running) {
            long now = System.nanoTime();
            delta += (now - last) / NS;
            last = now;
            boolean updated = false;
            int safety = 0;
            // delta siguron që logjika të ecë me të njëjtën shpejtësi edhe në kompjuterë të ngadaltë
            while (delta >= 1 && safety++ < 5) {
                game.update();       // 1) logjika
                delta--;
                updated = true;
            }
            if (delta > 5) delta = 0; // nëse kompjuteri ngeci shumë, mos "kap" frame pafundësisht
            if (updated) {
                renderFrame();       // 2) vizatimi në back buffer
                repaint();           // → paintComponent()
                Toolkit.getDefaultToolkit().sync();
            }
            try {
                Thread.sleep(2);     // 3) CPU merr frymë
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void renderFrame() {
        Graphics2D g = back.createGraphics();
        try {
            game.render(g);
        } finally {
            g.dispose();
        }
        synchronized (bufferLock) {
            BufferedImage t = front;
            front = back;
            back = t;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        // Shkallëzim që ruan raportin 16:9 (shirita të zinj nëse duhet)
        double scale = Math.min(getWidth() / (double) Game.W, getHeight() / (double) Game.H);
        int w = (int) (Game.W * scale), h = (int) (Game.H * scale);
        int x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        synchronized (bufferLock) {
            g2.drawImage(front, x, y, w, h, null);
        }
    }
}
