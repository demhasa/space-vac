package fshesa;

import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Klasa bazë abstrakte (abstract class) për çdo objekt në lojë.
 * Çdo entitet (VacuumShip, SpaceTrash, Asteroid, PowerUp ...) e trashëgon këtë klasë
 * dhe shton sjelljen e vet duke mbishkruar (override) update() dhe render().
 *
 * Falë polimorfizmit, game loop-i thjesht thërret:
 *     for (GameObject o : objects) o.update();
 */
public abstract class GameObject {

    protected double x, y;      // pozicioni në botë
    protected double vx, vy;    // shpejtësia (pixel / frame)
    protected double radius;    // rrezja e hitbox-it rrethor
    protected boolean alive = true;
    protected final Game game;

    protected GameObject(Game game, double x, double y, double radius) {
        this.game = game;
        this.x = x;
        this.y = y;
        this.radius = radius;
    }

    /** Logjika e objektit – thirret 60 herë në sekondë. */
    public abstract void update();

    /** Vizatimi i objektit me Java 2D. */
    public abstract void render(Graphics2D g);

    /** Shtresa e vizatimit: numrat më të vegjël vizatohen më parë (prapa). */
    public int layer() {
        return 2;
    }

    /** Sa larg mund të shtrihet vizatimi (për të mos vizatuar objektet jashtë ekranit). */
    public double renderRadius() {
        return radius * 2 + 20;
    }

    /** Hitbox drejtkëndor (Rectangle) – përdoret me intersects(). */
    public Rectangle getBounds() {
        return new Rectangle((int) (x - radius), (int) (y - radius),
                (int) (radius * 2), (int) (radius * 2));
    }

    /** Distanca me formulën e Pitagorës: d = √(dx² + dy²). */
    public double distanceTo(GameObject o) {
        double dx = o.x - x, dy = o.y - y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    /** Përplasje rreth–rreth: preken nëse distanca < shuma e rrezeve. */
    public boolean collidesWith(GameObject o) {
        double dx = o.x - x, dy = o.y - y;
        double r = radius + o.radius;
        return dx * dx + dy * dy < r * r;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getRadius() { return radius; }
    public boolean isAlive() { return alive; }
    public void kill() { alive = false; }
}
