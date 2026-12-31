package com.example.cubedance;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

/** Dance registry. Call register() during mod initialisation to add more dances. */
public final class Dances {
    private static final Map<Identifier, Dance> ALL = new LinkedHashMap<>();

    public static Dance register(Identifier id, Item icon, float bpm, Dance.Animator animator) {
        Dance dance = new Dance(id, icon, bpm, animator);
        if (ALL.putIfAbsent(id, dance) != null) {
            throw new IllegalStateException("Duplicate dance " + id);
        }
        Registry.register(Registry.SOUND_EVENT, id, dance.sound);
        return dance;
    }

    public static Dance get(Identifier id) {
        return ALL.get(id);
    }

    public static Collection<Dance> all() {
        return new ArrayList<>(ALL.values());
    }

    static void registerDefaults() {
        add("gangnam", Items.SADDLE, 132, Moves::gangnam);
        add("take_the_l", Items.FISHING_ROD, 120, Moves::takeTheL);
        add("floss", Items.STRING, 120, Moves::floss);
        add("orange_justice", Items.GOLDEN_APPLE, 128, Moves::orangeJustice);
        add("shuffle", Items.LEATHER_BOOTS, 128, Moves::shuffle);
        add("funny", Items.SLIME_BALL, 112, Moves::funny);
    }

    private static void add(String name, Item icon, float bpm, Dance.Animator animator) {
        register(new Identifier(DanceMod.ID, name), icon, bpm, animator);
    }
}
