package rpg.scenes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.List;

import rpg.Game;
import rpg.party.Cat;
import rpg.party.PartyRules;
import rpg.party.Trait;
import rpg.ui.Art;
import rpg.ui.Sprites;
import rpg.ui.Ui;
import rpg.world.Member;
import rpg.world.PartyData;

/**
 * Press X on the map: see every cat you own and swap who fights.
 *   Up/Down = choose    Z = pick, then Z on another cat to swap them    X = back
 * Any cat can swap between the party and the bench.
 */
public class PartyMenuScene extends Scene {

    private static final int ROWS = 12;

    private final Scene back;
    private final PartyData save;
    private int sel;
    private int swapFrom = -1;
    private int scroll;
    private String note = "";

    public PartyMenuScene(Game game, Scene back) {
        super(game);
        this.back = back;
        this.save = game.save;
    }

    private List<Member> all() {
        return save.all();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int n = all().size();
        if (isUp(e)) {
            sel = (sel + n - 1) % n;
        } else if (isDown(e)) {
            sel = (sel + 1) % n;
        } else if (isCancel(e)) {
            if (swapFrom >= 0) {
                swapFrom = -1;
                note = "";
            } else {
                game.setScene(back);
            }
        } else if (e.getKeyCode() == KeyEvent.VK_B && swapFrom < 0) {
            giveBread(all().get(sel));
        } else if (e.getKeyCode() == KeyEvent.VK_E && swapFrom < 0) {
            giveExpPotion(all().get(sel));
        } else if (isConfirm(e)) {
            if (swapFrom < 0) {
                swapFrom = sel;
                note = "Swap " + all().get(sel).name + " with...?";
            } else {
                swap(swapFrom, sel);
                swapFrom = -1;
            }
        }
        if (sel < scroll) {
            scroll = sel;
        } else if (sel >= scroll + ROWS) {
            scroll = sel - ROWS + 1;
        }
    }

    private void giveBread(Member cat) {
        int maxHp = cat.maxHp();
        if (cat.hp <= 0) {
            note = cat.name + " is knocked out. Rest at an inn to revive them.";
        } else if (cat.hp >= maxHp) {
            note = cat.name + " is already at full HP.";
        } else if (save.bread <= 0) {
            note = "You're out of Bread.";
        } else {
            int healing = (int) Math.round(maxHp * PartyRules.ITEM_HEAL);
            int restored = Math.min(healing, maxHp - cat.hp);
            cat.hp += restored;
            save.bread--;
            note = cat.name + " ate Bread and recovered " + restored + " HP.";
        }
    }

        private void giveExpPotion(Member cat) {
        if (save.expPotions <= 0) {
            note = "You're out of EXP Potions.";
            return;
        }

        save.expPotions--;
        int exp = cat.expToNext() / 2;
        if (cat.gainExp(exp) > 0) {
            note = cat.name + " gained " + exp + " EXP and reached Lv " + cat.level + "!";
        } else {
            note = cat.name + " gained " + exp + " EXP.";
        }
    }

    /** Swap two cats, wherever they are (party or bench). */
    private void swap(int a, int b) {
        if (a == b) {
            note = "";
            return;
        }
        List<Member> cats = all();
        Member ma = cats.get(a);
        Member mb = cats.get(b);
        int activeCount = save.party.size();
        if ((a < activeCount) != (b < activeCount)) {
            Member leaving = a < activeCount ? ma : mb;
            Member joining = a < activeCount ? mb : ma;
            if (leaving.hp > 0 && joining.hp == 0
                    && save.party.stream().noneMatch(cat -> cat != leaving && cat.hp > 0)) {
                note = "Keep at least one cat standing in your party.";
                return;
            }
        }
        set(a, mb);
        set(b, ma);
        note = ma.name + " and " + mb.name + " swapped places.";
    }

    private void set(int i, Member m) {
        if (i < save.party.size()) {
            save.party.set(i, m);
        } else {
            save.bench.set(i - save.party.size(), m);
        }
    }

    @Override
    public void draw(Graphics2D g) {
        g.setColor(new Color(24, 20, 34));
        g.fillRect(0, 0, Game.WIDTH, Game.HEIGHT);
        Ui.text(g, "YOUR CATS", 8, 4, Ui.FONT, Ui.YELLOW);

        String inventory = save.dabloons + " Dabloons   Bread x" + save.bread
                + "   EXP Potions x" + save.expPotions;
        Ui.text(g, inventory, 312 - Ui.width(g, inventory, Ui.SMALL), 6, Ui.SMALL, Color.WHITE);

        // list
        List<Member> list = all();
        Ui.box(g, 4, 18, 130, 196);
        for (int r = 0; r < ROWS && scroll + r < list.size(); r++) {
            int i = scroll + r;
            Member m = list.get(i);
            int y = 24 + r * 15 + (i >= save.party.size() ? 4 : 0);
            if (i == save.party.size() && r > 0) {
                Ui.text(g, "- bench -", 40, y - 8, Ui.SMALL, Ui.GREY);
            }
            Color c = i == swapFrom ? Ui.ORANGE : i == sel ? Ui.YELLOW : Color.WHITE;
            if (i == sel) {
                Ui.heart(g, 10, y + 3);
            }
            Ui.text(g, m.name, 20, y, Ui.SMALL, c);
            Ui.text(g, "Lv" + m.level, 104, y, Ui.SMALL, m.hp > 0 ? Art.classColor(m.cls) : Ui.GREY);
        }
        if (save.party.size() >= list.size()) {
            Ui.text(g, "(Recruit more cats!)", 14, 24 + list.size() * 15 + 6, Ui.SMALL, Ui.GREY);
        }

        // details
        Member m = list.get(sel);
        Cat c = m.toCat();
        Ui.box(g, 140, 18, 176, 196);
        if (!Sprites.draw(g, m.spriteName(), 180, 104, 2, false)) {
            Art.cat(g, m.name, m.cls, 180, 104, 4);
        }
        int x = 222;
        Ui.text(g, m.name, x, 26, Ui.FONT, Color.WHITE);
        Ui.text(g, m.cls.label + "  Lv " + m.level, x, 40, Ui.SMALL, Art.classColor(m.cls));
        Ui.text(g, "EXP " + m.exp + "/" + m.expToNext(), x, 50, Ui.SMALL, Ui.GREY);
        Ui.text(g, "HP " + m.hp + "/" + c.maxHp, x, 62, Ui.SMALL, m.hp > 0 ? Color.WHITE : Ui.RED);
        Ui.bar(g, x, 71, 88, 3, m.hp, c.maxHp, Ui.YELLOW, Ui.RED);
        Ui.text(g, "Stamina " + m.stamina, x, 77, Ui.SMALL, Ui.GREEN);
        Ui.text(g, "ATK " + c.atk + "   DEF " + c.def, x, 89, Ui.SMALL, Color.WHITE);
        Ui.text(g, "SPD " + c.spd + "   Weapon +" + m.weaponTier, x, 99, Ui.SMALL, Color.WHITE);
        Ui.text(g, "Trait: " + m.trait.label, 148, 116, Ui.SMALL, Ui.YELLOW);
        Ui.paragraph(g, traitText(m.trait), 148, 126, 160, Ui.SMALL, Color.WHITE);
        Ui.text(g, "Skill: " + m.cls.skill, 148, 150, Ui.SMALL, Ui.YELLOW);
        Ui.paragraph(g, skillText(m), 148, 160, 160, Ui.SMALL, Color.WHITE);
        boolean active = sel < save.party.size();
        String location = active ? "In your party" : "On the bench";
        Ui.text(g, (m.isPlayer ? "Your cat - " : "") + location, 148, 198, Ui.SMALL,
                active ? Ui.GREEN : Ui.GREY);

        Ui.text(g, note, 8, 217, Ui.SMALL, Ui.ORANGE);
        String controls = swapFrom < 0 ? "Up/Down choose   Z swap   B Bread   E Give EXP Potion   X back"
                : "Up/Down choose   Z confirm swap   X cancel";
        Ui.text(g, controls, 8, 230, Ui.SMALL, Ui.GREY);
    }

    static String traitText(Trait t) {
        switch (t) {
            case STURDY: return "+25% HP, but 15% slower.";
            case SWIFT: return "25% faster, but -15% HP.";
            case FIERCE: return "+25% attack, but -15% defense.";
            case GUARDED: return "+25% defense, but -15% attack.";
            case FOCUSED: return "Class skill +30%, but normal attacks -15%.";
            case LUCKY: return "Dodges 15% of hits, but -10% HP.";
            case SCRAPPY: return "+50% damage below half HP, but -10% HP.";
            default: return "No special trait.";
        }
    }

    static String skillText(Member m) {
        switch (m.cls) {
            case CATALYST: return "Spell: a strong hit that ignores defense.";
            case SWORDSCAT: return "Backstab: huge damage to a target below half HP.";
            case TANK: return "Taunt: bashes EVERY enemy, and they must attack this cat next turn.";
            default: return "Heal: restores HP to one ally.";
        }
    }
}
