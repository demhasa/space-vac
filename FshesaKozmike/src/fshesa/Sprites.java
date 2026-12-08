package fshesa;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Të gjitha imazhet e lojës gjenerohen me kod (Graphics2D) një herë në fillim
 * dhe ruhen si BufferedImage. Kështu loja nuk ka nevojë për skedarë të jashtëm.
 *
 * Flaka e motorit është një "sprite sheet": 4 korniza në një imazh të vetëm,
 * të prera me getSubimage(x, 0, w, h).
 */
public final class Sprites {

    // Paleta e ngjyrave (si në prezantim: cian = anija, portokalli = rrezik)
    public static final Color CYAN = new Color(0x3DE0FF);
    public static final Color ORANGE = new Color(0xFF8A3D);
    public static final Color GREEN = new Color(0x4CFF9A);
    public static final Color YELLOW = new Color(0xFFD23D);
    public static final Color PURPLE = new Color(0xB04CFF);
    public static final Color RED = new Color(0xFF4D5E);
    public static final Color WHITE = new Color(0xEAF6FF);
    public static final Color DIM = new Color(0x7A8BA8);
    public static final Color PANEL = new Color(8, 14, 32, 200);

    public static final int FLAME_W = 34, FLAME_H = 22, FLAME_FRAMES = 4;

    public static BufferedImage ship;
    public static BufferedImage flameSheet;
    public static final BufferedImage[] flame = new BufferedImage[FLAME_FRAMES];
    public static final BufferedImage[] trash = new BufferedImage[SpaceTrash.Kind.values().length];
    public static final BufferedImage[] asteroids = new BufferedImage[6];
    public static BufferedImage satellite;
    public static BufferedImage earth;
    public static BufferedImage clouds;
    public static BufferedImage background;

    private Sprites() { }

    public static void init() {
        ship = makeShip();
        flameSheet = makeFlameSheet();
        for (int i = 0; i < FLAME_FRAMES; i++) {
            flame[i] = flameSheet.getSubimage(i * FLAME_W, 0, FLAME_W, FLAME_H);
        }
        for (SpaceTrash.Kind k : SpaceTrash.Kind.values()) {
            trash[k.ordinal()] = makeTrash(k);
        }
        for (int i = 0; i < asteroids.length; i++) {
            asteroids[i] = makeAsteroid(new Random(100 + i));
        }
        satellite = makeSatellite();
        earth = makeEarth();
        clouds = makeClouds();
        background = makeBackground();
    }

    private static BufferedImage img(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    private static Graphics2D gfx(BufferedImage im) {
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    // ------------------------------------------------------------------
    //  Anija-fshesë (drejtuar djathtas; qendra në 40,26)
    // ------------------------------------------------------------------
    private static BufferedImage makeShip() {
        BufferedImage im = img(80, 52);
        Graphics2D g = gfx(im);

        // krahët
        Color fin = new Color(0xC9D6E8);
        Path2D top = new Path2D.Double();
        top.moveTo(16, 17); top.lineTo(30, 14); top.lineTo(16, 3); top.lineTo(9, 5); top.closePath();
        Path2D bot = new Path2D.Double();
        bot.moveTo(16, 35); bot.lineTo(30, 38); bot.lineTo(16, 49); bot.lineTo(9, 47); bot.closePath();
        g.setPaint(new GradientPaint(0, 3, fin, 0, 17, new Color(0x6F7F99)));
        g.fill(top);
        g.setPaint(new GradientPaint(0, 35, new Color(0x6F7F99), 0, 49, fin));
        g.fill(bot);
        g.setColor(ORANGE);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(11, 6, 15, 4);
        g.drawLine(11, 46, 15, 48);

        // motori prapa
        g.setColor(new Color(0x4A556B));
        g.fill(new RoundRectangle2D.Double(5, 18, 13, 16, 4, 4));
        g.setColor(new Color(0x232A38));
        g.fill(new RoundRectangle2D.Double(3, 21, 5, 10, 2, 2));

        // trupi
        Path2D hull = new Path2D.Double();
        hull.moveTo(14, 16);
        hull.curveTo(26, 11, 40, 9, 50, 15);
        hull.lineTo(55, 20);
        hull.lineTo(55, 32);
        hull.lineTo(50, 37);
        hull.curveTo(40, 43, 26, 41, 14, 36);
        hull.curveTo(10, 32, 10, 20, 14, 16);
        hull.closePath();
        g.setPaint(new GradientPaint(0, 10, new Color(0xA8F4FF), 0, 42, new Color(0x167BA8)));
        g.fill(hull);
        g.setColor(new Color(0x0A3550));
        g.setStroke(new BasicStroke(1.6f));
        g.draw(hull);
        // vija dekorative
        g.setColor(new Color(255, 255, 255, 150));
        g.setStroke(new BasicStroke(1.4f));
        g.drawLine(18, 26, 30, 26);
        g.setColor(new Color(0x0A3550));
        g.drawLine(22, 33, 44, 33);

        // kabina
        g.setColor(new Color(0x0B1D33));
        g.fill(new Ellipse2D.Double(33, 18, 15, 11));
        g.setColor(new Color(120, 230, 255, 200));
        g.fill(new Ellipse2D.Double(36, 19.5, 6, 3.5));

        // gryka e thithjes (funnel)
        Path2D funnel = new Path2D.Double();
        funnel.moveTo(53, 19);
        funnel.lineTo(71, 8);
        funnel.lineTo(77, 8);
        funnel.lineTo(77, 44);
        funnel.lineTo(71, 44);
        funnel.lineTo(53, 33);
        funnel.closePath();
        g.setPaint(new GradientPaint(0, 8, new Color(0xB4C0D6), 0, 44, new Color(0x3B4660)));
        g.fill(funnel);
        g.setColor(new Color(0x1B2233));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(funnel);
        g.setColor(new Color(0x0C0F18));
        g.fill(new Ellipse2D.Double(70, 10, 8, 32));
        g.setColor(CYAN);
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new Ellipse2D.Double(70, 10, 8, 32));
        g.dispose();
        return im;
    }

    // ------------------------------------------------------------------
    //  Sprite sheet: 4 korniza të flakës në një imazh
    // ------------------------------------------------------------------
    private static BufferedImage makeFlameSheet() {
        BufferedImage im = img(FLAME_W * FLAME_FRAMES, FLAME_H);
        Graphics2D g = gfx(im);
        int[] lengths = {20, 28, 23, 32};
        int[] widths = {14, 18, 16, 19};
        for (int i = 0; i < FLAME_FRAMES; i++) {
            int ox = i * FLAME_W;
            double right = ox + FLAME_W;
            double cy = FLAME_H / 2.0;
            double len = lengths[i], w = widths[i];
            Path2D outer = new Path2D.Double();
            outer.moveTo(right, cy - w / 2);
            outer.quadTo(right - len * 0.6, cy - w / 2, right - len, cy);
            outer.quadTo(right - len * 0.6, cy + w / 2, right, cy + w / 2);
            outer.closePath();
            g.setPaint(new GradientPaint((float) right, 0, new Color(255, 200, 80, 240),
                    (float) (right - len), 0, new Color(255, 80, 30, 0)));
            g.fill(outer);
            Path2D inner = new Path2D.Double();
            double l2 = len * 0.55, w2 = w * 0.5;
            inner.moveTo(right, cy - w2 / 2);
            inner.quadTo(right - l2 * 0.6, cy - w2 / 2, right - l2, cy);
            inner.quadTo(right - l2 * 0.6, cy + w2 / 2, right, cy + w2 / 2);
            inner.closePath();
            g.setPaint(new GradientPaint((float) right, 0, new Color(255, 255, 255, 255),
                    (float) (right - l2), 0, new Color(140, 240, 255, 0)));
            g.fill(inner);
        }
        g.dispose();
        return im;
    }

    // ------------------------------------------------------------------
    //  Mbeturinat
    // ------------------------------------------------------------------
    private static BufferedImage makeTrash(SpaceTrash.Kind k) {
        int s = (int) (k.radius * 2 + 10);
        BufferedImage im = img(s, s);
        Graphics2D g = gfx(im);
        double c = s / 2.0, r = k.radius;
        Color outline = new Color(0x1A1E28);
        g.setStroke(new BasicStroke(1.4f));
        switch (k) {
            case VIDA -> {
                // vidë: koka gjashtëkëndore + trupi me fileto
                g.setColor(new Color(0x9AA3B2));
                g.fill(new RoundRectangle2D.Double(c - 3, c - r * 0.2, 6, r * 1.2, 2, 2));
                g.setColor(new Color(0x5E6675));
                for (int i = 0; i < 4; i++) {
                    double yy = c + i * r * 0.27;
                    g.drawLine((int) (c - 3), (int) yy, (int) (c + 3), (int) (yy + 2));
                }
                Path2D hex = new Path2D.Double();
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI / 3 * i;
                    double px = c + Math.cos(a) * r * 0.55, py = c - r * 0.45 + Math.sin(a) * r * 0.4;
                    if (i == 0) hex.moveTo(px, py); else hex.lineTo(px, py);
                }
                hex.closePath();
                g.setPaint(new GradientPaint(0, (float) (c - r), new Color(0xD5DCE6), 0, (float) c, new Color(0x6C7586)));
                g.fill(hex);
                g.setColor(outline);
                g.draw(hex);
            }
            case PANEL -> {
                // copë paneli diellor e thyer
                Path2D p = new Path2D.Double();
                p.moveTo(c - r, c - r * 0.6);
                p.lineTo(c + r * 0.9, c - r * 0.7);
                p.lineTo(c + r * 0.5, c + r * 0.2);
                p.lineTo(c + r * 0.8, c + r * 0.65);
                p.lineTo(c - r * 0.9, c + r * 0.6);
                p.closePath();
                g.setPaint(new GradientPaint(0, (float) (c - r), new Color(0x3A6FE0), 0, (float) (c + r), new Color(0x142A6B)));
                g.fill(p);
                g.setClip(p);
                g.setColor(new Color(170, 200, 255, 120));
                for (double xx = c - r; xx < c + r; xx += r * 0.38) {
                    g.drawLine((int) xx, 0, (int) xx, s);
                }
                for (double yy = c - r; yy < c + r; yy += r * 0.38) {
                    g.drawLine(0, (int) yy, s, (int) yy);
                }
                g.setClip(null);
                g.setColor(new Color(0xB8C2D0));
                g.setStroke(new BasicStroke(2f));
                g.draw(p);
            }
            case RAKETE -> {
                // stad i vjetër rakete
                g.setPaint(new GradientPaint(0, (float) (c - r * 0.45), new Color(0xF2F4F8), 0, (float) (c + r * 0.45), new Color(0x8D96A6)));
                g.fill(new RoundRectangle2D.Double(c - r * 0.85, c - r * 0.42, r * 1.5, r * 0.84, 6, 6));
                g.setColor(ORANGE);
                g.fill(new java.awt.geom.Rectangle2D.Double(c - r * 0.2, c - r * 0.42, r * 0.22, r * 0.84));
                Path2D noz = new Path2D.Double();
                noz.moveTo(c + r * 0.65, c - r * 0.3);
                noz.lineTo(c + r, c - r * 0.5);
                noz.lineTo(c + r, c + r * 0.5);
                noz.lineTo(c + r * 0.65, c + r * 0.3);
                noz.closePath();
                g.setColor(new Color(0x4B5263));
                g.fill(noz);
                g.setColor(outline);
                g.draw(new RoundRectangle2D.Double(c - r * 0.85, c - r * 0.42, r * 1.5, r * 0.84, 6, 6));
                g.draw(noz);
            }
            case SATELIT -> {
                // satelit i vjetër, i prishur
                g.setPaint(new GradientPaint(0, (float) (c - r * 0.5), new Color(0xE0B24A), 0, (float) (c + r * 0.5), new Color(0x8A6420)));
                g.fill(new java.awt.geom.Rectangle2D.Double(c - r * 0.45, c - r * 0.45, r * 0.9, r * 0.9));
                g.setColor(new Color(0x2A4FA8));
                g.fill(new java.awt.geom.Rectangle2D.Double(c - r, c - r * 0.2, r * 0.5, r * 0.4));
                g.setColor(new Color(0xD0D6E0));
                g.setStroke(new BasicStroke(2f));
                g.draw(new java.awt.geom.Arc2D.Double(c - r * 0.1, c - r * 1.0, r * 0.9, r * 0.9, 200, 140, java.awt.geom.Arc2D.OPEN));
                g.drawLine((int) (c + r * 0.35), (int) (c - r * 0.45), (int) (c + r * 0.55), (int) (c - r * 0.7));
                g.setColor(outline);
                g.setStroke(new BasicStroke(1.4f));
                g.draw(new java.awt.geom.Rectangle2D.Double(c - r * 0.45, c - r * 0.45, r * 0.9, r * 0.9));
            }
            case REZERVUAR -> {
                // rezervuar karburanti
                g.setPaint(new RadialGradientPaint(new Point2D.Double(c - r * 0.3, c - r * 0.3), (float) (r * 1.2),
                        new float[]{0f, 1f}, new Color[]{new Color(0xF0F0F0), new Color(0x5C6678)}));
                g.fill(new Ellipse2D.Double(c - r * 0.8, c - r * 0.8, r * 1.6, r * 1.6));
                g.setColor(new Color(0x2E7D5B));
                g.setStroke(new BasicStroke(2.5f));
                g.draw(new java.awt.geom.Arc2D.Double(c - r * 0.8, c - r * 0.8, r * 1.6, r * 1.6, 160, 40, java.awt.geom.Arc2D.OPEN));
                g.setColor(outline);
                g.setStroke(new BasicStroke(1.4f));
                g.draw(new Ellipse2D.Double(c - r * 0.8, c - r * 0.8, r * 1.6, r * 1.6));
            }
        }
        g.dispose();
        return im;
    }

    // ------------------------------------------------------------------
    //  Asteroidët: poligon i parregullt me kratere
    // ------------------------------------------------------------------
    private static BufferedImage makeAsteroid(Random r) {
        int s = 128;
        BufferedImage im = img(s, s);
        Graphics2D g = gfx(im);
        double c = s / 2.0;
        Path2D p = new Path2D.Double();
        int pts = 14;
        for (int i = 0; i < pts; i++) {
            double a = Math.PI * 2 * i / pts;
            double rad = 50 + r.nextDouble() * 12;
            double px = c + Math.cos(a) * rad, py = c + Math.sin(a) * rad;
            if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        p.closePath();
        g.setPaint(new RadialGradientPaint(new Point2D.Double(c - 20, c - 20), 80f,
                new float[]{0f, 1f}, new Color[]{new Color(0x9C8A76), new Color(0x3E342C)}));
        g.fill(p);
        g.setClip(p);
        for (int i = 0; i < 7; i++) {
            double cr = 5 + r.nextDouble() * 12;
            double cx = c + (r.nextDouble() - 0.5) * 80, cy = c + (r.nextDouble() - 0.5) * 80;
            g.setColor(new Color(40, 32, 26, 150));
            g.fill(new Ellipse2D.Double(cx - cr, cy - cr, cr * 2, cr * 2));
            g.setColor(new Color(190, 170, 150, 90));
            g.setStroke(new BasicStroke(1.5f));
            g.draw(new java.awt.geom.Arc2D.Double(cx - cr, cy - cr, cr * 2, cr * 2, 200, 160, java.awt.geom.Arc2D.OPEN));
        }
        g.setClip(null);
        g.setColor(new Color(0x251E19));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(p);
        g.dispose();
        return im;
    }

    // ------------------------------------------------------------------
    //  Sateliti aktiv (që duhet mbrojtur)
    // ------------------------------------------------------------------
    private static BufferedImage makeSatellite() {
        BufferedImage im = img(100, 44);
        Graphics2D g = gfx(im);
        // panelet diellore
        for (int side = 0; side < 2; side++) {
            double px = side == 0 ? 3 : 63;
            g.setColor(new Color(0x9AA3B2));
            g.setStroke(new BasicStroke(2f));
            g.drawLine(side == 0 ? 37 : 63, 22, side == 0 ? 40 : 60, 22);
            g.setPaint(new GradientPaint(0, 13, new Color(0x4C84F0), 0, 31, new Color(0x1B3C94)));
            g.fill(new java.awt.geom.Rectangle2D.Double(px, 13, 34, 18));
            g.setColor(new Color(190, 215, 255, 140));
            g.setStroke(new BasicStroke(1f));
            for (int i = 1; i < 4; i++) {
                g.drawLine((int) (px + i * 8.5), 13, (int) (px + i * 8.5), 31);
            }
            g.drawLine((int) px, 22, (int) (px + 34), 22);
            g.setColor(new Color(0xC7D0DD));
            g.draw(new java.awt.geom.Rectangle2D.Double(px, 13, 34, 18));
        }
        // trupi me fletë ari
        g.setPaint(new GradientPaint(0, 10, new Color(0xF5CD62), 0, 34, new Color(0x9A6B1C)));
        g.fill(new RoundRectangle2D.Double(39, 10, 22, 24, 4, 4));
        g.setColor(new Color(255, 240, 190, 120));
        g.drawLine(42, 16, 58, 18);
        g.drawLine(42, 24, 58, 23);
        g.setColor(new Color(0x5A3E10));
        g.draw(new RoundRectangle2D.Double(39, 10, 22, 24, 4, 4));
        // antena / pjata
        g.setColor(WHITE);
        g.setStroke(new BasicStroke(2f));
        g.draw(new java.awt.geom.Arc2D.Double(43, 1, 14, 12, 180, 180, java.awt.geom.Arc2D.OPEN));
        g.drawLine(50, 7, 50, 10);
        g.setColor(GREEN);
        g.fill(new Ellipse2D.Double(48.5, 36, 3, 3));
        g.dispose();
        return im;
    }

    // ------------------------------------------------------------------
    //  Toka (rrezja 220, qendra 280,280)
    // ------------------------------------------------------------------
    private static BufferedImage makeEarth() {
        int s = 560;
        double c = s / 2.0, R = Game.EARTH_R;
        BufferedImage im = img(s, s);
        Graphics2D g = gfx(im);
        // atmosfera e jashtme
        g.setPaint(new RadialGradientPaint(new Point2D.Double(c, c), (float) c,
                new float[]{0f, (float) (R / c) - 0.01f, (float) (R / c) + 0.02f, (float) ((R + 30) / c), 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(111, 195, 255, 0), new Color(111, 195, 255, 150),
                        new Color(80, 160, 255, 30), new Color(0, 0, 0, 0)}));
        g.fill(new Ellipse2D.Double(0, 0, s, s));

        Ellipse2D planet = new Ellipse2D.Double(c - R, c - R, R * 2, R * 2);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(c - 60, c - 60), (float) (R * 1.4),
                new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(0x4A9BEA), new Color(0x17509F), new Color(0x0A2358)}));
        g.fill(planet);

        g.setClip(planet);
        Random r = new Random(42);
        Color[] land = {new Color(0x3F9C52), new Color(0x5BAE4A), new Color(0x2F7D45), new Color(0x8DAA4C)};
        for (int k = 0; k < 9; k++) {
            double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * R * 0.9;
            double cx = c + Math.cos(a) * d, cy = c + Math.sin(a) * d * 0.8;
            int blobs = 10 + r.nextInt(14);
            for (int i = 0; i < blobs; i++) {
                double bx = cx + r.nextGaussian() * 26, by = cy + r.nextGaussian() * 20;
                double bw = 16 + r.nextDouble() * 34, bh = 12 + r.nextDouble() * 26;
                g.setColor(land[r.nextInt(land.length)]);
                g.fill(new Ellipse2D.Double(bx - bw / 2, by - bh / 2, bw, bh));
            }
            // shkretëtirë
            if (r.nextBoolean()) {
                g.setColor(new Color(201, 162, 90, 170));
                g.fill(new Ellipse2D.Double(cx - 12, cy - 8, 24 + r.nextInt(16), 14));
            }
        }
        // akulli polar
        g.setColor(new Color(240, 248, 255, 230));
        g.fill(new Ellipse2D.Double(c - 120, c - R - 30, 240, 70));
        g.fill(new Ellipse2D.Double(c - 140, c + R - 40, 280, 70));
        // hija (dita / nata)
        g.setPaint(new RadialGradientPaint(new Point2D.Double(c - 80, c - 80), (float) (R * 1.75),
                new float[]{0.35f, 0.75f, 1f},
                new Color[]{new Color(0, 0, 20, 0), new Color(0, 0, 25, 150), new Color(0, 0, 20, 235)}));
        g.fill(planet);
        g.setClip(null);
        // drita në skaj
        g.setColor(new Color(150, 220, 255, 120));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new java.awt.geom.Arc2D.Double(c - R, c - R, R * 2, R * 2, 95, 150, java.awt.geom.Arc2D.OPEN));
        g.dispose();
        return im;
    }

    private static BufferedImage makeClouds() {
        int s = 560;
        double c = s / 2.0, R = Game.EARTH_R;
        BufferedImage im = img(s, s);
        Graphics2D g = gfx(im);
        g.setClip(new Ellipse2D.Double(c - R, c - R, R * 2, R * 2));
        Random r = new Random(7);
        for (int i = 0; i < 70; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * R;
            double cx = c + Math.cos(a) * d, cy = c + Math.sin(a) * d;
            double w = 20 + r.nextDouble() * 60, h = 8 + r.nextDouble() * 16;
            g.setColor(new Color(255, 255, 255, 40 + r.nextInt(70)));
            g.fill(new Ellipse2D.Double(cx - w / 2, cy - h / 2, w, h));
        }
        g.dispose();
        return im;
    }

    // ------------------------------------------------------------------
    //  Sfondi: mjegullnaja (nebula)
    // ------------------------------------------------------------------
    private static BufferedImage makeBackground() {
        BufferedImage im = new BufferedImage(Game.W, Game.H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = gfx(im);
        g.setColor(new Color(0x050816));
        g.fillRect(0, 0, Game.W, Game.H);
        blob(g, 280, 180, 520, new Color(90, 40, 150, 70));
        blob(g, 1040, 560, 480, new Color(20, 100, 130, 65));
        blob(g, 900, 110, 340, new Color(140, 40, 100, 40));
        blob(g, 200, 640, 380, new Color(30, 60, 140, 50));
        g.dispose();
        return im;
    }

    private static void blob(Graphics2D g, double x, double y, double r, Color col) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r,
                new float[]{0f, 1f}, new Color[]{col, new Color(col.getRed(), col.getGreen(), col.getBlue(), 0)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.setComposite(AlphaComposite.SrcOver);
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }
}
