package fshesa;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

/** Re mbetjesh toksike: shteron baterinë, ngadalëson anijen dhe dëmton mburojën. */
public class ToxicCloud extends GameObject {

    private final double[] bx = new double[7], by = new double[7], br = new double[7];
    private final double phase;

    public ToxicCloud(Game game, double x, double y, double radius) {
        super(game, x, y, radius);
        this.vx = (game.rnd.nextDouble() - 0.5) * 0.4;
        this.vy = (game.rnd.nextDouble() - 0.5) * 0.4;
        this.phase = game.rnd.nextDouble() * 10;
        for (int i = 0; i < bx.length; i++) {
            double a = game.rnd.nextDouble() * Math.PI * 2, d = game.rnd.nextDouble() * radius * 0.55;
            bx[i] = Math.cos(a) * d;
            by[i] = Math.sin(a) * d;
            br[i] = radius * (0.45 + game.rnd.nextDouble() * 0.35);
        }
    }

    @Override
    public int layer() {
        return 1;
    }

    @Override
    public void update() {
        x += vx;
        y += vy;
        double r = Math.sqrt(x * x + y * y);
        // qëndron brenda zonës së lojës, larg Tokës
        if (r > Game.WORLD_R - radius || r < Game.EARTH_R + radius + 80) {
            vx = -vx;
            vy = -vy;
            x += vx * 2;
            y += vy * 2;
        }
        if (game.tick % 5 == 0 && game.isOnScreen(this)) {
            double a = game.rnd.nextDouble() * Math.PI * 2, d = game.rnd.nextDouble() * radius;
            game.particles.spawn(x + Math.cos(a) * d, y + Math.sin(a) * d, 0, -0.3, 60, 3,
                    new Color(124, 255, 107), Particle.DOT);
        }
    }

    public boolean contains(GameObject o) {
        double dx = o.x - x, dy = o.y - y;
        return dx * dx + dy * dy < radius * radius;
    }

    @Override
    public void render(Graphics2D g) {
        double t = game.tick * 0.03 + phase;
        for (int i = 0; i < bx.length; i++) {
            double r = br[i] * (1 + 0.08 * Math.sin(t + i));
            double cx = x + bx[i] + Math.sin(t * 0.7 + i) * 6, cy = y + by[i] + Math.cos(t * 0.6 + i) * 6;
            g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) r, new float[]{0f, 1f},
                    new Color[]{new Color(110, 255, 90, 55), new Color(60, 200, 60, 0)}));
            g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        }
    }
}
