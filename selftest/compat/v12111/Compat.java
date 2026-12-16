package com.samxel.mendingremover.selftest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.loot.LootTable;

/** The parts of the self test that differ between Minecraft versions: this one is for 1.21.11. */
final class Compat {

    private Compat() {
    }

    static ResourceKey<LootTable> lootKey(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("mrtest", path));
    }

    static int villagerTypes() {
        return (int) BuiltInRegistries.VILLAGER_TYPE.size();
    }

    static Merchant librarian(ServerLevel level, int type, int villagerLevel) {
        var holder = level.registryAccess().lookupOrThrow(Registries.VILLAGER_TYPE).listElements().toList().get(type);
        Villager v = (Villager) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("villager"))
                .create(level, EntitySpawnReason.COMMAND);
        v.setPos(0.5, 200, 0.5);
        v.setVillagerData(new VillagerData(holder,
                level.registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION).getOrThrow(VillagerProfession.LIBRARIAN), villagerLevel));
        return v;
    }

    static int swampType(ServerLevel level) {
        var types = level.registryAccess().lookupOrThrow(Registries.VILLAGER_TYPE).listElements().toList();
        for (int i = 0; i < types.size(); i++) {
            if (types.get(i).is(VillagerType.SWAMP)) {
                return i;
            }
        }
        throw new IllegalStateException("no swamp villager type");
    }

    /** The real login path: saved player data is restored, then the player is placed into the world. */
    static Joined join(MinecraftServer server, ServerLevel level, GameProfile profile) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        server.getPlayerList().loadPlayerData(player.nameAndId())
                .ifPresent(tag -> player.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), tag)));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return new Joined(player, channel);
    }

    record Joined(ServerPlayer player, EmbeddedChannel channel) {
    }
}
