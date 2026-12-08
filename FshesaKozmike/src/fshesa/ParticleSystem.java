package fshesa;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Efektet me grimca: qindra pika të vogla, secila me shpejtësi dhe jetëgjatësi.
 * Grimcat "e vdekura" hiqen me Iterator.remove() (i sigurt gjatë iterimit)
 * dhe kthehen në Pool për t'u ripërdorur.
 */
public class ParticleSystem {

    private static final int MAX = 2500;

    private final Pool<Particle> pool = new Pool<>(Particle::new, 600);
    private final List<Particle> active = new ArrayList<>(MAX);
    private final Random rnd = new Random();
    private final Ellipse2D.Double ell = new Ellipse2D.Double();
    private final Line2D.Double line = new Line2D.Double();

    public Particle spawn(double x, double y, double vx, double vy, double life,
                          double size, Color color, int type) {
        if (active.size() >= MAX) {
            return null;
        }
        Particle p = pool.obtain().set(x, y, vx, vy, life, size, color, type);
        active.add(p);
        return p;
    }

    /** Shpërthim: grimca në të gjitha drejtimet. */
    public void burst(double x, double y, int count, Color color,
                      double minSpeed, double maxSpeed, double minLife, double maxLife,
                      double size, int type) {
        for (int i = 0; i < count; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double s = minSpeed + rnd.nextDouble() * (maxSpeed - minSpeed);
            double life = minLife + rnd.nextDouble() * (maxLife - minLife);
            Particle p = spawn(x, y, Math.cos(a) * s, Math.sin(a) * s, life,
                    size * (0.6 + rnd.nextDouble() * 0.8), color, type);
            if (p != null) {
                p.glow = type == Particle.DOT;
            }
        }
    }

    /** Valë rrethore (p.sh. kur merret një power-up). */
    public void ring(double x, double y, double maxRadius, Color color, double life) {
        Particle p = spawn(x, y, 0, 0, life, maxRadius, color, Particle.RING);
        if (p != null) {
            p.drag = 1;
        }
    }

    public void update() {
        Iterator<Particle> it = active.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.vx *= p.drag;
            p.vy *= p.drag;
            p.life--;
            if (p.life <= 0) {
                it.remove();     // heqje e sigurt gjatë iterimit
                pool.free(p);    // ripërdorim
            }
        }
    }

    public void clear() {
        for (Particle p : active) {
            pool.free(p);
        }
        active.clear();
    }

    public int count() {
        return active.size();
    }

    /** Vizaton vetëm grimcat brenda pamjes së kamerës. */
    public void render(Graphics2D g, double left, double top, double right, double bottom) {
        Composite old = g.getComposite();
        for (Particle p : active) {
            if (p.x < left - 60 || p.x > right + 60 || p.y < top - 60 || p.y > bottom + 60) {
                continue;
            }
            float t = (float) (p.life / p.maxLife);   // 1 → 0
            float alpha = Math.max(0f, Math.min(1f, t));
            g.setColor(p.color);
            switch (p.type) {
                case Particle.SPARK -> {
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                    g.setStroke(new BasicStroke((float) Math.max(1, p.size * 0.6),
                            BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    line.setLine(p.x, p.y, p.x - p.vx * 3, p.y - p.vy * 3);
                    g.draw(line);
                }
                case Particle.RING -> {
                    double r = p.size * (1 - t);
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * 0.8f));
                    g.setStroke(new BasicStroke(3f * alpha + 1f));
                    ell.setFrame(p.x - r, p.y - r, r * 2, r * 2);
                    g.draw(ell);
                }
                default -> {
                    double s = p.size * (0.4 + 0.6 * t);
                    if (p.glow) {
                        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * 0.25f));
                        ell.setFrame(p.x - s * 2, p.y - s * 2, s * 4, s * 4);
                        g.fill(ell);
                    }
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                    ell.setFrame(p.x - s, p.y - s, s * 2, s * 2);
                    g.fill(ell);
                }
            }
        }
        g.setComposite(old);
        g.setStroke(new BasicStroke(1f));
    }
}
