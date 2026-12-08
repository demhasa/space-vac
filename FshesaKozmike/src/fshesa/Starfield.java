package fshesa;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/** Yjet në sfond me efekt paralaksi: shtresat e largëta lëvizin më ngadalë. */
public class Starfield {

    private static final int LAYERS = 3;
    private static final int PER_LAYER = 140;
    private static final double[] FACTOR = {0.08, 0.22, 0.45};
    private static final double[] SIZE = {1.0, 1.6, 2.4};

    private final double[][] sx = new double[LAYERS][PER_LAYER];
    private final double[][] sy = new double[LAYERS][PER_LAYER];
    private final int[][] tw = new int[LAYERS][PER_LAYER];
    private final Color[][] col = new Color[LAYERS][PER_LAYER];

    public Starfield() {
        Random r = new Random(3);
        Color[] palette = {new Color(255, 255, 255), new Color(190, 220, 255), new Color(255, 230, 200), new Color(170, 200, 255)};
        for (int l = 0; l < LAYERS; l++) {
            for (int i = 0; i < PER_LAYER; i++) {
                sx[l][i] = r.nextDouble() * Game.W;
                sy[l][i] = r.nextDouble() * Game.H;
                tw[l][i] = r.nextInt(1000);
                col[l][i] = palette[r.nextInt(palette.length)];
            }
        }
    }

    public void render(Graphics2D g, double camX, double camY, long tick) {
        for (int l = 0; l < LAYERS; l++) {
            double ox = camX * FACTOR[l], oy = camY * FACTOR[l];
            for (int i = 0; i < PER_LAYER; i++) {
                double x = ((sx[l][i] - ox) % Game.W + Game.W) % Game.W;
                double y = ((sy[l][i] - oy) % Game.H + Game.H) % Game.H;
                double twinkle = 0.6 + 0.4 * Math.sin((tick + tw[l][i]) * 0.05);
                Color c = col[l][i];
                int a = (int) (Math.min(255, 110 + l * 60) * twinkle);
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), a));
                double s = SIZE[l];
                g.fillRect((int) x, (int) y, (int) Math.ceil(s), (int) Math.ceil(s));
            }
        }
    }
}
