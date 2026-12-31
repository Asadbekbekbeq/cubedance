package com.example.cubedance;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class DanceMod implements ModInitializer {
    public static final String ID = "cubedance";
    /** Client to server: [String dance id, or empty to stop]. */
    public static final Identifier REQUEST = new Identifier(ID, "request");
    /** Server to client: [UUID player, String dance id or empty, int ticks elapsed]. */
    public static final Identifier STATE = new Identifier(ID, "state");

    private static final class Active {
        final String dance;
        final int startTick;

        Active(String dance, int startTick) {
            this.dance = dance;
            this.startTick = startTick;
        }
    }

    private final Map<UUID, Active> active = new HashMap<>();

    @Override
    public void onInitialize() {
        Dances.registerDefaults();

        ServerPlayNetworking.registerGlobalReceiver(REQUEST, (server, player, handler, buf, sender) -> {
            String name = buf.readString(128);
            server.execute(() -> handleRequest(server, player, name));
        });

        EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
            Active a = active.get(entity.getUuid());
            if (a != null && entity instanceof ServerPlayerEntity) {
                int elapsed = ((ServerPlayerEntity) entity).server.getTicks() - a.startTick;
                send(viewer, entity.getUuid(), a.dance, elapsed);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (active.remove(handler.player.getUuid()) != null) {
                for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
                    send(other, handler.player.getUuid(), "", 0);
                }
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<UUID> it = active.keySet().iterator();
            while (it.hasNext()) {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(it.next());
                if (player == null || !player.isAlive()) {
                    it.remove();
                    if (player != null) {
                        broadcast(player, "");
                    }
                }
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> active.clear());
    }

    private void handleRequest(MinecraftServer server, ServerPlayerEntity player, String name) {
        if (name.isEmpty()) {
            if (active.remove(player.getUuid()) != null) {
                broadcast(player, "");
            }
            return;
        }
        Identifier id = Identifier.tryParse(name);
        if (id == null || Dances.get(id) == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        active.put(player.getUuid(), new Active(name, server.getTicks()));
        broadcast(player, name);
    }

    /** Tells everyone who can see the player. The dancer's own client already knows. */
    private static void broadcast(ServerPlayerEntity player, String dance) {
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(player)) {
            if (viewer != player) {
                send(viewer, player.getUuid(), dance, 0);
            }
        }
    }

    private static void send(ServerPlayerEntity to, UUID dancer, String dance, int elapsed) {
        if (!ServerPlayNetworking.canSend(to, STATE)) {
            return;
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeUuid(dancer);
        buf.writeString(dance);
        buf.writeVarInt(elapsed);
        ServerPlayNetworking.send(to, STATE, buf);
    }
}
