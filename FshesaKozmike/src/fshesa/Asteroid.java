package fshesa;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/** Asteroid që kalon nëpër orbitë. Dëmton anijen kur e godet. */
public class Asteroid extends GameObject {

    final int damage;
    double rotation;
    final double rotSpeed;
    final int variant;

    public Asteroid(Game game, double x, double y, double vx, double vy, double radius) {
        super(game, x, y, radius);
        this.vx = vx;
        this.vy = vy;
        this.damage = radius > 36 ? 2 : 1;
        this.rotSpeed = (game.rnd.nextDouble() - 0.5) * 0.04;
        this.variant = game.rnd.nextInt(Sprites.asteroids.length);
    }

    @Override
    public int layer() {
        return 3;
    }

    @Override
    public void update() {
        x += vx;
        y += vy;
        rotation += rotSpeed;
        double r = Math.sqrt(x * x + y * y);
        if (r < Game.EARTH_R + radius * 0.5) {
            // Digjet në atmosferë
            game.particles.burst(x, y, 30, new Color(255, 140, 50), 1, 4, 20, 50, 4, Particle.DOT);
            alive = false;
        }
        if (r > Game.WORLD_R + 450) {
            alive = false; // Game krijon një të ri në skaj
        }
    }

    /** Shpërthen; asteroidët e mëdhenj ndahen në dy më të vegjël. */
    public void explode() {
        alive = false;
        game.particles.burst(x, y, (int) (radius * 1.2), new Color(0xB09A80), 1, 5, 20, 55, 3.5, Particle.DOT);
        game.particles.burst(x, y, 20, new Color(255, 170, 70), 2, 7, 10, 30, 2, Particle.SPARK);
        game.particles.ring(x, y, radius * 2.5, new Color(255, 200, 140), 25);
        if (radius > 34) {
            for (int i = -1; i <= 1; i += 2) {
                double a = Math.atan2(vy, vx) + i * 0.9;
                double sp = Math.hypot(vx, vy) + 0.8;
                game.spawn(new Asteroid(game, x + Math.cos(a) * radius * 0.5, y + Math.sin(a) * radius * 0.5,
                        Math.cos(a) * sp, Math.sin(a) * sp, radius * 0.55));
            }
        }
    }

    @Override
    public void render(Graphics2D g) {
        BufferedImage im = Sprites.asteroids[variant];
        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.rotate(rotation);
        double s = radius * 2.25 / im.getWidth();
        g.scale(s, s);
        g.drawImage(im, -im.getWidth() / 2, -im.getHeight() / 2, null);
        g.setTransform(old);
    }
}
