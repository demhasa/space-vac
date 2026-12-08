package fshesa;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Leximi i tastierës me flamuj boolean.
 *
 * Problemi: keyPressed() kap vetëm tastin e fundit, kështu anija ngec në diagonale.
 * Zgjidhja: çdo tast ruan gjendjen e vet (true/false) dhe update() i lexon të gjithë njëherësh.
 */
public class Input extends KeyAdapter {

    // Flamujt boolean – "volatile" sepse shkruhen nga thread-i i Swing-ut
    // dhe lexohen nga thread-i i game loop-it.
    public volatile boolean up, down, left, right, suck;

    private final Set<Integer> held = new HashSet<>();
    private final ConcurrentLinkedQueue<Integer> presses = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<Character> typed = new ConcurrentLinkedQueue<>();

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        setFlag(code, true);
        // Shtypje "një herë" (pa përsëritjen automatike të tastit)
        if (held.add(code)) {
            presses.add(code);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        setFlag(code, false);
        held.remove(code);
    }

    @Override
    public void keyTyped(KeyEvent e) {
        typed.add(e.getKeyChar());
    }

    private void setFlag(int code, boolean value) {
        switch (code) {
            case KeyEvent.VK_UP, KeyEvent.VK_W -> up = value;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> down = value;
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> left = value;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> right = value;
            case KeyEvent.VK_SPACE -> suck = value;
            default -> { }
        }
    }

    /** Merr shtypjen e radhës (ose null). */
    public Integer pollPress() {
        return presses.poll();
    }

    public Character pollTyped() {
        return typed.poll();
    }

    public void clearTyped() {
        typed.clear();
    }

    /** Për testim pa tastierë. */
    public void inject(int code) {
        presses.add(code);
    }
}
