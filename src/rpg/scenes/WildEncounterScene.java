package rpg.scenes;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;

import rpg.Game;
import rpg.ui.Art;
import rpg.ui.Sprites;
import rpg.ui.Ui;
import rpg.world.Member;

/** A brief encounter cue between the overworld and a wild battle. */
final class WildEncounterScene extends Scene {

    private static final int DURATION = 36;
    private final MapScene map;
    private final PartyBattleScene battle;
    private final Member cat;

    WildEncounterScene(Game game, MapScene map, PartyBattleScene battle) {
        super(game);
        this.map = map;
        this.battle = battle;
        this.cat = map.save().leader();
    }

    @Override
    public void update() {
        super.update();
        if (ticks >= DURATION) {
            game.setScene(battle);
        }
    }

    @Override
    public void draw(Graphics2D g) {
        if (ticks < 10) {
            map.drawWorld(g);
        }
        g.setColor(new Color(0, 0, 0, Math.min(255, ticks * 26)));
        g.fillRect(0, 0, Game.WIDTH, Game.HEIGHT);

        Graphics2D ink = (Graphics2D) g.create();
        int center = Game.WIDTH / 2;
        if (ticks >= 7 && ticks < 28) {
            float fadeIn = Math.min(1f, (ticks - 7) / 4f);
            float fadeOut = Math.min(1f, (28 - ticks) / 6f);
            float flicker = ticks >= 14 && ticks < 17 ? 0.5f : 1f;
            ink.setComposite(AlphaComposite.SrcOver.derive(fadeIn * fadeOut * flicker));
            if (!Sprites.draw(ink, cat.spriteName(), center, 142, 2, false)) {
                Art.cat(ink, cat.name, cat.cls, center, 142, 3);
            }
        }
        if (ticks >= 16) {
            float fadeIn = Math.min(1f, (ticks - 16) / 5f);
            float fadeOut = Math.min(1f, (DURATION - ticks) / 5f);
            ink.setComposite(AlphaComposite.SrcOver.derive(fadeIn * fadeOut));
            ink.translate(center - 7, 112 + Math.max(0, 26 - ticks));
            ink.scale(2, 2);
            Ui.heart(ink, 0, 0);
        }
        ink.dispose();
    }
}
