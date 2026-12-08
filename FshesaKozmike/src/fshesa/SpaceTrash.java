package fshesa;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Mbeturinë hapësinore. Rrotullohet rreth Tokës me gravitet të vërtetë (a = GM / r²),
 * prandaj orbitat janë eliptike – ashtu si në realitet.
 */
public class SpaceTrash extends GameObject {

    /** Llojet e mbeturinave: rrezja, pikët, pesha në thes. */
    public enum Kind {
        VIDA("Vidë", 9, 10, 1),
        REZERVUAR("Rezervuar", 12, 15, 2),
        PANEL("Panel diellor", 14, 20, 2),
        SATELIT("Satelit i vjetër", 16, 40, 3),
        RAKETE("Stad rakete", 18, 30, 3);

        final String label;
        final double radius;
        final int points;
        final int weight;

        Kind(String label, double radius, int points, int weight) {
            this.label = label;
            this.radius = radius;
            this.points = points;
            this.weight = weight;
        }
    }

    final Kind kind;
    final int points;
    final int weight;
    boolean captured;
    boolean beingSucked;
    double rotation, rotSpeed;
    double nozzleDist = 999;   // për efektin e tkurrjes kur afrohet te gryka
    int age;

    public SpaceTrash(Game game, Kind kind, double x, double y, double vx, double vy) {
        super(game, x, y, kind.radius);
        this.kind = kind;
        this.points = kind.points;
        this.weight = kind.weight;
        this.vx = vx;
        this.vy = vy;
        this.rotation = game.rnd.nextDouble() * Math.PI * 2;
        this.rotSpeed = (game.rnd.nextDouble() - 0.5) * 0.06;
    }

    @Override
    public int layer() {
        return 2;
    }

    @Override
    public void update() {
        age++;
        // Graviteti i Tokës: a = GM / r², drejt qendrës (0,0)
        double r2 = x * x + y * y;
        double r = Math.sqrt(r2);
        double a = Game.GM / r2;
        vx -= x / r * a;
        vy -= y / r * a;

        x += vx;
        y += vy;
        rotation += beingSucked ? rotSpeed * 6 : rotSpeed;

        // Digjet në atmosferë
        if (r < Game.EARTH_R + 6) {
            alive = false;
            game.particles.burst(x, y, 18, new Color(255, 150, 60), 0.5, 2.5, 15, 40, 3, Particle.DOT);
        }
        // Del shumë larg – humbet në hapësirë
        if (r > Game.WORLD_R + 400) {
            alive = false;
        }
        beingSucked = false;
        nozzleDist = 999;
    }

    /**
     * Tërhiqet drejt grykës nëse është brenda konit të thithjes.
     * Formula: f = PULL * (1 - d / R) – forca rritet sa më afër të jetë.
     */
    public void pullTo(VacuumShip ship) {
        double dx = ship.nozzleX() - x;
        double dy = ship.nozzleY() - y;
        double d = Math.sqrt(dx * dx + dy * dy);   // Pitagora
        double range = ship.suctionRange();
        if (d >= range || d < 0.001) {
            return;
        }
        // A është brenda konit? Krahasojmë drejtimin e anijes me drejtimin drejt mbeturinës.
        double dirX = Math.cos(ship.angle), dirY = Math.sin(ship.angle);
        double toX = -dx / d, toY = -dy / d;
        double dot = dirX * toX + dirY * toY;               // cos(këndit)
        if (dot < Math.cos(VacuumShip.CONE_HALF_ANGLE) && d > 45) {
            return;
        }
        double nx = dx / d, ny = dy / d;                    // normalizim: vetëm drejtimi
        double f = ship.pullPower() * (1 - d / range) + 0.06;
        vx += nx * f;
        vy += ny * f;
        // zbusim lëvizjen orbitale që mbeturina të mos "fluturojë" anash
        vx = vx * 0.95 + ship.vx * 0.05;
        vy = vy * 0.95 + ship.vy * 0.05;
        beingSucked = true;
        nozzleDist = d;
    }

    @Override
    public void render(Graphics2D g) {
        BufferedImage im = Sprites.trash[kind.ordinal()];
        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.rotate(rotation);
        double s = nozzleDist < 70 ? Math.max(0.35, nozzleDist / 70) : 1;
        if (s != 1) g.scale(s, s);
        g.drawImage(im, -im.getWidth() / 2, -im.getHeight() / 2, null);
        g.setTransform(old);
    }
}
