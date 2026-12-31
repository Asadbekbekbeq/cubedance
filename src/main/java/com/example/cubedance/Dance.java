package com.example.cubedance;

import net.minecraft.item.Item;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class Dance {
    public interface Animator {
        void animate(Pose pose, float beat);
    }

    public final Identifier id;
    public final Item icon;
    public final float bpm;
    public final Animator animator;
    public final SoundEvent sound;

    Dance(Identifier id, Item icon, float bpm, Animator animator) {
        this.id = id;
        this.icon = icon;
        this.bpm = bpm;
        this.animator = animator;
        this.sound = new SoundEvent(id);
    }

    public String translationKey() {
        return "dance." + id.getNamespace() + "." + id.getPath();
    }
}
