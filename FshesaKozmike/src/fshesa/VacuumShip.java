package fshesa;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * Anija-fshesë e lojtarit.
 * Lëvizja 360° me thrusters + inerci: kur ndal motorin, anija vazhdon të rrëshqasë.
 */
public class VacuumShip extends GameObject {

    // Konstantet e fizikës
    static final double ROTATION_SPEED = 0.072;   // radian / frame
    static final double THRUST = 0.19;            // përshpejtimi i motorit
    static final double FRICTION = 0.994;         // inercia (afër 1 = rrëshqet shumë)
    static final double MAX_SPEED = 7.2;
    static final double NOZZLE_OFFSET = 34;       // gryka është 34 px përpara qendrës
    static final double SUCTION_RANGE = 270;
    static final double CONE_HALF_ANGLE = Math.toRadians(38);
    static final double BATTERY_DRAIN = 0.27;
    static final double BATTERY_RECHARGE = 0.075;

    public static final int MAX_SHIELD = 5;
    public static final int CAPACITY = 30;

    double angle = -Math.PI / 2;
    double battery = 100;     // 0..100
    int bag = 0;              // pesha e mbeturinave në thes
    int shield = MAX_SHIELD;

    boolean thrusting, braking, sucking;
    boolean batteryLocked;    // kur bateria shteret, thithja fiket deri në 15%
    int invulnerable;         // frame të paprekshmërisë pas goditjes
    int magnetTimer, turboTimer;
    boolean inToxic;
    int toxicTimer;
    int docked;               // sa frame është pranë stacionit

    public VacuumShip(Game game, double x, double y) {
        super(game, x, y, 20);
    }

    @Override
    public int layer() {
        return 4;
    }

    @Override
    public double renderRadius() {
        return suctionRange() + 40;
    }

    @Override
    public void update() {
        Input in = game.input;

        // 1) Rrotullimi 360°
        if (in.left) angle -= ROTATION_SPEED;
        if (in.right) angle += ROTATION_SPEED;

        // 2) Motori (thrust) në drejtim të hundës
        thrusting = in.up;
        double turbo = turboTimer > 0 ? 1.5 : 1.0;
        if (thrusting) {
            vx += Math.cos(angle) * THRUST * turbo;
            vy += Math.sin(angle) * THRUST * turbo;
            emitExhaust();
        }

        // 3) Frenimi (retro-raketa)
        braking = in.down;
        if (braking) {
            vx *= 0.95;
            vy *= 0.95;
            if (game.tick % 3 == 0) {
                double nx = x + Math.cos(angle) * 22, ny = y + Math.sin(angle) * 22;
                game.particles.spawn(nx, ny, Math.cos(angle) * 2 + rand(0.6), Math.sin(angle) * 2 + rand(0.6),
                        14, 2.5, new Color(200, 230, 255), Particle.DOT);
            }
        }

        // 4) Inercia dhe kufiri i shpejtësisë
        double friction = inToxic ? 0.975 : FRICTION;
        vx *= friction;
        vy *= friction;
        double speed = Math.sqrt(vx * vx + vy * vy);
        double max = MAX_SPEED * turbo;
        if (speed > max) {
            vx = vx / speed * max;
            vy = vy / speed * max;
        }
        x += vx;
        y += vy;

        keepInWorld();

        // 5) Thithja
        if (batteryLocked && battery > 15) batteryLocked = false;
        boolean wantSuck = in.suck;
        sucking = wantSuck && !batteryLocked && !isBagFull();
        if (wantSuck && isBagFull() && game.tick % 90 == 0) {
            game.bagFullWarning();
        }
        if (sucking) {
            suck();
            battery -= BATTERY_DRAIN;
            if (battery <= 0) {
                battery = 0;
                batteryLocked = true;
                game.toast("BATERIA U SHTERUA!", Sprites.ORANGE, 120);
            }
        } else {
            battery = Math.min(100, battery + BATTERY_RECHARGE);
        }

        // 6) Zona toksike
        if (inToxic) {
            battery = Math.max(0, battery - 0.25);
            toxicTimer++;
            if (toxicTimer % 150 == 0) {
                game.damageShip(1, "MBETJE TOKSIKE!");
            }
        } else {
            toxicTimer = 0;
        }
        inToxic = false; // rivendoset; Game e vendos sërish nëse jemi brenda

        if (invulnerable > 0) invulnerable--;
        if (magnetTimer > 0) magnetTimer--;
        if (turboTimer > 0) turboTimer--;
    }

    /** Thërret pullTo() për çdo mbeturinë dhe power-up – polimorfizëm me instanceof. */
    public void suck() {
        for (GameObject o : game.objects) {
            if (o instanceof SpaceTrash t) {
                t.pullTo(this);
            } else if (o instanceof PowerUp p) {
                p.pullTo(this);
            }
        }
        // grimca pluhuri që rrjedhin drejt grykës
        double range = suctionRange();
        for (int i = 0; i < 3; i++) {
            double a = angle + (game.rnd.nextDouble() * 2 - 1) * CONE_HALF_ANGLE;
            double d = 40 + game.rnd.nextDouble() * (range - 40);
            double px = nozzleX() + Math.cos(a) * d, py = nozzleY() + Math.sin(a) * d;
            double sp = 4 + game.rnd.nextDouble() * 3;
            Particle p = game.particles.spawn(px, py, -Math.cos(a) * sp + vx, -Math.sin(a) * sp + vy,
                    Math.min(40, d / sp), 1.6, new Color(160, 240, 255), Particle.SPARK);
            if (p != null) p.drag = 1.02;
        }
    }

    /** Pranon një mbeturinë në thes. */
    public void collect(SpaceTrash t) {
        bag = Math.min(CAPACITY, bag + t.weight);
    }

    private void emitExhaust() {
        double bx = x - Math.cos(angle) * 30, by = y - Math.sin(angle) * 30;
        for (int i = 0; i < 2; i++) {
            double sp = 2.5 + game.rnd.nextDouble() * 2;
            double a = angle + Math.PI + rand(0.35);
            Color c = game.rnd.nextBoolean() ? new Color(255, 170, 60) : new Color(255, 230, 140);
            game.particles.spawn(bx, by, Math.cos(a) * sp + vx * 0.5, Math.sin(a) * sp + vy * 0.5,
                    18 + game.rnd.nextInt(10), 3.2, c, Particle.DOT);
        }
    }

    private void keepInWorld() {
        double r = Math.sqrt(x * x + y * y);
        // Kufiri i botës: forcë e butë që të kthen mbrapsht
        if (r > Game.WORLD_R) {
            double push = (r - Game.WORLD_R) * 0.01 + 0.15;
            vx -= x / r * push;
            vy -= y / r * push;
        }
        // Atmosfera e Tokës: anija kërcen jashtë
        double minR = Game.EARTH_R + 34;
        if (r < minR && r > 0.01) {
            double nx = x / r, ny = y / r;
            x = nx * minR;
            y = ny * minR;
            double radial = vx * nx + vy * ny;
            if (radial < 0) {
                vx -= 1.6 * radial * nx;
                vy -= 1.6 * radial * ny;
                if (radial < -2) {
                    game.particles.burst(x - nx * 14, y - ny * 14, 12, new Color(120, 200, 255), 1, 3, 10, 25, 2.5, Particle.SPARK);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    public double nozzleX() { return x + Math.cos(angle) * NOZZLE_OFFSET; }
    public double nozzleY() { return y + Math.sin(angle) * NOZZLE_OFFSET; }

    /** Hitbox-i i grykës: mbeturina kapet kur e prek atë (intersects). */
    public Rectangle getNozzleBounds() {
        int s = 30;
        return new Rectangle((int) (nozzleX() - s / 2.0), (int) (nozzleY() - s / 2.0), s, s);
    }

    public double suctionRange() {
        return magnetTimer > 0 ? SUCTION_RANGE * 1.6 : SUCTION_RANGE;
    }

    public double pullPower() {
        return magnetTimer > 0 ? 0.8 : 0.55;
    }

    public boolean isBagFull() { return bag >= CAPACITY; }
    public double bagPercent() { return bag * 100.0 / CAPACITY; }

    private double rand(double s) {
        return (game.rnd.nextDouble() * 2 - 1) * s;
    }

    // ------------------------------------------------------------------
    //  Vizatimi
    // ------------------------------------------------------------------
    @Override
    public void render(Graphics2D g) {
        AffineTransform old = g.getTransform();
        Composite oldComp = g.getComposite();
        g.translate(x, y);
        g.rotate(angle);

        // Koni i thithjes
        if (sucking) {
            double R = suctionRange();
            double deg = Math.toDegrees(CONE_HALF_ANGLE);
            Arc2D cone = new Arc2D.Double(NOZZLE_OFFSET - R, -R, R * 2, R * 2, -deg, deg * 2, Arc2D.PIE);
            float pulse = (float) (0.75 + 0.25 * Math.sin(game.tick * 0.3));
            g.setPaint(new RadialGradientPaint(new Point2D.Double(NOZZLE_OFFSET, 0), (float) R,
                    new float[]{0f, 0.6f, 1f},
                    new Color[]{new Color(61, 224, 255, (int) (110 * pulse)), new Color(61, 224, 255, 35), new Color(61, 224, 255, 0)}));
            g.fill(cone);
            g.setColor(new Color(61, 224, 255, 70));
            g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6, 8}, (float) (14 - (game.tick * 2 % 14))));
            g.draw(cone);
            // unazat që lëvizin drejt grykës
            for (int i = 0; i < 3; i++) {
                double f = 1 - ((game.tick * 0.025 + i / 3.0) % 1.0);
                double rr = 20 + f * (R - 20);
                g.setColor(new Color(160, 240, 255, (int) (90 * (1 - f))));
                g.setStroke(new BasicStroke(2f));
                g.draw(new Arc2D.Double(NOZZLE_OFFSET - rr, -rr, rr * 2, rr * 2, -deg, deg * 2, Arc2D.OPEN));
            }
        }

        // Blinkim kur anija është e paprekshme
        boolean visible = invulnerable <= 0 || (invulnerable / 4) % 2 == 0;
        if (visible) {
            // Flaka – kornizë nga sprite sheet, ndërrohet çdo 100 ms (6 frame)
            if (thrusting) {
                int frame = (int) ((game.tick / 6) % Sprites.FLAME_FRAMES);
                double scale = turboTimer > 0 ? 1.4 : 1.0;
                AffineTransform t2 = g.getTransform();
                g.translate(-36, 0);
                g.scale(scale, scale);
                g.drawImage(Sprites.flame[frame], -Sprites.FLAME_W, -Sprites.FLAME_H / 2, null);
                g.setTransform(t2);
            }

            // Thasi i mbeturinave mbi anije – fryhet sa më shumë që mbushet
            double fill = bagPercent() / 100.0;
            double bw = 12 + fill * 12, bh = 9 + fill * 9;
            Ellipse2D sack = new Ellipse2D.Double(-4 - bw / 2, -10 - bh, bw, bh);
            Color sackCol = fill >= 1 ? Sprites.ORANGE : new Color(0xC9B48A);
            g.setPaint(new GradientPaint(0, (float) (-10 - bh), sackCol.brighter(), 0, -10, sackCol.darker()));
            g.fill(sack);
            g.setColor(new Color(0x4A3D25));
            g.setStroke(new BasicStroke(1.2f));
            g.draw(sack);
            g.drawLine(-4, -10, -4, -13);

            g.drawImage(Sprites.ship, -40, -26, null);

            // Mburoja (flluskë) pas goditjes
            if (invulnerable > 0) {
                float a = (float) invulnerable / 90f;
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, a)));
                g.setColor(new Color(61, 224, 255, 90));
                g.fill(new Ellipse2D.Double(-46, -46, 92, 92));
                g.setColor(Sprites.CYAN);
                g.setStroke(new BasicStroke(2f));
                g.draw(new Ellipse2D.Double(-46, -46, 92, 92));
                g.setComposite(oldComp);
            }
            // Aura e magnetit / turbos
            if (magnetTimer > 0 || turboTimer > 0) {
                Color c = magnetTimer > 0 ? new Color(199, 125, 255, 120) : new Color(76, 255, 154, 120);
                double rr = 38 + Math.sin(game.tick * 0.2) * 3;
                g.setColor(c);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{4, 6}, game.tick % 10));
                g.draw(new Ellipse2D.Double(-rr, -rr, rr * 2, rr * 2));
            }
        }
        g.setTransform(old);
        g.setComposite(oldComp);
        g.setStroke(new BasicStroke(1f));
    }

    /** Shigjetë e vogël që tregon drejtimin – përdoret në minihartë. */
    public static Path2D arrow(double size) {
        Path2D p = new Path2D.Double();
        p.moveTo(size, 0);
        p.lineTo(-size * 0.7, -size * 0.65);
        p.lineTo(-size * 0.35, 0);
        p.lineTo(-size * 0.7, size * 0.65);
        p.closePath();
        return p;
    }
}
