# Fshesa Kozmike – Space Vacuum Cleaner

Një lojë 2D e krijuar në **Java** (Swing + Java 2D), pa asnjë bibliotekë të jashtme.
**Autoret:** Agim Demhasaj | Elvion Hakaj · Kolegji AAB

Orbita e Tokës është mbushur me mbeturina. Ti drejton anijen-fshesë që i thith para se të godasin satelitët.

## Si ta luash

**Mënyra më e shpejtë:** klikoni dy herë `FshesaKozmike.jar` (duhet Java 17 ose më e re).
Ose në terminal:

```
java -jar FshesaKozmike.jar
```

**Nga kodi burimor:**

- Windows: klikoni dy herë `run-windows.bat`
- macOS / Linux: `./run.sh`
- Me dorë:
  ```
  javac -encoding UTF-8 -d out src/fshesa/*.java
  java -cp out fshesa.Main
  ```
  (`-encoding UTF-8` duhet për shkronjat ë dhe ç.)

Në IntelliJ IDEA, NetBeans ose Eclipse: hapni dosjen, shënoni `src` si *Sources Root* dhe ekzekutoni `fshesa.Main`.

## Kontrollet

| Tasti | Veprimi |
|---|---|
| W / ↑ | Motori (thrust) |
| A D / ← → | Rrotullim 360° |
| S / ↓ | Frenim |
| SPACE (mbaje) | Thithja |
| P / ESC | Pauzë |
| M | Zëri on/off |

## Rregullat

- Mblidh mbeturinat e kërkuara për të kaluar nivelin (`NIVELI 1 · 0/18 MBETURINA`).
- Thithja harxhon **baterinë**. **Thasi** ka limit: kur mbushet, shko te **stacioni jeshil i riciklimit** për ta shkarkuar (pikë bonus dhe karikim i baterisë).
- Mbro satelitët **ILIRIA, DARDANIA, ARBËRIA, TEUTA**. Kur një mbeturinë është në kurs përplasjeje me një satelit, shfaqet **RREZIK!**. Çdo përplasje krijon copa të reja (sindroma Kessler).
- Rreziqet: **asteroidë** (nga niveli 1), **vrima të zeza** (nga niveli 2), **re toksike** (nga niveli 3).
- Power-ups: **B** bateri e plotë · **+** mburojë · **M** magnet super · **T** turbo.
- Kombo: mblidh shpejt njëra pas tjetrës për deri në ×5 pikë.
- Rekordet (top 5) ruhen automatikisht.

## Si lidhet kodi me prezantimin

| Slajdi | Ku është në kod |
|---|---|
| 04 – Arkitektura (Swing, Java 2D, javax.sound) | `Main`, `GamePanel` (JFrame, JPanel), `Sound` |
| 05 – Game Loop (60 FPS, `System.nanoTime()`, delta) | `GamePanel.run()` |
| 06 – OOP (abstract `GameObject`, polimorfizëm) | `GameObject` → `VacuumShip`, `SpaceTrash`, `Asteroid`, `PowerUp`, `Satellite`, `BlackHole`, `ToxicCloud`, `RecycleStation`; cikli `for (GameObject o : objects) o.update()` te `Game.updatePlaying()` |
| 07 – Fizika (Pitagora, normalizim, `intersects()`) | `SpaceTrash.pullTo()`, `Game.handleCollisions()` |
| 08 – Grafika (double buffering, sprite sheets, grimca, audio) | `GamePanel` (back buffer), `Sprites` (`getSubimage()` për flakën), `ParticleSystem`, `Sound` |
| 09 – Sfidat (Object Pooling, `Iterator.remove()`, flamuj boolean) | `Pool`, `ParticleSystem.update()`, `Input` |
| 10 – UI/HUD (pikët, thasi, mbrojtja, bateria, miniharta) | `Game.renderHUD()`, `Game.renderMinimap()` |

Të gjitha imazhet dhe tingujt gjenerohen me kod, kështu projekti nuk ka asnjë skedar të jashtëm.

## Struktura

```
src/fshesa/
  Main.java            – hap dritaren (JFrame)
  GamePanel.java       – JPanel, game loop, double buffering
  Game.java            – gjendja, nivelet, përplasjet, HUD, ekranet
  GameObject.java      – klasa abstrakte bazë
  VacuumShip.java      – anija-fshesë
  SpaceTrash.java      – mbeturinat (graviteti i Tokës)
  Asteroid.java, PowerUp.java, Satellite.java
  BlackHole.java, ToxicCloud.java, RecycleStation.java
  ParticleSystem.java, Particle.java, Pool.java
  Sprites.java         – grafika e gjeneruar me Graphics2D
  Sound.java           – tinguj të sintetizuar
  Input.java           – tastiera me flamuj boolean
  Starfield.java, FloatingText.java, HighScores.java
```
