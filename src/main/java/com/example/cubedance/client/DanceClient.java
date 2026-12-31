package com.example.cubedance.client;

import com.example.cubedance.Dance;
import com.example.cubedance.DanceMod;
import com.example.cubedance.Dances;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public final class DanceClient implements ClientModInitializer {
    static final class Dancer {
        final Dance dance;
        int age;
        DanceSound sound;
        boolean seen;

        Dancer(Dance dance, int age) {
            this.dance = dance;
            this.age = age;
        }
    }

    private static final Map<UUID, Dancer> DANCERS = new HashMap<>();
    static DanceConfig config;
    static KeyBinding menuKey;
    private static KeyBinding stopKey;
    private static final List<KeyBinding> QUICK_KEYS = new ArrayList<>();
    private static final List<Dance> QUICK_DANCES = new ArrayList<>();

    private static ClientWorld lastWorld;
    private static Vec3d startPos;
    private static Perspective previousPerspective;

    @Override
    public void onInitializeClient() {
        config = DanceConfig.load();
        menuKey = key("key.cubedance.menu", GLFW.GLFW_KEY_H);
        stopKey = key("key.cubedance.stop", GLFW.GLFW_KEY_X);
        for (Dance dance : Dances.all()) {
            QUICK_DANCES.add(dance);
            // Unbound by default so they never clash with other mods.
            QUICK_KEYS.add(key("key.cubedance.quick." + dance.id.getPath(), InputUtil.UNKNOWN_KEY.getCode()));
        }

        ClientPlayNetworking.registerGlobalReceiver(DanceMod.STATE, (client, handler, buf, sender) -> {
            UUID uuid = buf.readUuid();
            String name = buf.readString(128);
            int elapsed = buf.readVarInt();
            client.execute(() -> receive(client, uuid, name, elapsed));
        });

        ClientTickEvents.END_CLIENT_TICK.register(DanceClient::tick);
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding(name, InputUtil.Type.KEYSYM, code, "key.categories.cubedance"));
    }

    private static void receive(MinecraftClient client, UUID uuid, String name, int elapsed) {
        if (client.player == null || uuid.equals(client.player.getUuid())) {
            return;
        }
        checkWorld(client); // so a fresh world does not wipe this state on the next tick
        remove(client, uuid);
        Identifier id = name.isEmpty() ? null : Identifier.tryParse(name);
        Dance dance = id == null ? null : Dances.get(id);
        if (dance != null) {
            DANCERS.put(uuid, new Dancer(dance, elapsed));
        }
    }

    static boolean isDancing() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        return player != null && DANCERS.containsKey(player.getUuid());
    }

    static void start(Dance dance) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || !player.isAlive() || player.isSpectator() || player.hasVehicle()) {
            return;
        }
        remove(client, player.getUuid());
        DANCERS.put(player.getUuid(), new Dancer(dance, 0));
        startPos = player.getPos();
        if (config.autoThirdPerson && client.options.getPerspective() == Perspective.FIRST_PERSON) {
            previousPerspective = Perspective.FIRST_PERSON;
            client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        }
        if (!sendRequest(dance.id.toString())) {
            player.sendMessage(new TranslatableText("message.cubedance.local_only"), true);
        }
    }

    static void stop() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && isDancing()) {
            remove(client, client.player.getUuid());
            sendRequest("");
        }
        restorePerspective(client);
    }

    private static void restorePerspective(MinecraftClient client) {
        if (previousPerspective != null) {
            client.options.setPerspective(previousPerspective);
            previousPerspective = null;
        }
    }

    private static boolean sendRequest(String dance) {
        if (!ClientPlayNetworking.canSend(DanceMod.REQUEST)) {
            return false;
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(dance);
        ClientPlayNetworking.send(DanceMod.REQUEST, buf);
        return true;
    }

    private static void remove(MinecraftClient client, UUID uuid) {
        Dancer old = DANCERS.remove(uuid);
        if (old != null && old.sound != null) {
            client.getSoundManager().stop(old.sound);
        }
    }

    private static void checkWorld(MinecraftClient client) {
        if (client.world != lastWorld) {
            // Disconnect, respawn or dimension change.
            for (Dancer d : DANCERS.values()) {
                if (d.sound != null) {
                    client.getSoundManager().stop(d.sound);
                }
            }
            if (client.world != null && client.player != null && isDancing()) {
                sendRequest("");
            }
            DANCERS.clear();
            restorePerspective(client);
            lastWorld = client.world;
        }
    }

    private static void tick(MinecraftClient client) {
        checkWorld(client);
        if (client.world == null || client.player == null) {
            return;
        }

        while (menuKey.wasPressed()) {
            if (isDancing()) {
                stop();
            } else if (client.currentScreen == null) {
                client.openScreen(new DanceScreen());
            }
        }
        while (stopKey.wasPressed()) {
            stop();
        }
        for (int i = 0; i < QUICK_KEYS.size(); i++) {
            while (QUICK_KEYS.get(i).wasPressed()) {
                start(QUICK_DANCES.get(i));
            }
        }

        if (client.isPaused()) {
            return;
        }
        if (isDancing() && shouldInterrupt(client.player)) {
            stop();
        }

        Iterator<Map.Entry<UUID, Dancer>> it = DANCERS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Dancer> entry = it.next();
            Dancer dancer = entry.getValue();
            dancer.age++;
            PlayerEntity entity = client.world.getPlayerByUuid(entry.getKey());
            if (entity == null) {
                // Left view range. The server resends the state if they come back.
                if (dancer.seen) {
                    if (dancer.sound != null) {
                        client.getSoundManager().stop(dancer.sound);
                    }
                    it.remove();
                }
                continue;
            }
            dancer.seen = true;
            if (dancer.sound == null) {
                dancer.sound = new DanceSound(dancer.dance.sound, entity);
                client.getSoundManager().play(dancer.sound);
            }
        }
    }

    private static boolean shouldInterrupt(ClientPlayerEntity player) {
        return !player.isAlive() || player.isSneaking() || player.hasVehicle() || player.isFallFlying()
                || player.getPos().squaredDistanceTo(startPos) > 0.5;
    }

    /** Null when the player is not dancing. */
    public static Dance danceOf(UUID uuid) {
        Dancer d = DANCERS.get(uuid);
        return d == null ? null : d.dance;
    }

    public static float ticksOf(UUID uuid, float tickDelta) {
        Dancer d = DANCERS.get(uuid);
        return d == null ? 0 : d.age + tickDelta;
    }
}
