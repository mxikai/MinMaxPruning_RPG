package rpg.scenes;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import rpg.party.Cat;
import rpg.party.CatClass;
import rpg.ui.DialogBox;
import rpg.world.GameMap;
import rpg.world.Member;
import rpg.world.PartyData;
import rpg.world.World;

/**
 * What happens when you walk into a door: the inn, shop, blacksmith,
 * training ground, or someone's house. Prices go up in richer cities.
 */
final class Buildings {

    private Buildings() {
    }

    static void enter(MapScene scene, GameMap.Building b) {
        switch (b.type) {
            case 'I': inn(scene); break;
            case 'S': shop(scene); break;
            case 'B': blacksmith(scene); break;
            case 'G': training(scene, false); break;
            default:
                scene.dialog().say("* The door is locked. Someone inside is snoring.");
        }
    }

    private static int city(MapScene s) {
        return Math.max(1, s.map().city);
    }

    // ---- Inn: full heal + stamina, and you wake up here if you lose ------------

    private static void inn(MapScene s) {
        PartyData save = s.save();
        int price = 5 * city(s);
        s.dialog().say("Innkeeper: Welcome, traveler! A warm bed is " + price + " Dabloons.")
                .ask(c -> {
                    if (c != 0) {
                        return;
                    }
                    if (save.dabloons < price) {
                        s.dialog().say("Innkeeper: Oh dear, you're a little short.");
                        return;
                    }
                    save.dabloons -= price;
                    save.healAll();
                    s.setRespawnHere();
                    s.dialog().say("* Zzz... Your whole team is fully rested. HP and stamina restored!",
                            "Innkeeper: If you ever get knocked out, you'll wake up here.");
                }, "Rest (" + price + " Dabloons)", "Leave");
    }

    // ---- Shop ---------------------------------------------------------------------

    private static void shop(MapScene s) {
        PartyData save = s.save();
        String[] items = {"Bread", "EXP Potion", "Party EXP Potion"};
        int[] prices = {city(s) <= 3 ? 25 : 35, 35, 100};

        s.dialog().say("Shopkeeper: What can I get you? (You have " + save.dabloons + " Dabloons.)")
                .ask(c -> {
                    if (c == items.length) {
                        return;
                    }
                    int price = prices[c];
                    int limit = Math.min(99, save.dabloons / price);
                    if (limit == 0) {
                        s.dialog().say("Shopkeeper: Not enough Dabloons, friend.").then(() -> shop(s));
                        return;
                    }
                    s.dialog().say("Buy " + items[c] + "? " + price + " Dabloons each.")
                            .askQuantity(price, limit, quantity -> buyShopItem(s, c, price, quantity));
                }, "Bread (" + prices[0] + "D)  +40% HP",
                        "EXP Potion (35D)  One cat", "Party EXP Potion (100D)  Use now", "Leave");
    }

    private static void buyShopItem(MapScene s, int item, int price, int quantity) {
        if (quantity == 0) {
            shop(s);
            return;
        }

        PartyData save = s.save();
        save.dabloons -= price * quantity;
        if (item == 0) {
            save.bread += quantity;
            s.dialog().say("* Bought Bread x" + quantity + ".").then(() -> shop(s));
        } else if (item == 1) {
            save.expPotions += quantity;
            s.dialog().say("* Bought EXP Potion x" + quantity + ". Press E in the party menu.")
                    .then(() -> shop(s));
        } else {
            List<String> lines = new ArrayList<>();
            lines.add("* Your cats used " + quantity + " Party EXP Potion(s).");
            for (Member cat : save.party) {
                int before = cat.level;
                for (int i = 0; i < quantity; i++) {
                    cat.gainExp(cat.expToNext() / 2);
                }
                if (cat.level > before) {
                    lines.add("* " + cat.name + " grew to level " + cat.level + "!");
                }
            }
            for (Member cat : save.bench) {
                for (int i = 0; i < quantity; i++) {
                    cat.gainExp(cat.expToNext() / 4);
                }
            }
            s.dialog().say(lines.toArray(new String[0])).then(() -> shop(s));
        }
    }
    
    // ---- Blacksmith: weapon +1 ... +5 -----------------------------------------------

    static int upgradeCost(Member m) {
        return 10 + 10 * m.weaponTier;
    }

    private static void blacksmith(MapScene s) {
        PartyData save = s.save();
        List<Member> cats = save.party;
        String[] opts = new String[cats.size() + 1];
        for (int i = 0; i < cats.size(); i++) {
            Member m = cats.get(i);
            opts[i] = m.weaponTier >= 5 ? m.name + "  +5 (max)"
                    : m.name + "  +" + m.weaponTier + " -> +" + (m.weaponTier + 1) + "   " + upgradeCost(m) + "D";
        }
        opts[cats.size()] = "Leave";
        s.dialog().say("Blacksmith: Whose weapon should I sharpen? (You have " + save.dabloons + " Dabloons.)")
                .ask(c -> {
                    if (c >= cats.size()) {
                        return;
                    }
                    Member m = cats.get(c);
                    if (m.weaponTier >= 5) {
                        s.dialog().say("Blacksmith: That one's already perfect.").then(() -> blacksmith(s));
                    } else if (save.dabloons < upgradeCost(m)) {
                        s.dialog().say("Blacksmith: Come back with " + upgradeCost(m) + " Dabloons.")
                                .then(() -> blacksmith(s));
                    } else {
                        save.dabloons -= upgradeCost(m);
                        int oldMax = m.maxHp();
                        m.weaponTier++;
                        m.hp += m.maxHp() - oldMax;
                        s.dialog().say("* CLANG! " + m.name + "'s weapon is now +" + m.weaponTier + ". (+10% attack)")
                                .then(() -> blacksmith(s));
                    }
                }, opts);
    }

    // ---- Training ground: sparring for EXP, class change for you ------------------

    private static final Random RNG = new Random();

    private static void training(MapScene s, boolean paid) {
        PartyData save = s.save();
        int fee = 5 * city(s);
        int cap = World.CITY_MAX_LEVEL[city(s)];
        if (!paid) {
            s.dialog().say("Trainer: A session costs " + fee + " Dabloons. Each spar costs every fighter 5 stamina.",
                    "Trainer: Here you can train up to level " + cap + ".")
                    .ask(c -> {
                        if (c == 0) {
                            if (save.dabloons < fee) {
                                s.dialog().say("Trainer: Come back with " + fee + " Dabloons.");
                            } else {
                                save.dabloons -= fee;
                                training(s, true);
                            }
                        } else if (c == 1) {
                            changeClass(s);
                        }
                    }, "Start a session (" + fee + "D)", "Change your class", "Leave");
            return;
        }
        s.dialog().say("Trainer: Ready when you are!")
                .ask(c -> {
                    if (c == 0) {
                        spar(s, cap);
                    } else if (c == 1) {
                        changeClass(s);
                    }
                }, "Spar!", "Change your class", "Leave");
    }

    private static void spar(MapScene s, int cap) {
        PartyData save = s.save();
        boolean anyoneCanLearn = false;
        for (Member m : save.party) {
            if (m.level < cap) {
                anyoneCanLearn = true;
            }
            if (m.hp > 0 && m.stamina < 5) {
                s.dialog().say("Trainer: " + m.name + " is too tired. Rest at the inn first!");
                return;
            }
        }
        if (!anyoneCanLearn) {
            s.dialog().say("Trainer: Your team has learned all I can teach (level " + cap + "). Try the next city!");
            return;
        }
        int total = 0;
        for (Member m : save.party) {
            total += m.level;
        }
        int lvl = Math.max(World.CITY_MIN_LEVEL[city(s)], Math.min(cap, total / save.party.size()));
        List<String> names = new ArrayList<>(World.CATS.keySet());
        List<Cat> partners = new ArrayList<>();
        for (int i = 0; i < save.party.size(); i++) {
            String n = names.get(RNG.nextInt(names.size()));
            partners.add(World.enemy(n, lvl));
        }
        s.startSparring(partners);
    }

    private static void changeClass(MapScene s) {
        Member me = s.save().player();
        CatClass[] all = CatClass.values();
        String[] opts = new String[all.length + 1];
        for (int i = 0; i < all.length; i++) {
            opts[i] = all[i].label + (all[i] == me.cls ? "  (now)" : "");
        }
        opts[all.length] = "Never mind";
        s.dialog().say("Trainer: Changing class resets you to LEVEL 1, with a starter weapon. Sure?")
                .ask(c -> {
                    if (c >= all.length || all[c] == me.cls) {
                        return;
                    }
                    me.changeClass(all[c]);
                    s.dialog().say("* You are now a level 1 " + all[c].label + "!");
                }, opts);
    }
}
