package com.example.cubedance.client;

import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;

/** Looping music that follows its dancer. */
final class DanceSound extends MovingSoundInstance {
    private final PlayerEntity dancer;

    DanceSound(SoundEvent event, PlayerEntity dancer) {
        super(event, SoundCategory.RECORDS);
        this.dancer = dancer;
        this.repeat = true;
        this.repeatDelay = 0;
        this.volume = DanceClient.config.volume;
        follow();
    }

    private void follow() {
        this.x = dancer.getX();
        this.y = dancer.getY();
        this.z = dancer.getZ();
    }

    @Override
    public void tick() {
        follow();
        this.volume = DanceClient.config.volume;
    }
}
