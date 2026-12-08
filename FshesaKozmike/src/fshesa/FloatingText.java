package fshesa;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/** Tekst i vogël që ngrihet dhe zbehet (p.sh. "+30" kur kap një mbeturinë). */
public class FloatingText {

    private static final Font FONT = new Font(Font.MONOSPACED, Font.BOLD, 18);

    double x, y;
    final String text;
    final Color color;
    int life;
    final int maxLife;

    public FloatingText(double x, double y, String text, Color color, int life) {
        this.x = x;
        this.y = y;
        this.text = text;
        this.color = color;
        this.life = life;
        this.maxLife = life;
    }

    public boolean update() {
        y -= 0.8;
        return --life > 0;
    }

    public void render(Graphics2D g) {
        Composite old = g.getComposite();
        float a = Math.min(1f, life / (float) (maxLife * 0.5));
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
        g.setFont(FONT);
        FontMetrics fm = g.getFontMetrics();
        int tx = (int) x - fm.stringWidth(text) / 2;
        g.setColor(new Color(0, 0, 0, 160));
        g.drawString(text, tx + 2, (int) y + 2);
        g.setColor(color);
        g.drawString(text, tx, (int) y);
        g.setComposite(old);
    }
}
