package fshesa;

import java.awt.Color;

/** Një grimcë e vogël: pluhur, shkëndijë, flakë. Ripërdoret përmes Pool-it. */
public class Particle {

    public static final int DOT = 0;    // pikë e rrumbullakët
    public static final int SPARK = 1;  // vijë e shkurtër në drejtim të lëvizjes
    public static final int RING = 2;   // valë rrethore që zgjerohet

    double x, y, vx, vy;
    double life, maxLife;
    double size;
    double drag;
    Color color;
    int type;
    boolean glow;

    /** Rivendos vlerat – thirret kur grimca merret nga Pool-i. */
    Particle set(double x, double y, double vx, double vy, double life,
                 double size, Color color, int type) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.life = life;
        this.maxLife = life;
        this.size = size;
        this.color = color;
        this.type = type;
        this.drag = 0.97;
        this.glow = false;
        return this;
    }
}
