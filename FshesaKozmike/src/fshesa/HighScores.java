package fshesa;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Rekordet (top 5) ruhen në një skedar teksti në dosjen e përdoruesit. */
public class HighScores {

    public record Entry(String name, int score, int level) { }

    private static final int MAX = 5;
    private final Path file = Paths.get(System.getProperty("user.home"), ".fshesa-kozmike-rekordet.txt");
    private final List<Entry> entries = new ArrayList<>();

    public HighScores() {
        load();
    }

    private void load() {
        try {
            if (!Files.exists(file)) {
                return;
            }
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] p = line.split(";");
                if (p.length == 3) {
                    entries.add(new Entry(p[0], Integer.parseInt(p[1]), Integer.parseInt(p[2])));
                }
            }
            sort();
        } catch (IOException | NumberFormatException e) {
            entries.clear();
        }
    }

    private void save() {
        List<String> lines = new ArrayList<>();
        for (Entry e : entries) {
            lines.add(e.name() + ";" + e.score() + ";" + e.level());
        }
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // nëse nuk mund të ruhet, loja vazhdon normalisht
        }
    }

    private void sort() {
        entries.sort(Comparator.comparingInt(Entry::score).reversed());
        while (entries.size() > MAX) {
            entries.remove(entries.size() - 1);
        }
    }

    public boolean qualifies(int score) {
        return score > 0 && (entries.size() < MAX || score > entries.get(entries.size() - 1).score());
    }

    public void add(String name, int score, int level) {
        String clean = name.replace(";", "").trim();
        if (clean.isEmpty()) clean = "AGIM";
        entries.add(new Entry(clean, score, level));
        sort();
        save();
    }

    public List<Entry> list() {
        return entries;
    }
}
