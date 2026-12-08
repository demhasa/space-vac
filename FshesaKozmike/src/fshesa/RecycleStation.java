package fshesa;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Stacioni i riciklimit: kur thasi mbushet, anija vjen këtu për ta shkarkuar.
 * Shkarkimi jep pikë bonus dhe karikon baterinë.
 */
public class RecycleStation extends GameObject {

    static final double DOCK_RADIUS = 130;

    final double orbitRadius;
    final double omega;
    double orbitAngle;
    double spin;

    private static final Font LABEL = new Font(Font.MONOSPACED, Font.BOLD, 13);

    public RecycleStation(Game game, double orbitRadius, double angle) {
        super(game, 0, 0, 50);
        this.orbitRadius = orbitRadius;
        this.orbitAngle = angle;
        this.omega = Math.sqrt(Game.GM / orbitRadius) / orbitRadius * 0.6;
        update();
    }

    @Override
    public int layer() {
        return 1;
    }

    @Override
    public double renderRadius() {
        return DOCK_RADIUS + 40;
    }

    @Override
    public void update() {
        orbitAngle += omega;
        double nx = Math.cos(orbitAngle) * orbitRadius, ny = Math.sin(orbitAngle) * orbitRadius;
        vx = nx - x;
        vy = ny - y;
        x = nx;
        y = ny;
        spin += 0.01;
    }

    public boolean inDockRange(VacuumShip s) {
        double dx = s.x - x, dy = s.y - y;
        return dx * dx + dy * dy < DOCK_RADIUS * DOCK_RADIUS;
    }

    @Override
    public void render(Graphics2D g) {
        VacuumShip ship = game.ship;
        boolean highlight = ship != null && ship.bagPercent() >= 50;
        // zona e ankorimit
        float dash = (float) (game.tick * 0.8 % 20);
        g.setColor(new Color(76, 255, 154, highlight ? 120 : 45));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{10, 10}, dash));
        g.draw(new Ellipse2D.Double(x - DOCK_RADIUS, y - DOCK_RADIUS, DOCK_RADIUS * 2, DOCK_RADIUS * 2));

        // shkëlqimi
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), 90f, new float[]{0f, 1f},
                new Color[]{new Color(76, 255, 154, 70), new Color(76, 255, 154, 0)}));
        g.fill(new Ellipse2D.Double(x - 90, y - 90, 180, 180));

        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.rotate(spin);
        // unaza
        g.setColor(new Color(0x5A6680));
        g.setStroke(new BasicStroke(9f));
        g.draw(new Ellipse2D.Double(-46, -46, 92, 92));
        g.setColor(new Color(0xA9B6CC));
        g.setStroke(new BasicStroke(3f));
        g.draw(new Ellipse2D.Double(-46, -46, 92, 92));
        // modulet dhe krahët
        for (int i = 0; i < 6; i++) {
            g.rotate(Math.PI / 3);
            g.setColor(new Color(0x7D8AA3));
            g.setStroke(new BasicStroke(3f));
            g.drawLine(14, 0, 42, 0);
            g.setColor(new Color(0xC8D2E2));
            g.fill(new RoundRectangle2D.Double(40, -8, 16, 16, 4, 4));
            boolean lit = ((game.tick / 10) + i) % 6 == 0;
            g.setColor(lit ? Sprites.GREEN : new Color(30, 90, 60));
            g.fill(new Ellipse2D.Double(45, -3, 6, 6));
        }
        g.setTransform(old);

        // qendra me simbolin e riciklimit (tre shigjeta)
        g.setColor(new Color(10, 30, 22));
        g.fill(new Ellipse2D.Double(x - 18, y - 18, 36, 36));
        g.setColor(Sprites.GREEN);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            double start = -game.tick * 2 + i * 120;
            g.draw(new Arc2D.Double(x - 11, y - 11, 22, 22, start, 80, Arc2D.OPEN));
            double a = Math.toRadians(-(start + 80));
            double ax = x + Math.cos(a) * 11, ay = y + Math.sin(a) * 11;
            g.fill(new Ellipse2D.Double(ax - 3, ay - 3, 6, 6));
        }

        g.setFont(LABEL);
        FontMetrics fm = g.getFontMetrics();
        String s1 = "STACIONI I RICIKLIMIT";
        g.setColor(Sprites.GREEN);
        g.drawString(s1, (int) x - fm.stringWidth(s1) / 2, (int) y + 82);
        g.setStroke(new BasicStroke(1f));
    }
}
