package fshesa;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;

/** Satelit aktiv në orbitë rrethore. Lojtari duhet ta mbrojë nga mbeturinat. */
public class Satellite extends GameObject {

    public static final int MAX_HEALTH = 3;

    final String name;
    final double orbitRadius;
    final double omega;     // shpejtësia këndore (radian / frame)
    double orbitAngle;
    int health = MAX_HEALTH;
    int danger;             // > 0 kur një mbeturinë po afrohet
    int hitFlash;

    private static final Font LABEL = new Font(Font.MONOSPACED, Font.BOLD, 12);

    public Satellite(Game game, String name, double orbitRadius, double startAngle) {
        super(game, 0, 0, 26);
        this.name = name;
        this.orbitRadius = orbitRadius;
        this.orbitAngle = startAngle;
        // orbitë rrethore: v = √(GM / r), ω = v / r
        this.omega = Math.sqrt(Game.GM / orbitRadius) / orbitRadius;
        place();
    }

    private void place() {
        double nx = Math.cos(orbitAngle) * orbitRadius;
        double ny = Math.sin(orbitAngle) * orbitRadius;
        vx = nx - x;
        vy = ny - y;
        x = nx;
        y = ny;
    }

    @Override
    public int layer() {
        return 3;
    }

    @Override
    public void update() {
        orbitAngle += omega;
        place();
        if (danger > 0) danger--;
        if (hitFlash > 0) hitFlash--;
    }

    /** Goditet nga një mbeturinë. */
    public void hit() {
        health--;
        hitFlash = 30;
        if (health <= 0) {
            alive = false;
        }
    }

    @Override
    public void render(Graphics2D g) {
        AffineTransform old = g.getTransform();
        g.translate(x, y);

        // Paralajmërimi RREZIK!
        if (danger > 0 && (game.tick / 8) % 2 == 0) {
            double rr = 44 + Math.sin(game.tick * 0.3) * 4;
            g.setColor(new Color(255, 138, 61, 160));
            g.setStroke(new BasicStroke(3f));
            g.draw(new Ellipse2D.Double(-rr, -rr, rr * 2, rr * 2));
        }

        g.rotate(orbitAngle + Math.PI / 2);
        g.drawImage(Sprites.satellite, -50, -22, null);
        if (hitFlash > 0 && (hitFlash / 3) % 2 == 0) {
            g.setColor(new Color(255, 80, 80, 140));
            g.fill(new Ellipse2D.Double(-30, -30, 60, 60));
        }
        g.setTransform(old);

        // Emri dhe shëndeti
        g.setFont(LABEL);
        FontMetrics fm = g.getFontMetrics();
        int tx = (int) x - fm.stringWidth(name) / 2;
        int ty = (int) y + 46;
        g.setColor(danger > 0 ? Sprites.ORANGE : new Color(200, 220, 240, 200));
        g.drawString(name, tx, ty);
        for (int i = 0; i < MAX_HEALTH; i++) {
            g.setColor(i < health ? (health == 1 ? Sprites.ORANGE : Sprites.GREEN) : new Color(60, 70, 90));
            g.fillRect((int) x - 16 + i * 12, ty + 5, 9, 4);
        }
        if (danger > 0) {
            String w = "RREZIK!";
            g.setColor(Sprites.ORANGE);
            g.drawString(w, (int) x - fm.stringWidth(w) / 2, (int) y - 40);
        }
        g.setStroke(new BasicStroke(1f));
    }
}
