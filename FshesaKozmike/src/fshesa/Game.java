package fshesa;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * "Truri" i lojës: mban gjendjen, objektet, nivelet, përplasjet dhe vizatimin.
 * GamePanel thërret update() 60 herë në sekondë dhe render() për çdo frame.
 */
public class Game {

    // Madhësia e ekranit virtual (shkallëzohet sipas dritares)
    public static final int W = 1280, H = 720;

    // Bota
    public static final double WORLD_R = 1900;   // rrezja e zonës së lojës
    public static final double EARTH_R = 220;    // rrezja e Tokës
    public static final double GM = 900;         // forca e gravitetit të Tokës

    public enum State { MENU, PLAYING, PAUSED, LEVEL_DONE, GAME_OVER }

    private static final String PLAYER = "AGIM DEMHASAJ";
    private static final String[] SAT_NAMES = {"ILIRIA", "DARDANIA", "ARBËRIA", "TEUTA"};
    private static final double[] SAT_ORBITS = {470, 700, 980, 1290};

    // Fontet
    private static final Font F_TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 84);
    private static final Font F_BIG = new Font(Font.MONOSPACED, Font.BOLD, 38);
    private static final Font F_MED = new Font(Font.MONOSPACED, Font.BOLD, 24);
    private static final Font F_HUD = new Font(Font.MONOSPACED, Font.BOLD, 16);
    private static final Font F_SMALL = new Font(Font.MONOSPACED, Font.BOLD, 13);
    private static final Font F_TEXT = new Font(Font.SANS_SERIF, Font.PLAIN, 18);
    private static final Font F_TEXT_B = new Font(Font.SANS_SERIF, Font.BOLD, 18);

    final Random rnd = new Random();
    final Input input;
    final Sound sound;
    final HighScores scores = new HighScores();
    final Starfield stars = new Starfield();

    // Polimorfizëm: një listë e vetme me të gjitha objektet
    final List<GameObject> objects = new ArrayList<>();
    private final List<GameObject> spawnQueue = new ArrayList<>();
    final ParticleSystem particles = new ParticleSystem();
    private final List<FloatingText> texts = new ArrayList<>();

    State state = State.MENU;
    VacuumShip ship;
    RecycleStation station;
    long tick;

    int level, score, quota, collected;
    int combo, comboTimer;
    int satellitesSaved, satellitesTotal;
    int unloadBonus, unloadTick;
    int powerTimer;
    int asteroidTarget;
    int stateTimer;
    String gameOverReason = "";
    boolean enteringName;
    final StringBuilder nameEntry = new StringBuilder();
    boolean newRecord;

    double camX, camY, shake;
    private String toastText;
    private Color toastColor = Color.WHITE;
    private int toastTimer, toastMax;
    private String hintText;
    private int hintTimer;
    private int tutorialStep;
    private int levelTime;
    int satHits;
    private boolean warnedBag;
    private final int[] levelStats = new int[4];

    public Game(Input input, Sound sound) {
        this.input = input;
        this.sound = sound;
    }

    // ==================================================================
    //  UPDATE
    // ==================================================================
    public void update() {
        tick++;
        handleKeys();
        switch (state) {
            case MENU -> {
                camX = Math.cos(tick * 0.0012) * 400;
                camY = Math.sin(tick * 0.0009) * 250;
                particles.update();
            }
            case PLAYING -> updatePlaying();
            case PAUSED -> { }
            case LEVEL_DONE, GAME_OVER -> {
                stateTimer++;
                for (GameObject o : objects) {
                    if (o instanceof Satellite || o instanceof RecycleStation || o instanceof BlackHole) {
                        o.update();
                    }
                }
                particles.update();
                texts.removeIf(t -> !t.update());
                shake *= 0.9;
            }
        }
    }

    private void handleKeys() {
        Integer k;
        while ((k = input.pollPress()) != null) {
            int key = k;
            if (key == KeyEvent.VK_M && !enteringName) {
                boolean m = sound.toggleMute();
                toast(m ? "ZËRI: I FIKUR" : "ZËRI: I NDEZUR", Sprites.DIM, 60);
                continue;
            }
            switch (state) {
                case MENU -> {
                    if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE) {
                        sound.play(Sound.Sfx.SELECT);
                        newGame();
                    } else if (key == KeyEvent.VK_ESCAPE) {
                        System.exit(0);
                    }
                }
                case PLAYING -> {
                    if (key == KeyEvent.VK_P || key == KeyEvent.VK_ESCAPE) {
                        state = State.PAUSED;
                        sound.setSucking(false);
                        sound.play(Sound.Sfx.SELECT);
                    }
                }
                case PAUSED -> {
                    if (key == KeyEvent.VK_P || key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_ENTER) {
                        state = State.PLAYING;
                        sound.play(Sound.Sfx.SELECT);
                    } else if (key == KeyEvent.VK_Q) {
                        state = State.MENU;
                        sound.play(Sound.Sfx.SELECT);
                    }
                }
                case LEVEL_DONE -> {
                    if ((key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE) && stateTimer > 45) {
                        sound.play(Sound.Sfx.SELECT);
                        startLevel(level + 1);
                    }
                }
                case GAME_OVER -> {
                    if (enteringName) {
                        if (key == KeyEvent.VK_ENTER) {
                            scores.add(nameEntry.toString(), score, level);
                            enteringName = false;
                            sound.play(Sound.Sfx.UNLOAD);
                        } else if (key == KeyEvent.VK_BACK_SPACE && nameEntry.length() > 0) {
                            nameEntry.setLength(nameEntry.length() - 1);
                        }
                    } else if ((key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE) && stateTimer > 45) {
                        sound.play(Sound.Sfx.SELECT);
                        state = State.MENU;
                    }
                }
            }
        }
        // Shkrimi i emrit për rekord
        Character c;
        while ((c = input.pollTyped()) != null) {
            if (state == State.GAME_OVER && enteringName && nameEntry.length() < 14
                    && (Character.isLetterOrDigit(c) || c == ' ')) {
                nameEntry.append(Character.toUpperCase(c));
            }
        }
    }

    private void newGame() {
        score = 0;
        ship = null;
        tutorialStep = 0;
        warnedBag = false;
        startLevel(1);
    }

    /** Ndërton nivelin: satelitët, mbeturinat, asteroidët, rreziqet. */
    void startLevel(int n) {
        level = n;
        objects.clear();
        spawnQueue.clear();
        particles.clear();
        texts.clear();

        if (ship == null) {
            ship = new VacuumShip(this, 0, -(EARTH_R + 300));
        } else {
            ship.x = 0;
            ship.y = -(EARTH_R + 300);
            ship.vx = ship.vy = 0;
            ship.shield = Math.min(VacuumShip.MAX_SHIELD, ship.shield + 2);
            ship.magnetTimer = ship.turboTimer = 0;
        }
        ship.angle = -Math.PI / 2;
        ship.battery = 100;
        ship.batteryLocked = false;
        ship.bag = 0;
        ship.invulnerable = 120;
        objects.add(ship);

        station = new RecycleStation(this, 840, -Math.PI / 2 + 0.5);
        objects.add(station);

        int sats = n <= 2 ? 3 : 4;
        satellitesTotal = sats;
        for (int i = 0; i < sats; i++) {
            objects.add(new Satellite(this, SAT_NAMES[i], SAT_ORBITS[i], rnd.nextDouble() * Math.PI * 2));
        }

        quota = 12 + 6 * n;
        collected = 0;
        int trashCount = quota + 10;
        for (int i = 0; i < trashCount; i++) {
            spawnOrbitingTrash(false);
        }

        asteroidTarget = Math.min(9, 1 + n);
        for (int i = 0; i < asteroidTarget; i++) {
            spawnAsteroid(rnd.nextDouble() * Math.PI * 2, 900 + rnd.nextDouble() * 900);
        }

        int holes = Math.min(3, n - 1);
        for (int i = 0; i < holes; i++) {
            double a = (Math.PI * 2 / Math.max(1, holes)) * i + rnd.nextDouble() * 0.8 + 0.4;
            objects.add(new BlackHole(this, Math.cos(a) * 1560, Math.sin(a) * 1560));
        }

        int clouds = Math.min(4, n - 2);
        for (int i = 0; i < clouds; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, r = 650 + rnd.nextDouble() * 800;
            objects.add(new ToxicCloud(this, Math.cos(a) * r, Math.sin(a) * r, 150 + rnd.nextDouble() * 80));
        }

        powerTimer = 600;
        combo = comboTimer = 0;
        unloadBonus = 0;
        camX = ship.x;
        camY = ship.y;
        state = State.PLAYING;
        stateTimer = 0;
        levelTime = 0;
        hintTimer = 0;
        toast("NIVELI " + n, Sprites.CYAN, 150);
        if (n == 1) {
            hint("Rrotullo me  A / D  (ose shigjetat)  ·  ndiz motorin me  W", 300);
        } else if (n == 2) {
            hint("Kujdes: VRIMA TË ZEZA! Ato tërheqin anijen dhe gëlltisin mbeturinat.", 300);
        } else if (n == 3) {
            hint("Retë JESHILE janë mbetje toksike: shterojnë baterinë dhe dëmtojnë anijen.", 300);
        }
    }

    /** Krijon një mbeturinë në orbitë rreth Tokës (shpesh pranë orbitës së një sateliti). */
    private void spawnOrbitingTrash(boolean incoming) {
        double r;
        List<Satellite> sats = satellites();
        if (incoming) {
            r = 1450 + rnd.nextDouble() * 300;
        } else if (!sats.isEmpty() && rnd.nextDouble() < 0.18 + level * 0.04) {
            r = sats.get(rnd.nextInt(sats.size())).orbitRadius + rnd.nextGaussian() * 90;
        } else {
            r = 360 + rnd.nextDouble() * 1300;
        }
        r = Math.max(EARTH_R + 120, Math.min(WORLD_R - 80, r));
        double a = rnd.nextDouble() * Math.PI * 2;
        double v = Math.sqrt(GM / r) * (0.9 + rnd.nextDouble() * 0.2);
        double retroChance = Math.min(0.45, 0.02 + level * 0.06);
        double dir = rnd.nextDouble() < retroChance ? -1 : 1;
        double x = Math.cos(a) * r, y = Math.sin(a) * r;
        SpaceTrash.Kind[] kinds = SpaceTrash.Kind.values();
        double roll = rnd.nextDouble();
        SpaceTrash.Kind k = roll < 0.3 ? kinds[0] : roll < 0.52 ? kinds[1] : roll < 0.74 ? kinds[2] : roll < 0.87 ? kinds[3] : kinds[4];
        spawn(new SpaceTrash(this, k, x, y, -Math.sin(a) * v * dir, Math.cos(a) * v * dir));
    }

    private void spawnAsteroid(double angle, double r) {
        double x = Math.cos(angle) * r, y = Math.sin(angle) * r;
        // drejtohet drejt një pike të rastësishme brenda botës
        double tx = (rnd.nextDouble() - 0.5) * 1800, ty = (rnd.nextDouble() - 0.5) * 1800;
        double d = Math.hypot(tx - x, ty - y);
        double sp = 1.0 + rnd.nextDouble() * 1.3 + level * 0.1;
        double rad = 24 + rnd.nextDouble() * 34;
        spawn(new Asteroid(this, x, y, (tx - x) / d * sp, (ty - y) / d * sp, rad));
    }

    /** Shton objekt të ri në fund të frame-it (shmang ConcurrentModificationException). */
    public void spawn(GameObject o) {
        spawnQueue.add(o);
    }

    private void updatePlaying() {
        // --- Polimorfizmi: një cikël, çdo klasë sillet ndryshe ---
        for (GameObject o : objects) {
            if (o.alive) {
                o.update();
            }
        }
        objects.addAll(spawnQueue);
        spawnQueue.clear();

        handleCollisions();
        objects.addAll(spawnQueue);
        spawnQueue.clear();

        // Heqja e objekteve "të vdekura" me Iterator (e sigurt gjatë iterimit)
        Iterator<GameObject> it = objects.iterator();
        while (it.hasNext()) {
            if (!it.next().alive) {
                it.remove();
            }
        }

        particles.update();
        texts.removeIf(t -> !t.update());
        sound.setSucking(ship.sucking);

        // Kamera ndjek anijen, pak përpara drejtimit të lëvizjes
        double tx = ship.x + ship.vx * 22, ty = ship.y + ship.vy * 22;
        camX += (tx - camX) * 0.08;
        camY += (ty - camY) * 0.08;
        shake *= 0.88;

        if (comboTimer > 0 && --comboTimer == 0) {
            combo = 0;
        }
        maintainWorld();
        updateTutorial();

        if (toastTimer > 0) toastTimer--;
        if (hintTimer > 0) hintTimer--;

        // Fundi i nivelit / lojës
        if (satellites().isEmpty()) {
            gameOver("Të gjithë satelitët u shkatërruan.");
        } else if (collected >= quota) {
            levelComplete();
        }
    }

    private void maintainWorld() {
        // Siguro që ka gjithmonë mbeturina të mjaftueshme për të plotësuar nivelin
        int trash = count(SpaceTrash.class);
        int needed = quota - collected + 6;
        if (trash < needed && tick % 80 == 0) {
            spawnOrbitingTrash(true);
        }
        // Asteroidët e rinj vijnë nga skaji
        if (count(Asteroid.class) < asteroidTarget && tick % 100 == 0) {
            spawnAsteroid(rnd.nextDouble() * Math.PI * 2, WORLD_R + 300);
        }
        // Power-ups
        if (--powerTimer <= 0) {
            powerTimer = 780 + rnd.nextInt(600);
            if (count(PowerUp.class) < 3) {
                double a = rnd.nextDouble() * Math.PI * 2, r = 420 + rnd.nextDouble() * 1150;
                PowerUp.Kind[] kinds = PowerUp.Kind.values();
                PowerUp.Kind kind = kinds[rnd.nextInt(kinds.length)];
                if (ship.shield <= 2 && rnd.nextBoolean()) kind = PowerUp.Kind.MBROJTJA;
                spawn(new PowerUp(this, kind, Math.cos(a) * r, Math.sin(a) * r));
            }
        }
    }

    // ==================================================================
    //  PËRPLASJET (collision detection)
    // ==================================================================
    private void handleCollisions() {
        List<Satellite> sats = satellites();
        boolean docked = station.inDockRange(ship);

        for (GameObject o : objects) {
            if (!o.alive) continue;

            if (o instanceof SpaceTrash t) {
                // Kapja: hitbox-i i grykës prek hitbox-in e mbeturinës
                if (ship.sucking && ship.getNozzleBounds().intersects(t.getBounds())) {
                    collectTrash(t);
                    continue;
                }
                // Mbeturina godet një satelit?
                for (Satellite s : sats) {
                    if (!s.alive) continue;
                    double dx = t.x - s.x, dy = t.y - s.y;
                    double d2 = dx * dx + dy * dy;
                    double hitR = 18 + t.radius * 0.5;
                    if (d2 < hitR * hitR) {
                        satelliteHit(s, t);
                        break;
                    } else if (d2 < 450 * 450) {
                        // Parashikim: kur dhe sa afër do të kalojë mbeturina pranë satelitit?
                        double rvx = t.vx - s.vx, rvy = t.vy - s.vy;
                        double v2 = rvx * rvx + rvy * rvy;
                        if (v2 > 1e-6) {
                            double tMin = -(dx * rvx + dy * rvy) / v2;         // koha e afrimit maksimal
                            if (tMin > 0 && tMin < 200) {
                                double mx = dx + rvx * tMin, my = dy + rvy * tMin;
                                double miss = hitR + 22;
                                if (mx * mx + my * my < miss * miss) {
                                    s.danger = 20;                           // në kurs përplasjeje!
                                }
                            }
                        }
                    }
                }
            } else if (o instanceof Asteroid a) {
                if (a.collidesWith(ship) && ship.invulnerable == 0) {
                    double dx = ship.x - a.x, dy = ship.y - a.y, d = Math.max(1, Math.hypot(dx, dy));
                    ship.vx += dx / d * 5;
                    ship.vy += dy / d * 5;
                    a.explode();
                    sound.play(Sound.Sfx.EXPLODE);
                    damageShip(a.damage, "GODITJE NGA ASTEROIDI!");
                }
            } else if (o instanceof PowerUp p) {
                boolean touched = p.collidesWith(ship)
                        || (ship.sucking && ship.getNozzleBounds().intersects(p.getBounds()));
                if (touched) {
                    p.apply(ship);
                    sound.play(Sound.Sfx.POWERUP);
                    particles.ring(p.x, p.y, 90, p.type.color, 30);
                    particles.burst(p.x, p.y, 24, p.type.color, 1, 4, 15, 35, 2.5, Particle.DOT);
                    toast(p.type.label, p.type.color, 100);
                    texts.add(new FloatingText(p.x, p.y - 20, p.type.label, p.type.color, 70));
                }
            } else if (o instanceof ToxicCloud c) {
                if (c.contains(ship)) {
                    ship.inToxic = true;
                }
            }
        }

        // Stacioni i riciklimit: shkarkimi i thesit
        if (docked) {
            ship.battery = Math.min(100, ship.battery + 0.5);
            if (ship.bag > 0 && ++unloadTick % 3 == 0) {
                ship.bag--;
                int bonus = 5 + level * 2;
                unloadBonus += bonus;
                score += bonus;
                double a = rnd.nextDouble() * Math.PI * 2;
                Particle p = particles.spawn(ship.x + Math.cos(a) * 10, ship.y + Math.sin(a) * 10,
                        (station.x - ship.x) / 22 + Math.cos(a), (station.y - ship.y) / 22 + Math.sin(a),
                        22, 3, Sprites.GREEN, Particle.DOT);
                if (p != null) p.drag = 1.0;
            }
        }
        if (ship.bag == 0 && unloadBonus > 0) {
            sound.play(Sound.Sfx.UNLOAD);
            toast("RICIKLUAR!  +" + unloadBonus, Sprites.GREEN, 110);
            texts.add(new FloatingText(station.x, station.y - 60, "+" + unloadBonus, Sprites.GREEN, 80));
            particles.ring(station.x, station.y, 140, Sprites.GREEN, 35);
            unloadBonus = 0;
            warnedBag = false;
        }
        if (!warnedBag && ship.bagPercent() >= 70) {
            warnedBag = true;
            hint("Thasi po mbushet – shko te STACIONI JESHIL i riciklimit për ta shkarkuar.", 300);
        }
    }

    private void collectTrash(SpaceTrash t) {
        t.alive = false;
        ship.collect(t);
        collected++;
        combo = comboTimer > 0 ? Math.min(5, combo + 1) : 1;
        comboTimer = 100;
        int pts = t.points * combo;
        score += pts;
        sound.play(Sound.Sfx.COLLECT);
        particles.burst(ship.nozzleX(), ship.nozzleY(), 10, Sprites.CYAN, 0.5, 2.5, 10, 22, 2, Particle.DOT);
        String label = combo > 1 ? "+" + pts + "  x" + combo : "+" + pts;
        texts.add(new FloatingText(ship.nozzleX(), ship.nozzleY() - 18, label, combo > 1 ? Sprites.YELLOW : Sprites.CYAN, 50));
        if (tutorialStep == 2) {
            tutorialStep = 3;
            hint("Shkëlqyeshëm! Mbro satelitët – mbeturinat që i godasin i dëmtojnë.", 300);
        }
        if (collected == quota - 3) {
            toast("EDHE 3 MBETURINA!", Sprites.YELLOW, 90);
        }
    }

    private void satelliteHit(Satellite s, SpaceTrash t) {
        t.alive = false;
        s.hit();
        satHits++;
        boolean visible = isOnScreen(s);
        if (visible) shake = Math.max(shake, 6);
        particles.burst(t.x, t.y, 26, new Color(255, 190, 90), 1, 5, 12, 35, 2.5, Particle.SPARK);
        // Sindroma Kessler: përplasja krijon copa të reja
        int pieces = 2 + rnd.nextInt(2);
        for (int i = 0; i < pieces; i++) {
            double a = Math.atan2(t.vy, t.vx) + (rnd.nextDouble() - 0.5) * 1.4;
            double sp = Math.hypot(t.vx, t.vy) * (0.8 + rnd.nextDouble() * 0.3);
            spawn(new SpaceTrash(this, SpaceTrash.Kind.VIDA, t.x, t.y, Math.cos(a) * sp, Math.sin(a) * sp));
        }
        if (!s.alive) {
            sound.play(Sound.Sfx.EXPLODE);
            particles.burst(s.x, s.y, 70, new Color(255, 160, 60), 1, 6, 25, 70, 4, Particle.DOT);
            particles.burst(s.x, s.y, 40, Color.WHITE, 2, 8, 10, 30, 2, Particle.SPARK);
            particles.ring(s.x, s.y, 200, Sprites.ORANGE, 40);
            for (int i = 0; i < 4; i++) {
                double a = rnd.nextDouble() * Math.PI * 2, sp = 0.8 + rnd.nextDouble();
                SpaceTrash.Kind k = i % 2 == 0 ? SpaceTrash.Kind.PANEL : SpaceTrash.Kind.SATELIT;
                spawn(new SpaceTrash(this, k, s.x, s.y, s.vx + Math.cos(a) * sp, s.vy + Math.sin(a) * sp));
            }
            toast("SATELITI " + s.name + " U SHKATËRRUA!", Sprites.RED, 150);
            shake = Math.max(shake, 10);
        } else {
            sound.play(Sound.Sfx.ALARM);
            toast("SATELITI " + s.name + " U GODIT!", Sprites.ORANGE, 110);
        }
    }

    /** Dëmton anijen (nëse nuk është e paprekshme). */
    public void damageShip(int amount, String reason) {
        if (ship.invulnerable > 0 || state != State.PLAYING) {
            return;
        }
        ship.shield -= amount;
        ship.invulnerable = 100;
        shake = 14;
        sound.play(Sound.Sfx.HIT);
        particles.burst(ship.x, ship.y, 30, Sprites.CYAN, 1, 5, 15, 35, 2.5, Particle.SPARK);
        toast(reason, Sprites.ORANGE, 100);
        if (ship.shield <= 0) {
            ship.shield = 0;
            particles.burst(ship.x, ship.y, 120, new Color(255, 170, 70), 1, 8, 30, 80, 4, Particle.DOT);
            particles.burst(ship.x, ship.y, 60, Sprites.CYAN, 2, 9, 20, 50, 2, Particle.SPARK);
            particles.ring(ship.x, ship.y, 260, Color.WHITE, 45);
            sound.play(Sound.Sfx.EXPLODE);
            gameOver("Anija-fshesë u shkatërrua.");
        }
    }

    public void shipInBlackHole(VacuumShip s, BlackHole bh) {
        double a = rnd.nextDouble() * Math.PI * 2;
        s.x = bh.x + Math.cos(a) * (bh.radius + 70);
        s.y = bh.y + Math.sin(a) * (bh.radius + 70);
        s.vx = Math.cos(a) * 11;
        s.vy = Math.sin(a) * 11;
        particles.ring(bh.x, bh.y, 180, Sprites.PURPLE, 35);
        damageShip(2, "VRIMA E ZEZË TË HODHI JASHTË!");
    }

    public void bagFullWarning() {
        sound.play(Sound.Sfx.FULL);
        toast("THASI PLOT! Shko te stacioni i riciklimit", Sprites.ORANGE, 90);
    }

    private void levelComplete() {
        state = State.LEVEL_DONE;
        stateTimer = 0;
        sound.setSucking(false);
        sound.play(Sound.Sfx.LEVEL);
        satellitesSaved = satellites().size();
        int satBonus = satellitesSaved * 500;
        int shieldBonus = ship.shield * 100;
        int recycle = ship.bag * (5 + level * 2);
        ship.bag = 0;
        levelStats[0] = collected;
        levelStats[1] = satBonus;
        levelStats[2] = shieldBonus;
        levelStats[3] = recycle;
        score += satBonus + shieldBonus + recycle;
        for (int i = 0; i < 8; i++) {
            particles.ring(ship.x, ship.y, 100 + i * 50, i % 2 == 0 ? Sprites.CYAN : Sprites.GREEN, 30 + i * 6);
        }
    }

    private void gameOver(String reason) {
        if (state == State.GAME_OVER) return;
        state = State.GAME_OVER;
        stateTimer = 0;
        gameOverReason = reason;
        sound.setSucking(false);
        sound.play(Sound.Sfx.GAMEOVER);
        ship.alive = false;   // hiqet më vonë me Iterator (jo gjatë iterimit!)
        newRecord = scores.qualifies(score);
        enteringName = newRecord;
        nameEntry.setLength(0);
        nameEntry.append("AGIM");
        input.clearTyped();
    }

    private void updateTutorial() {
        levelTime++;
        if (level != 1) return;
        if (tutorialStep == 0 && (Math.abs(ship.vx) + Math.abs(ship.vy) > 2.5 || levelTime > 360)) {
            tutorialStep = 1;
        }
        if (tutorialStep == 1 && hintTimer < 60) {
            tutorialStep = 2;
            hint("Drejto grykën nga mbeturinat dhe MBAJ SPACE për t'i thithur!", 400);
        }
    }

    // ------------------------------------------------------------------
    int levelTimeForTest() {
        return levelTime;
    }

    public void toast(String text, Color color, int duration) {
        toastText = text;
        toastColor = color;
        toastTimer = duration;
        toastMax = duration;
    }

    public void hint(String text, int duration) {
        hintText = text;
        hintTimer = duration;
    }

    public boolean isOnScreen(GameObject o) {
        double r = o.renderRadius();
        return Math.abs(o.x - camX) < W / 2.0 + r && Math.abs(o.y - camY) < H / 2.0 + r;
    }

    List<Satellite> satellites() {
        List<Satellite> list = new ArrayList<>();
        for (GameObject o : objects) {
            if (o instanceof Satellite s && s.alive) list.add(s);
        }
        return list;
    }

    private int count(Class<?> type) {
        int n = 0;
        for (GameObject o : objects) {
            if (o.alive && type.isInstance(o)) n++;
        }
        for (GameObject o : spawnQueue) {
            if (type.isInstance(o)) n++;
        }
        return n;
    }

    // ==================================================================
    //  RENDER
    // ==================================================================
    public void render(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        g.drawImage(Sprites.background, 0, 0, null);
        stars.render(g, camX, camY, tick);

        if (state == State.MENU) {
            renderMenu(g);
            return;
        }

        renderWorld(g);
        renderHUD(g);

        switch (state) {
            case PAUSED -> renderPause(g);
            case LEVEL_DONE -> renderLevelDone(g);
            case GAME_OVER -> renderGameOver(g);
            default -> { }
        }
    }

    private void renderWorld(Graphics2D g) {
        AffineTransform old = g.getTransform();
        double sx = shake > 0.5 ? (rnd.nextDouble() - 0.5) * shake : 0;
        double sy = shake > 0.5 ? (rnd.nextDouble() - 0.5) * shake : 0;
        g.translate(W / 2.0 - camX + sx, H / 2.0 - camY + sy);

        // kufiri i botës
        g.setColor(new Color(255, 138, 61, 50));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{20, 20}, 0));
        g.draw(new Ellipse2D.Double(-WORLD_R, -WORLD_R, WORLD_R * 2, WORLD_R * 2));
        // orbitat e satelitëve
        g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{3, 12}, 0));
        for (Satellite s : satellites()) {
            g.setColor(s.danger > 0 ? new Color(255, 138, 61, 70) : new Color(61, 224, 255, 35));
            double r = s.orbitRadius;
            g.draw(new Ellipse2D.Double(-r, -r, r * 2, r * 2));
        }
        g.setStroke(new BasicStroke(1f));

        drawEarth(g, 0, 0, 1.0);

        // Objektet sipas shtresave (layer)
        for (int layer = 0; layer <= 4; layer++) {
            for (GameObject o : objects) {
                if (o.alive && o.layer() == layer && isOnScreen(o)) {
                    o.render(g);
                }
            }
        }
        particles.render(g, camX - W / 2.0, camY - H / 2.0, camX + W / 2.0, camY + H / 2.0);
        for (FloatingText t : texts) {
            t.render(g);
        }
        g.setTransform(old);
    }

    private void drawEarth(Graphics2D g, double x, double y, double scale) {
        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.scale(scale, scale);
        BufferedImage e = Sprites.earth;
        g.drawImage(e, -e.getWidth() / 2, -e.getHeight() / 2, null);
        g.rotate(tick * 0.0006);
        g.drawImage(Sprites.clouds, -e.getWidth() / 2, -e.getHeight() / 2, null);
        g.setTransform(old);
        if (state != State.MENU) {
            g.setFont(F_SMALL);
            g.setColor(new Color(170, 220, 255, 160));
            drawCentered(g, "TOKA", x, y + 5);
        }
    }

    // ------------------------------------------------------------------
    //  HUD – në cepa, që qendra e ekranit të mbetet e lirë
    // ------------------------------------------------------------------
    private void renderHUD(Graphics2D g) {
        if (ship == null) return;

        // Lart majtas: PIKËT
        panel(g, 20, 18, 300, 98);
        g.setFont(F_SMALL);
        g.setColor(Sprites.CYAN);
        g.drawString("PIKËT", 36, 42);
        g.setFont(F_BIG);
        g.setColor(Sprites.WHITE);
        String sc = String.format("%06d", Math.min(999999, score));
        g.drawString(sc.substring(0, 3) + " " + sc.substring(3), 34, 80);
        g.setFont(F_SMALL);
        g.setColor(Sprites.DIM);
        g.drawString("NIVELI " + level + "  ·  " + Math.min(collected, quota) + "/" + quota + " MBETURINA", 36, 104);
        if (combo > 1) {
            g.setFont(F_MED);
            g.setColor(Sprites.YELLOW);
            g.drawString("KOMBO x" + combo, 34, 146);
            g.fillRect(36, 154, (int) (comboTimer * 1.3), 3);
        }

        // Lart në mes: THASI
        double bagP = ship.bagPercent();
        int bx = W / 2 - 170;
        panel(g, bx, 18, 340, 62);
        g.setFont(F_SMALL);
        boolean full = ship.isBagFull();
        g.setColor(bagP >= 85 ? Sprites.ORANGE : Sprites.CYAN);
        String bagLbl = "THASI · " + (int) bagP + "%" + (full && (tick / 15) % 2 == 0 ? "   PLOT!" : "");
        g.drawString(bagLbl, bx + 16, 42);
        bar(g, bx + 16, 52, 308, 14, bagP / 100.0, bagP >= 85 ? Sprites.ORANGE : Sprites.CYAN, 10);

        // Lart djathtas: MBROJTJA
        int rx = W - 20 - 270;
        panel(g, rx, 18, 270, 62);
        g.setFont(F_SMALL);
        Color shCol = ship.shield <= 2 ? Sprites.ORANGE : Sprites.CYAN;
        g.setColor(shCol);
        g.drawString("MBROJTJA · " + ship.shield + "/" + VacuumShip.MAX_SHIELD, rx + 16, 42);
        for (int i = 0; i < VacuumShip.MAX_SHIELD; i++) {
            int px = rx + 16 + i * 48;
            if (i < ship.shield) {
                g.setColor(shCol);
                g.fill(new RoundRectangle2D.Double(px, 52, 40, 14, 4, 4));
            } else {
                g.setColor(new Color(60, 75, 100));
                g.draw(new RoundRectangle2D.Double(px, 52, 40, 14, 4, 4));
            }
        }

        // Poshtë majtas: BATERIA
        int by = H - 20 - 62;
        panel(g, 20, by, 300, 62);
        g.setFont(F_SMALL);
        Color batCol = ship.batteryLocked || ship.battery < 25 ? Sprites.ORANGE : Sprites.YELLOW;
        g.setColor(batCol);
        String batLbl = "BATERIA · " + (int) ship.battery + "%";
        if (ship.batteryLocked) batLbl += "  (KARIKOHET)";
        g.drawString(batLbl, 36, by + 24);
        bar(g, 36, by + 34, 268, 14, ship.battery / 100.0, batCol, 20);
        // efektet aktive
        int ey = by - 12;
        if (ship.magnetTimer > 0) {
            effectChip(g, 20, ey - 26, "MAGNET " + (ship.magnetTimer / 60 + 1) + "s", new Color(0xC77DFF));
            ey -= 32;
        }
        if (ship.turboTimer > 0) {
            effectChip(g, 20, ey - 26, "TURBO " + (ship.turboTimer / 60 + 1) + "s", Sprites.GREEN);
        }

        // Poshtë djathtas: MINIHARTA
        renderMinimap(g, W - 20 - 230, H - 20 - 190, 230, 190);

        // Poshtë në mes: satelitët
        renderSatelliteStatus(g);

        // Shigjetat në skaj të ekranit
        for (Satellite s : satellites()) {
            if (s.danger > 0 && !isOnScreen(s)) {
                edgeArrow(g, s.x, s.y, Sprites.ORANGE, s.name);
            }
        }
        if (ship.bagPercent() >= 70 && !isOnScreen(station)) {
            edgeArrow(g, station.x, station.y, Sprites.GREEN, "RICIKLIMI");
        }

        // Njoftimet
        if (toastTimer > 0 && toastText != null) {
            Composite oc = g.getComposite();
            float a = Math.min(1f, toastTimer / 20f) * Math.min(1f, (toastMax - toastTimer + 1) / 8f);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, a))));
            g.setFont(F_MED);
            glowText(g, toastText, W / 2.0, 150, toastColor);
            g.setComposite(oc);
        }
        if (hintTimer > 0 && hintText != null && state == State.PLAYING) {
            Composite oc = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, hintTimer / 30f)));
            g.setFont(F_TEXT_B);
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(hintText) + 40;
            int hy = H - 150;
            g.setColor(new Color(8, 14, 32, 215));
            g.fill(new RoundRectangle2D.Double(W / 2.0 - w / 2.0, hy - 26, w, 38, 12, 12));
            g.setColor(new Color(61, 224, 255, 120));
            g.draw(new RoundRectangle2D.Double(W / 2.0 - w / 2.0, hy - 26, w, 38, 12, 12));
            g.setColor(Sprites.WHITE);
            drawCentered(g, hintText, W / 2.0, hy);
            g.setComposite(oc);
        }
        if (sound.isMuted()) {
            g.setFont(F_SMALL);
            g.setColor(Sprites.DIM);
            g.drawString("ZËRI I FIKUR (M)", W - 160, 100);
        }
    }

    private void renderSatelliteStatus(Graphics2D g) {
        List<Satellite> alive = satellites();
        int n = satellitesTotal;
        int w = n * 128 + 16;
        int x0 = W / 2 - w / 2, y0 = H - 20 - 52;
        panel(g, x0, y0, w, 52);
        g.setFont(F_SMALL);
        for (int i = 0; i < n; i++) {
            String name = SAT_NAMES[i];
            Satellite s = null;
            for (Satellite a : alive) {
                if (a.name.equals(name)) s = a;
            }
            int cx = x0 + 16 + i * 128;
            if (s == null) {
                g.setColor(new Color(255, 77, 94, 170));
                g.drawString(name, cx, y0 + 22);
                g.drawString("SHKATËRRUAR", cx, y0 + 40);
            } else {
                boolean blink = s.danger > 0 && (tick / 8) % 2 == 0;
                g.setColor(blink ? Sprites.ORANGE : Sprites.WHITE);
                g.drawString(name, cx, y0 + 22);
                for (int h = 0; h < Satellite.MAX_HEALTH; h++) {
                    g.setColor(h < s.health ? (s.health == 1 ? Sprites.ORANGE : Sprites.GREEN) : new Color(60, 70, 90));
                    g.fillRect(cx + h * 22, y0 + 32, 18, 7);
                }
            }
        }
    }

    private void renderMinimap(Graphics2D g, int x, int y, int w, int h) {
        panel(g, x, y, w, h);
        g.setFont(F_SMALL);
        g.setColor(Sprites.CYAN);
        g.drawString("MINIHARTA", x + 12, y + 18);
        double cx = x + w / 2.0, cy = y + h / 2.0 + 8;
        double scale = (h / 2.0 - 16) / WORLD_R;
        Shape oldClip = g.getClip();
        g.clip(new Rectangle2D.Double(x + 2, y + 24, w - 4, h - 26));

        g.setColor(new Color(255, 138, 61, 70));
        double wr = WORLD_R * scale;
        g.draw(new Ellipse2D.Double(cx - wr, cy - wr, wr * 2, wr * 2));
        double er = EARTH_R * scale;
        g.setColor(new Color(0x2F7DE0));
        g.fill(new Ellipse2D.Double(cx - er, cy - er, er * 2, er * 2));

        for (GameObject o : objects) {
            if (!o.alive) continue;
            double px = cx + o.x * scale, py = cy + o.y * scale;
            if (o instanceof SpaceTrash) {
                g.setColor(new Color(200, 190, 160));
                g.fillRect((int) px, (int) py, 2, 2);
            } else if (o instanceof Asteroid a) {
                g.setColor(new Color(0xB07A50));
                double r = Math.max(2, a.radius * scale * 1.5);
                g.fill(new Ellipse2D.Double(px - r, py - r, r * 2, r * 2));
            } else if (o instanceof BlackHole) {
                g.setColor(Sprites.PURPLE);
                g.fill(new Ellipse2D.Double(px - 4, py - 4, 8, 8));
            } else if (o instanceof ToxicCloud t) {
                g.setColor(new Color(110, 255, 90, 60));
                double r = t.radius * scale;
                g.fill(new Ellipse2D.Double(px - r, py - r, r * 2, r * 2));
            } else if (o instanceof PowerUp p) {
                g.setColor(p.type.color);
                g.fillRect((int) px - 2, (int) py - 2, 4, 4);
            } else if (o instanceof Satellite s) {
                boolean warn = s.danger > 0 && (tick / 8) % 2 == 0;
                g.setColor(warn ? Sprites.ORANGE : Color.WHITE);
                g.fill(new Ellipse2D.Double(px - 3, py - 3, 6, 6));
            } else if (o instanceof RecycleStation) {
                g.setColor(Sprites.GREEN);
                g.fillRect((int) px - 4, (int) py - 4, 8, 8);
            }
        }
        // pamja e kamerës
        g.setColor(new Color(61, 224, 255, 90));
        g.draw(new Rectangle2D.Double(cx + (camX - W / 2.0) * scale, cy + (camY - H / 2.0) * scale, W * scale, H * scale));
        // anija
        if (ship.alive) {
            AffineTransform old = g.getTransform();
            g.translate(cx + ship.x * scale, cy + ship.y * scale);
            g.rotate(ship.angle);
            g.setColor(Sprites.CYAN);
            g.fill(VacuumShip.arrow(6));
            g.setTransform(old);
        }
        g.setClip(oldClip);
    }

    private void edgeArrow(Graphics2D g, double wx, double wy, Color c, String label) {
        double dx = wx - camX, dy = wy - camY;
        double ang = Math.atan2(dy, dx);
        double margin = 70;
        double hw = W / 2.0 - margin, hh = H / 2.0 - margin - 40;
        double t = Math.min(hw / Math.max(0.001, Math.abs(Math.cos(ang))), hh / Math.max(0.001, Math.abs(Math.sin(ang))));
        double px = W / 2.0 + Math.cos(ang) * t, py = H / 2.0 + Math.sin(ang) * t;
        AffineTransform old = g.getTransform();
        g.translate(px, py);
        g.rotate(ang);
        double pulse = 1 + 0.15 * Math.sin(tick * 0.25);
        g.scale(pulse, pulse);
        g.setColor(c);
        g.fill(VacuumShip.arrow(14));
        g.setTransform(old);
        g.setFont(F_SMALL);
        g.setColor(c);
        drawCentered(g, label, px - Math.cos(ang) * 32, py - Math.sin(ang) * 26 + 5);
    }

    // ------------------------------------------------------------------
    //  EKRANET
    // ------------------------------------------------------------------
    private void renderMenu(Graphics2D g) {
        // Toka dhe orbitat dekorative
        double ex = 1010, ey = 300;
        drawEarth(g, ex, ey, 0.8);
        double t = tick * 0.006;
        // satelit në orbitë
        for (int i = 0; i < 2; i++) {
            double r = 235 + i * 50, a = t * (1.2 - i * 0.4) + i * 2;
            AffineTransform old = g.getTransform();
            g.translate(ex + Math.cos(a) * r, ey + Math.sin(a) * r * 0.45);
            g.rotate(a + Math.PI / 2);
            g.scale(0.7, 0.7);
            g.drawImage(Sprites.satellite, -50, -22, null);
            g.setTransform(old);
        }
        // anija që thith mbeturina
        double sa = -t * 1.6;
        double shx = ex + Math.cos(sa) * 250, shy = ey + Math.sin(sa) * 200;
        // drejtimi i lëvizjes (derivati i elipsës, këndi zvogëlohet me kohën)
        double heading = Math.atan2(-Math.cos(sa) * 200, Math.sin(sa) * 250);
        for (int i = 1; i <= 4; i++) {
            // mbeturinat para anijes
            double fa = sa - 0.16 * i - 0.1;
            double trx = ex + Math.cos(fa) * 250, trY = ey + Math.sin(fa) * 200;
            BufferedImage im = Sprites.trash[i % Sprites.trash.length];
            AffineTransform old = g.getTransform();
            g.translate(trx, trY);
            g.rotate(tick * 0.03 * (i % 2 == 0 ? 1 : -1));
            g.drawImage(im, -im.getWidth() / 2, -im.getHeight() / 2, null);
            g.setTransform(old);
        }
        AffineTransform old = g.getTransform();
        g.translate(shx, shy);
        g.rotate(heading);
        g.drawImage(Sprites.flame[(int) (tick / 6 % 4)], -36 - Sprites.FLAME_W, -Sprites.FLAME_H / 2, null);
        g.setColor(new Color(61, 224, 255, 50));
        g.fill(new java.awt.geom.Arc2D.Double(34 - 140, -140, 280, 280, -30, 60, java.awt.geom.Arc2D.PIE));
        g.drawImage(Sprites.ship, -40, -26, null);
        g.setTransform(old);

        // Titulli
        g.setFont(F_SMALL);
        g.setColor(Sprites.CYAN);
        g.drawString("// PËRSHËNDETJE NGA KOLEGJI AAB", 80, 150);
        g.setFont(F_TITLE);
        glowTitle(g, "FSHESA", 74, 240);
        glowTitle(g, "KOZMIKE", 74, 322);
        g.setFont(F_MED);
        g.setColor(Sprites.ORANGE);
        g.drawString("S P A C E   V A C U U M   C L E A N E R", 80, 364);
        g.setFont(F_TEXT);
        g.setColor(new Color(200, 215, 235));
        g.drawString("Një lojë 2D e krijuar në Java nga", 80, 404);
        g.setFont(F_TEXT_B);
        g.setColor(Sprites.WHITE);
        g.drawString(PLAYER + "  ·  Kolegji AAB", 80, 430);

        // Udhëzimet
        int px = 80, py = 470;
        panel(g, px, py, 460, 176);
        g.setFont(F_SMALL);
        g.setColor(Sprites.CYAN);
        g.drawString("KONTROLLET", px + 16, py + 24);
        String[][] rows = {
                {"W / ↑", "Motori (thrust)"},
                {"A D / ← →", "Rrotullim 360°"},
                {"S / ↓", "Frenim"},
                {"SPACE", "Thithja (mbaje të shtypur)"},
                {"P · M", "Pauzë · Zëri"},
        };
        for (int i = 0; i < rows.length; i++) {
            int ry = py + 50 + i * 25;
            keycap(g, px + 16, ry - 16, rows[i][0]);
            g.setFont(F_TEXT);
            g.setColor(new Color(210, 222, 240));
            g.drawString(rows[i][1], px + 170, ry);
        }

        // Rekordet
        int hx = 580, hy = 470;
        panel(g, hx, hy, 270, 176);
        g.setFont(F_SMALL);
        g.setColor(Sprites.YELLOW);
        g.drawString("REKORDET", hx + 16, hy + 24);
        List<HighScores.Entry> list = scores.list();
        if (list.isEmpty()) {
            g.setColor(Sprites.DIM);
            g.drawString("Ende asnjë rekord.", hx + 16, hy + 56);
            g.drawString("Bëhu i pari!", hx + 16, hy + 76);
        }
        for (int i = 0; i < list.size(); i++) {
            HighScores.Entry e = list.get(i);
            int ry = hy + 54 + i * 24;
            g.setColor(i == 0 ? Sprites.YELLOW : Sprites.WHITE);
            String nm = e.name().length() > 12 ? e.name().substring(0, 12) : e.name();
            g.drawString((i + 1) + ". " + nm, hx + 16, ry);
            String s = String.valueOf(e.score());
            g.drawString(s, hx + 254 - g.getFontMetrics().stringWidth(s), ry);
        }

        if ((tick / 30) % 2 == 0) {
            g.setFont(F_MED);
            glowText(g, "SHTYP ENTER PËR TË FILLUAR", W / 2.0 + 20, H - 26, Sprites.CYAN);
        }
    }

    private void renderPause(Graphics2D g) {
        dim(g, 150);
        g.setFont(F_BIG);
        glowText(g, "PAUZË", W / 2.0, H / 2.0 - 20, Sprites.CYAN);
        g.setFont(F_TEXT);
        g.setColor(Sprites.WHITE);
        drawCentered(g, "P – vazhdo     ·     Q – menyja kryesore     ·     M – zëri", W / 2.0, H / 2.0 + 30);
    }

    private void renderLevelDone(Graphics2D g) {
        dim(g, Math.min(160, stateTimer * 4));
        int w = 560, h = 330, x = W / 2 - w / 2, y = H / 2 - h / 2;
        panel(g, x, y, w, h);
        g.setFont(F_BIG);
        glowText(g, "NIVELI " + level + " U KRYE!", W / 2.0, y + 62, Sprites.GREEN);
        g.setFont(F_TEXT);
        g.setColor(new Color(200, 215, 235));
        drawCentered(g, "Orbita është më e pastër. Bravo, Agim!", W / 2.0, y + 96);
        String[][] rows = {
                {"Mbeturina të mbledhura", String.valueOf(levelStats[0])},
                {"Satelitë të shpëtuar  " + satellitesSaved + "/" + satellitesTotal + "  × 500", "+" + levelStats[1]},
                {"Mbrojtja e mbetur × 100", "+" + levelStats[2]},
                {"Riciklimi i thesit", "+" + levelStats[3]},
        };
        int shown = Math.min(rows.length, stateTimer / 15);
        g.setFont(F_HUD);
        for (int i = 0; i < shown; i++) {
            int ry = y + 140 + i * 32;
            g.setColor(Sprites.WHITE);
            g.drawString(rows[i][0], x + 40, ry);
            g.setColor(Sprites.YELLOW);
            g.drawString(rows[i][1], x + w - 40 - g.getFontMetrics().stringWidth(rows[i][1]), ry);
        }
        if (stateTimer > 70) {
            g.setFont(F_MED);
            g.setColor(Sprites.CYAN);
            drawCentered(g, "PIKËT: " + score, W / 2.0, y + 286);
        }
        if (stateTimer > 45 && (tick / 30) % 2 == 0) {
            g.setFont(F_HUD);
            g.setColor(Sprites.WHITE);
            drawCentered(g, "ENTER – NIVELI " + (level + 1), W / 2.0, y + h + 34);
        }
    }

    private void renderGameOver(Graphics2D g) {
        dim(g, Math.min(170, stateTimer * 3));
        int w = 600, h = enteringName ? 300 : 360, x = W / 2 - w / 2, y = H / 2 - h / 2;
        panel(g, x, y, w, h);
        g.setFont(F_BIG);
        glowText(g, "LOJA MBAROI", W / 2.0, y + 62, Sprites.ORANGE);
        g.setFont(F_TEXT);
        g.setColor(new Color(200, 215, 235));
        drawCentered(g, gameOverReason, W / 2.0, y + 98);
        g.setFont(F_MED);
        g.setColor(Sprites.WHITE);
        drawCentered(g, "PIKËT: " + score + "    ·    NIVELI: " + level, W / 2.0, y + 142);

        if (enteringName) {
            g.setFont(F_MED);
            g.setColor(Sprites.YELLOW);
            drawCentered(g, "REKORD I RI! Shkruaj emrin:", W / 2.0, y + 190);
            String name = nameEntry + ((tick / 20) % 2 == 0 ? "_" : " ");
            g.setColor(new Color(8, 14, 32));
            g.fill(new RoundRectangle2D.Double(W / 2.0 - 180, y + 206, 360, 44, 10, 10));
            g.setColor(Sprites.CYAN);
            g.draw(new RoundRectangle2D.Double(W / 2.0 - 180, y + 206, 360, 44, 10, 10));
            g.setFont(F_BIG);
            g.setColor(Sprites.WHITE);
            drawCentered(g, name, W / 2.0, y + 241);
            g.setFont(F_SMALL);
            g.setColor(Sprites.DIM);
            drawCentered(g, "ENTER – ruaj", W / 2.0, y + 278);
        } else {
            g.setFont(F_SMALL);
            g.setColor(Sprites.YELLOW);
            drawCentered(g, "REKORDET", W / 2.0, y + 184);
            List<HighScores.Entry> list = scores.list();
            g.setFont(F_HUD);
            for (int i = 0; i < list.size(); i++) {
                HighScores.Entry e = list.get(i);
                g.setColor(e.score() == score && newRecord ? Sprites.YELLOW : Sprites.WHITE);
                String line = String.format("%d. %-14s %7d   niv. %d", i + 1, e.name(), e.score(), e.level());
                drawCentered(g, line, W / 2.0, y + 212 + i * 24);
            }
            if (stateTimer > 45 && (tick / 30) % 2 == 0) {
                g.setFont(F_HUD);
                g.setColor(Sprites.CYAN);
                drawCentered(g, "ENTER – menyja kryesore", W / 2.0, y + h + 34);
            }
        }
    }

    // ------------------------------------------------------------------
    //  Ndihmës për vizatim
    // ------------------------------------------------------------------
    /** Panel sci-fi: sfond i errët, kornizë cian dhe cepa të theksuar. */
    private void panel(Graphics2D g, double x, double y, double w, double h) {
        g.setColor(Sprites.PANEL);
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        g.setColor(new Color(61, 224, 255, 70));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        g.setColor(Sprites.CYAN);
        g.setStroke(new BasicStroke(2f));
        int c = 12;
        g.drawLine((int) x, (int) (y + c), (int) x, (int) y + 4);
        g.drawLine((int) x + 4, (int) y, (int) (x + c), (int) y);
        g.drawLine((int) (x + w), (int) (y + h - c), (int) (x + w), (int) (y + h - 4));
        g.drawLine((int) (x + w - 4), (int) (y + h), (int) (x + w - c), (int) (y + h));
        g.setStroke(new BasicStroke(1f));
    }

    private void bar(Graphics2D g, int x, int y, int w, int h, double value, Color c, int segments) {
        value = Math.max(0, Math.min(1, value));
        g.setColor(new Color(30, 40, 60));
        g.fillRect(x, y, w, h);
        int segW = w / segments;
        int filled = (int) Math.ceil(value * segments);
        for (int i = 0; i < segments; i++) {
            if (i < filled) {
                float shade = 0.6f + 0.4f * i / segments;
                g.setColor(new Color((int) (c.getRed() * shade), (int) (c.getGreen() * shade), (int) (c.getBlue() * shade)));
                g.fillRect(x + i * segW + 1, y + 1, segW - 2, h - 2);
            }
        }
    }

    private void effectChip(Graphics2D g, int x, int y, String text, Color c) {
        g.setFont(F_SMALL);
        int w = g.getFontMetrics().stringWidth(text) + 24;
        g.setColor(Sprites.PANEL);
        g.fill(new RoundRectangle2D.Double(x, y, w, 24, 12, 12));
        g.setColor(c);
        g.draw(new RoundRectangle2D.Double(x, y, w, 24, 12, 12));
        g.drawString(text, x + 12, y + 17);
    }

    private void keycap(Graphics2D g, int x, int y, String label) {
        g.setFont(F_SMALL);
        // Shigjetat vizatohen si trekëndësha (jo të gjitha fontet kanë simbolet ← ↑ → ↓)
        String[] parts = label.split(" ");
        int cx = x;
        for (String p : parts) {
            if (p.equals("/") || p.equals("·")) {
                g.setColor(Sprites.DIM);
                g.drawString(p, cx + 2, y + 16);
                cx += 16;
                continue;
            }
            boolean isArrow = p.equals("↑") || p.equals("↓") || p.equals("←") || p.equals("→");
            int w = isArrow ? 24 : g.getFontMetrics().stringWidth(p) + 16;
            g.setColor(new Color(30, 44, 70));
            g.fill(new RoundRectangle2D.Double(cx, y, w, 22, 6, 6));
            g.setColor(new Color(61, 224, 255, 140));
            g.draw(new RoundRectangle2D.Double(cx, y, w, 22, 6, 6));
            g.setColor(Sprites.WHITE);
            if (isArrow) {
                double rot = switch (p) {
                    case "↑" -> -Math.PI / 2;
                    case "↓" -> Math.PI / 2;
                    case "←" -> Math.PI;
                    default -> 0;
                };
                AffineTransform old = g.getTransform();
                g.translate(cx + w / 2.0, y + 11);
                g.rotate(rot);
                Path2D tri = new Path2D.Double();
                tri.moveTo(6, 0);
                tri.lineTo(-4, -5);
                tri.lineTo(-4, 5);
                tri.closePath();
                g.fill(tri);
                g.setTransform(old);
            } else {
                g.drawString(p, cx + 8, y + 16);
            }
            cx += w + 6;
        }
    }

    private void dim(Graphics2D g, int alpha) {
        g.setColor(new Color(2, 4, 12, Math.max(0, Math.min(255, alpha))));
        g.fillRect(0, 0, W, H);
    }

    private void drawCentered(Graphics2D g, String s, double cx, double y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (int) (cx - fm.stringWidth(s) / 2.0), (int) y);
    }

    private void glowText(Graphics2D g, String s, double cx, double y, Color c) {
        FontMetrics fm = g.getFontMetrics();
        int x = (int) (cx - fm.stringWidth(s) / 2.0);
        Composite oc = g.getComposite();
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 50));
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dy = -2; dy <= 2; dy += 2) {
                g.drawString(s, x + dx, (int) y + dy);
            }
        }
        g.setComposite(oc);
        g.setColor(new Color(0, 0, 0, 150));
        g.drawString(s, x + 2, (int) y + 2);
        g.setColor(c);
        g.drawString(s, x, (int) y);
    }

    private void glowTitle(Graphics2D g, String s, int x, int y) {
        g.setColor(new Color(61, 224, 255, 40));
        for (int d = 6; d > 0; d -= 2) {
            g.drawString(s, x - d, y);
            g.drawString(s, x + d, y);
            g.drawString(s, x, y - d);
            g.drawString(s, x, y + d);
        }
        FontMetrics fm = g.getFontMetrics();
        g.setPaint(new GradientPaint(0, y - fm.getAscent(), new Color(0xE6FCFF), 0, y, Sprites.CYAN));
        g.drawString(s, x, y);
    }
}
