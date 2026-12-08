package fshesa;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/** Përmirësim i përkohshëm që noton në hapësirë. Merret duke e prekur ose thithur. */
public class PowerUp extends GameObject {

    public enum Kind {
        BATERIA("BATERI E PLOTË", Sprites.YELLOW, "B"),
        MBROJTJA("MBROJTJE +1", Sprites.CYAN, "+"),
        MAGNET("MAGNET SUPER", new Color(0xC77DFF), "M"),
        TURBO("TURBO", Sprites.GREEN, "T");

        final String label;
        final Color color;
        final String icon;

        Kind(String label, Color color, String icon) {
            this.label = label;
            this.color = color;
            this.icon = icon;
        }
    }

    static final int DURATION = 600;    // 10 sekonda për MAGNET dhe TURBO
    static final int LIFETIME = 1500;   // zhduket pas 25 sekondash

    final Kind type;
    final int duration = DURATION;
    int age;

    private static final Font ICON_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);

    public PowerUp(Game game, Kind type, double x, double y) {
        super(game, x, y, 16);
        this.type = type;
        this.vx = (game.rnd.nextDouble() - 0.5) * 0.6;
        this.vy = (game.rnd.nextDouble() - 0.5) * 0.6;
    }

    @Override
    public int layer() {
        return 3;
    }

    @Override
    public void update() {
        age++;
        x += vx;
        y += vy;
        vx *= 0.995;
        vy *= 0.995;
        if (age > LIFETIME) {
            alive = false;
            game.particles.burst(x, y, 12, type.color, 0.5, 2, 10, 25, 2, Particle.DOT);
        }
    }

    public void pullTo(VacuumShip ship) {
        double dx = ship.nozzleX() - x, dy = ship.nozzleY() - y;
        double d = Math.sqrt(dx * dx + dy * dy);
        if (d < ship.suctionRange() && d > 0.001) {
            double f = ship.pullPower() * (1 - d / ship.suctionRange()) + 0.05;
            vx += dx / d * f;
            vy += dy / d * f;
        }
    }

    /** Aplikon efektin te anija. */
    public void apply(VacuumShip ship) {
        switch (type) {
            case BATERIA -> {
                ship.battery = 100;
                ship.batteryLocked = false;
            }
            case MBROJTJA -> ship.shield = Math.min(VacuumShip.MAX_SHIELD, ship.shield + 1);
            case MAGNET -> ship.magnetTimer = duration;
            case TURBO -> ship.turboTimer = duration;
        }
        alive = false;
    }

    @Override
    public void render(Graphics2D g) {
        AffineTransform old = g.getTransform();
        Composite oc = g.getComposite();
        double bob = Math.sin((game.tick + x) * 0.08) * 3;
        g.translate(x, y + bob);
        if (age > LIFETIME - 240 && (age / 8) % 2 == 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
        }
        Color c = type.color;
        // shkëlqim
        g.setPaint(new RadialGradientPaint(new Point2D.Double(0, 0), 34f, new float[]{0f, 1f},
                new Color[]{new Color(c.getRed(), c.getGreen(), c.getBlue(), 110), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
        g.fill(new Ellipse2D.Double(-34, -34, 68, 68));
        // gjashtëkëndësh që rrotullohet
        g.rotate(game.tick * 0.02);
        Path2D hex = new Path2D.Double();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i;
            if (i == 0) hex.moveTo(Math.cos(a) * 17, Math.sin(a) * 17);
            else hex.lineTo(Math.cos(a) * 17, Math.sin(a) * 17);
        }
        hex.closePath();
        g.setColor(new Color(10, 16, 34, 220));
        g.fill(hex);
        g.setColor(c);
        g.setStroke(new BasicStroke(2.5f));
        g.draw(hex);
        g.rotate(-game.tick * 0.02);
        g.setFont(ICON_FONT);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(type.icon, -fm.stringWidth(type.icon) / 2, fm.getAscent() / 2 - 2);
        g.setTransform(old);
        g.setComposite(oc);
        g.setStroke(new BasicStroke(1f));
    }
}
