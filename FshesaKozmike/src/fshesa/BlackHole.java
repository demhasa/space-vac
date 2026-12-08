package fshesa;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

/** Vrimë e zezë: tërheq gjithçka përreth dhe gëlltit mbeturinat. */
public class BlackHole extends GameObject {

    static final double PULL_RADIUS = 480;
    static final double STRENGTH = 0.55;

    double spin;

    public BlackHole(Game game, double x, double y) {
        super(game, x, y, 34);
    }

    @Override
    public int layer() {
        return 0;
    }

    @Override
    public double renderRadius() {
        return 160;
    }

    @Override
    public void update() {
        spin += 0.03;
        for (GameObject o : game.objects) {
            if (!(o instanceof SpaceTrash || o instanceof VacuumShip || o instanceof PowerUp)) {
                continue;
            }
            double dx = x - o.x, dy = y - o.y;
            double d = Math.sqrt(dx * dx + dy * dy);
            if (d > PULL_RADIUS || d < 0.001) {
                continue;
            }
            double k = 1 - d / PULL_RADIUS;
            double f = STRENGTH * k * k + 0.01;
            if (o instanceof VacuumShip) {
                f *= 0.45;   // anija ka motor – reziston pak
            }
            o.vx += dx / d * f;
            o.vy += dy / d * f;
            if (d < radius) {
                if (o instanceof VacuumShip ship) {
                    game.shipInBlackHole(ship, this);
                } else {
                    o.alive = false;   // u gëlltit
                    game.particles.burst(x, y, 10, Sprites.PURPLE, 0.5, 2, 10, 25, 2, Particle.DOT);
                }
            }
        }
        // grimca që rrotullohen rreth vrimës
        if (game.tick % 2 == 0 && game.isOnScreen(this)) {
            double a = game.rnd.nextDouble() * Math.PI * 2;
            double d = 110 + game.rnd.nextDouble() * 50;
            double px = x + Math.cos(a) * d, py = y + Math.sin(a) * d;
            double sp = 2.2;
            Particle p = game.particles.spawn(px, py,
                    -Math.sin(a) * sp - Math.cos(a) * 1.2, Math.cos(a) * sp - Math.sin(a) * 1.2,
                    45, 2, game.rnd.nextBoolean() ? Sprites.PURPLE : new Color(255, 120, 200), Particle.DOT);
            if (p != null) p.drag = 1.0;
        }
    }

    @Override
    public void render(Graphics2D g) {
        // zona e tërheqjes (e zbehtë)
        g.setColor(new Color(176, 76, 255, 25));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{4, 10}, 0));
        g.draw(new Ellipse2D.Double(x - PULL_RADIUS, y - PULL_RADIUS, PULL_RADIUS * 2, PULL_RADIUS * 2));
        // halo
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), 150f,
                new float[]{0f, 0.3f, 0.55f, 1f},
                new Color[]{new Color(0, 0, 0, 255), new Color(60, 10, 90, 230), new Color(176, 76, 255, 90), new Color(176, 76, 255, 0)}));
        g.fill(new Ellipse2D.Double(x - 150, y - 150, 300, 300));
        // disku i akrecionit
        for (int i = 0; i < 4; i++) {
            double r = 52 + i * 14;
            int alpha = 180 - i * 35;
            g.setColor(i % 2 == 0 ? new Color(255, 130, 220, alpha) : new Color(176, 76, 255, alpha));
            g.setStroke(new BasicStroke(3f - i * 0.5f));
            double start = Math.toDegrees(spin * (1.5 - i * 0.2)) + i * 50;
            g.draw(new Arc2D.Double(x - r, y - r, r * 2, r * 2, start, 200, Arc2D.OPEN));
            g.draw(new Arc2D.Double(x - r, y - r, r * 2, r * 2, start + 230, 80, Arc2D.OPEN));
        }
        // horizonti i ngjarjeve
        g.setColor(Color.BLACK);
        g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
        g.setColor(new Color(255, 200, 255, 160));
        g.setStroke(new BasicStroke(2f));
        g.draw(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
        g.setStroke(new BasicStroke(1f));
    }
}
