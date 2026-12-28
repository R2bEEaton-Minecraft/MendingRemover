package com.samxel.mendingremover.selftest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.storage.loot.LootTable;

/** The parts of the self test that differ between Minecraft versions: this one is for 1.21.4. */
final class Compat {

    private Compat() {
    }

    static ResourceKey<LootTable> lootKey(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("mrtest", path));
    }

    static int villagerTypes() {
        return BuiltInRegistries.VILLAGER_TYPE.size();
    }

    static Merchant librarian(ServerLevel level, int type, int villagerLevel) {
        VillagerType villagerType = BuiltInRegistries.VILLAGER_TYPE.byId(type);
        Villager v = EntityType.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        v.setPos(0.5, 200, 0.5);
        v.setVillagerData(new VillagerData(villagerType, VillagerProfession.LIBRARIAN, villagerLevel));
        return v;
    }

    static int swampType(ServerLevel level) {
        return BuiltInRegistries.VILLAGER_TYPE.getId(VillagerType.SWAMP);
    }

    /** The real login path: placeNewPlayer restores the saved player data itself in these versions. */
    static Joined join(MinecraftServer server, ServerLevel level, GameProfile profile) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return new Joined(player, channel);
    }

    record Joined(ServerPlayer player, EmbeddedChannel channel) {
    }
}
