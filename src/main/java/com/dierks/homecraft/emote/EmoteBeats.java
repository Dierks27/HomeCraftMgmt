package com.dierks.homecraft.emote;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.util.Vector;

/** What is heard and seen with each move, by its ticks: a small sound, and a few sparkles, hearts or notes. */
final class EmoteBeats {

    private EmoteBeats() {
    }

    /** The move is at another tick. */
    static void beat(Emotes all, EmoteAct a) {
        int m = a.m;
        switch (a.emote) {
            case FLEX -> {
                if (m == 11 || m == 19 || m == 27) {
                    a.sound(Sound.ENTITY_ARMOR_STAND_HIT, 0.4, 0.7);
                    a.sound(Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 0.6, m == 11 ? 1.0 : m == 19 ? 1.2 : 1.5);
                    // one glint, beside the fist and never on it: the muscle is what there is to see
                    int side = m == 27 ? -1 : 1;
                    a.glitter(Particle.WAX_OFF, a.at(side * 0.95, 2.0, 0), 2, 0.07, 0.12, 0.05, 0);
                    a.swing(true);
                }
            }
            case CHEER -> {
                if (m == 9) {
                    a.sound(Sound.ENTITY_VILLAGER_CELEBRATE, 0.6, 1.4);
                    a.sound(Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.35, 1.3);
                }
                if (m == 9 || m == 17 || m == 25) {
                    a.glitter(Particle.HAPPY_VILLAGER, a.at(0, 2.35, 0), 3, 0.5, 0.2, 0.3, 0);
                    a.glitter(Particle.FIREWORK, a.at(0, 2.7, 0), 4, 0.5, 0.1, 0.3, 0.03); // over the head, not before the face
                    a.swing(true);
                }
            }
            case KISS -> {
                if (m == 16) {
                    a.sound(Sound.ENTITY_ITEM_PICKUP, 0.5, 1.8); // a pop
                    all.heart(a);
                    a.swing(false);
                }
            }
            case WAVE -> {
                if (m == 10 || m == 18 || m == 26) {
                    a.sound(Sound.BLOCK_WOOL_HIT, 0.3, 1.8);
                    a.swing(false);
                }
                if (m == 10) {
                    a.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, 0.35, 1.6);
                    a.glitter(Particle.WAX_OFF, a.at(0.75, 2.15, 0.1), 3, 0.1, 0.1, 0.1, 0);
                }
            }
            case CLAP -> {
                if (m >= 10 && m <= 42 && (m - 10) % 8 == 0) { // a tick later than the hands are told to: so they are seen to meet
                    a.sound(Sound.ENTITY_PLAYER_ATTACK_NODAMAGE, 0.4, 1.9);
                    a.sound(Sound.BLOCK_WOODEN_BUTTON_CLICK_ON, 0.3, 1.5);
                    a.glitter(Particle.WAX_OFF, a.at(m % 16 == 2 ? 0.45 : -0.45, 1.5, 0.5), 1, 0.06, 0.1, 0.05, 0); // it flies off
                    a.swing(true);
                }
            }
            case BOW, CURTSY -> {
                if (m == 18 || m == 22) {
                    a.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5, m == 18 ? 1.0 : 1.5);
                }
                if (m == 20) {
                    a.glitter(Particle.WAX_OFF, a.at(0, 1.0, 0.7), 6, 0.35, 0.3, 0.2, 0);
                }
            }
            case TWIRL -> {
                if (m >= 14 && m <= 42 && m % 4 == 2) {
                    a.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, 0.4, 0.8 + (m - 14) * 0.04);
                    double r = Math.toRadians(m * 30);
                    a.glitter(Particle.END_ROD, a.at(Math.cos(r) * 0.8, 0.25 + (m - 14) * 0.03, Math.sin(r) * 0.8), 2, 0.05, 0.05,
                            0.05, 0.01);
                    a.glitter(Particle.END_ROD, a.at(-Math.cos(r) * 0.8, 0.25 + (m - 14) * 0.03, -Math.sin(r) * 0.8), 2, 0.05,
                            0.05, 0.05, 0.01);
                }
            }
            case DANCE -> {
                if (m >= 6 && m <= 66 && m % 6 == 0) {
                    int beat = m / 6;
                    a.sound(Sound.BLOCK_NOTE_BLOCK_BASS, 0.5, beat % 2 == 0 ? 0.8 : 1.2);
                    a.sound(Sound.BLOCK_NOTE_BLOCK_HAT, 0.35, 1.2);
                    if (beat % 2 == 1) {
                        a.sound(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, 0.4, beat % 4 == 1 ? 1.0 : 1.5);
                        a.glitter(Particle.NOTE, a.at(beat % 4 == 1 ? 0.7 : -0.7, 2.1, 0), 1, 0.05, 0.05, 0.05, 1);
                        a.swing(beat % 4 == 1);
                    }
                }
            }
            case LAUGH -> {
                if (m == 7 || m == 13 || m == 19 || m == 28 || m == 34 || m == 40) {
                    a.sound(Sound.ENTITY_VILLAGER_YES, 0.5, m < 20 ? 1.6 : 1.8);
                    a.swing(false);
                }
                if (m == 29 || m == 35 || m == 41) { // a hand on the knee
                    a.sound(Sound.ENTITY_PLAYER_ATTACK_NODAMAGE, 0.3, 1.3);
                }
            }
            case FIVE -> {
                if (m == 9) {
                    Location mid = middle(a, 1.6);
                    if (first(a)) {
                        a.sound(Sound.ENTITY_PLAYER_ATTACK_NODAMAGE, 0.8, 1.6);
                        a.sound(Sound.BLOCK_NOTE_BLOCK_BELL, 0.6, 1.6);
                        // stars that are gone in half a second: it is right before the eyes of both
                        all.everybody(a, Particle.CRIT, mid, 12, 0.08, 0.08, 0.08, 0.35);
                    }
                    a.swing(false);
                }
            }
            case HUG -> {
                if (m == 18 && first(a)) {
                    a.sound(Sound.ENTITY_CAT_PURR, 0.6, 1.2);
                    a.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, 0.4, 1.4);
                }
                if ((m == 18 || m == 26) && first(a)) {
                    all.everybody(a, Particle.HEART, middle(a, 2.15), 2, 0.25, 0.1, 0.25, 0);
                    a.swing(true);
                }
            }
            case SNUG -> {
                if (m == 17) {
                    a.sound(Sound.ENTITY_CAT_PURR, 0.5, 1.3);
                }
                if (m == 17 || m == 27) {
                    a.glitter(Particle.HEART, a.at(m == 17 ? 0.35 : -0.35, 2.25, 0), 1, 0.05, 0.05, 0.05, 0);
                }
            }
            case CATCH -> {
                if (m == 8) {
                    a.glitter(Particle.HEART, a.at(0.1, 1.5, 0.5), 2, 0.15, 0.15, 0.1, 0);
                    a.swing(false);
                }
                if (m == 14) {
                    a.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5, 1.8);
                    a.glitter(Particle.HEART, a.at(0, 2.1, 0), 3, 0.3, 0.1, 0.3, 0);
                }
            }
        }
    }

    /** Of two, one makes the noise. */
    private static boolean first(EmoteAct a) {
        return a.pair == null || a.pair.one == a;
    }

    /** Between the two of them, or before whoever is alone. */
    private static Location middle(EmoteAct a, double high) {
        if (a.pair == null) {
            return a.at(0, high, 0.1);
        }
        EmoteAct o = a.pair.not(a);
        if (a.player == null || o.player == null) { // one of ours came all the way
            EmoteAct stays = a.player == null ? o : a;
            EmoteAct came = stays == a ? o : a;
            Vector way = came.stands.toVector().subtract(stays.stands.toVector()).setY(0);
            double d = Pairs.apart(a.emote) * Body.PX * (a.size + o.size) / 4;
            return stays.stands.clone().add(way.lengthSquared() < 0.01 ? stays.ahead() : way.normalize().multiply(d))
                    .add(0, high * (a.size + o.size) / 2, 0);
        }
        return a.stands.clone().add(o.stands).multiply(0.5).add(0, high * (a.size + o.size) / 2, 0);
    }
}
