package rpg.ui;

/** Reveals text one letter at a time, like Undertale's dialogue boxes. */
public class Typewriter {

    private String full = "";
    private int shown;

    public void set(String text) {
        full = text == null ? "" : text;
        shown = 0;
    }

    public void update() {
        if (shown < full.length()) {
            shown++;
        }
    }

    public boolean done() {
        return shown >= full.length();
    }

    public void finish() {
        shown = full.length();
    }

    public String fullText() {
        return full;
    }

    public int shownCount() {
        return shown;
    }
}
