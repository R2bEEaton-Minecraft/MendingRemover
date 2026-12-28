package com.samxel.mendingremover.selftest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.trading.Merchant;

import java.lang.reflect.Modifier;
import java.util.Arrays;

/** The parts of the self test that differ between Minecraft versions: Forge 1.20.1 and 1.20.4.
 *
 * The build plugin cannot target 1.20.4, so the two calls that changed there are made by reflection. Class names
 * are the official ones at runtime in both versions. */
final class Compat {

    private Compat() {
    }

    static ResourceLocation lootId(String path) {
        return new ResourceLocation("mrtest", path);
    }

    static boolean rebalanceEnabled(MinecraftServer server) {
        // the runner enables the pack for this scenario; if it did not load, the Mending check below fails
        return "rebalance".equals(System.getProperty("mr.scenario"));
    }

    static int villagerTypes() {
        return BuiltInRegistries.VILLAGER_TYPE.size();
    }

    static Merchant librarian(ServerLevel level, int type, int villagerLevel) {
        VillagerType villagerType = BuiltInRegistries.VILLAGER_TYPE.byId(type);
        Villager v = EntityType.VILLAGER.create(level);
        v.setPos(0.5, 200, 0.5);
        v.setVillagerData(new VillagerData(villagerType, VillagerProfession.LIBRARIAN, villagerLevel));
        return v;
    }

    static int swampType(ServerLevel level) {
        return BuiltInRegistries.VILLAGER_TYPE.getId(VillagerType.SWAMP);
    }

    /** The real login path: placeNewPlayer restores the saved player data itself in these versions. */
    static Joined join(MinecraftServer server, ServerLevel level, GameProfile profile) {
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        ServerPlayer player;
        if (!exists("net.minecraft.server.network.CommonListenerCookie")) {
            player = new ServerPlayer(server, level, profile);
            server.getPlayerList().placeNewPlayer(connection, player);
        } else {
            player = join1204(server, level, profile, connection);
        }
        return new Joined(player, channel);
    }

    private static boolean exists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** From 1.20.2 the channel carries the protocol, which the game listener checks. A mock has to set it itself. */
    @SuppressWarnings("unchecked")
    private static void setPlayProtocol(io.netty.channel.Channel channel) throws ReflectiveOperationException {
        Class<?> protocols = Class.forName("net.minecraft.network.ConnectionProtocol");
        Object play = Arrays.stream(protocols.getEnumConstants()).filter(c -> ((Enum<?>) c).name().equals("PLAY")).findFirst().orElseThrow();
        for (PacketFlow flow : PacketFlow.values()) {
            for (var method : protocols.getMethods()) {
                if (Arrays.equals(method.getParameterTypes(), new Class<?>[] {PacketFlow.class})
                        && method.getReturnType().getName().endsWith("$CodecData")) {
                    String key = flow == PacketFlow.SERVERBOUND ? "serverbound_protocol" : "clientbound_protocol";
                    channel.attr(io.netty.util.AttributeKey.<Object>valueOf(key)).set(method.invoke(play, flow));
                }
            }
        }
    }

    private static ServerPlayer join1204(MinecraftServer server, ServerLevel level, GameProfile profile, Connection connection) {
        try {
            setPlayProtocol(connection.channel());
            Class<?> cookieType = Class.forName("net.minecraft.server.network.CommonListenerCookie");
            Object cookie = null;
            for (var method : cookieType.getDeclaredMethods()) {
                if (Modifier.isStatic(method.getModifiers()) && method.getReturnType() == cookieType
                        && Arrays.equals(method.getParameterTypes(), new Class<?>[] {GameProfile.class})) {
                    cookie = method.invoke(null, profile);
                }
            }
            ServerPlayer player = null;
            for (var constructor : ServerPlayer.class.getConstructors()) {
                if (constructor.getParameterCount() == 4) {
                    Object information = null;
                    for (var component : cookieType.getRecordComponents()) {
                        if (component.getType() == constructor.getParameterTypes()[3]) {
                            information = component.getAccessor().invoke(cookie);
                        }
                    }
                    player = (ServerPlayer) constructor.newInstance(server, level, profile, information);
                }
            }
            for (var method : server.getPlayerList().getClass().getMethods()) {
                if (Arrays.equals(method.getParameterTypes(), new Class<?>[] {Connection.class, ServerPlayer.class, cookieType})) {
                    method.invoke(server.getPlayerList(), connection, player, cookie);
                    return player;
                }
            }
            throw new IllegalStateException("placeNewPlayer not found");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    record Joined(ServerPlayer player, EmbeddedChannel channel) {
    }
}
