package com.samxel.mendingremover.selftest;

import com.samxel.mendingremover.MendingRemoverConfig;
import com.samxel.mendingremover.MendingUtil;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.resources.ResourceKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * In-server behavior checks for MendingRemover. Not shipped in the release jars.
 * Loader independent: the loader specific entrypoint passes in a way to create a (fake) server player.
 * Every result is logged as "SELFTEST PASS|FAIL name" and the run ends with "SELFTEST DONE".
 */
public final class SelfTest {

    private static final Logger LOG = LoggerFactory.getLogger("MendingRemoverSelfTest");

    private int pass;
    private int fail;
    private final boolean hard = !MendingRemoverConfig.foundInChests();

    private void check(String name, boolean ok, String detail) {
        if (ok) {
            pass++;
            LOG.info("SELFTEST PASS {} {}", name, detail);
        } else {
            fail++;
            LOG.error("SELFTEST FAIL {} {}", name, detail);
        }
    }

    /** @param later schedules a runnable after the given number of server ticks (provided by the loader entrypoint) */
    public static void run(MinecraftServer server, BiConsumer<Integer, Runnable> later) {
        SelfTest t = new SelfTest();
        try {
            t.runAll(server, later);
        } catch (Throwable e) {
            LOG.error("SELFTEST FAIL crashed", e);
            t.fail++;
            t.done();
        }
    }

    private void done() {
        LOG.info("SELFTEST DONE mode={} pass={} fail={}", hard ? "hard-removal" : "foundInChests", pass, fail);
    }

    private static ServerPlayer placeMockPlayer(MinecraftServer server, ServerLevel level, GameProfile profile) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        // like the real login: restore the saved player data before the player is placed into the world
        server.getPlayerList().loadPlayerData(player.nameAndId())
                .ifPresent(tag -> player.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), tag)));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return player;
    }

    private static ItemStack mendingBook(HolderLookup.Provider reg, int extraSharpness) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        m.set(ench(reg, Enchantments.MENDING), 1);
        if (extraSharpness > 0) {
            m.set(ench(reg, Enchantments.SHARPNESS), extraSharpness);
        }
        book.set(DataComponents.STORED_ENCHANTMENTS, m.toImmutable());
        return book;
    }

    private static ItemStack sharpnessBook(HolderLookup.Provider reg) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        m.set(ench(reg, Enchantments.SHARPNESS), 3);
        book.set(DataComponents.STORED_ENCHANTMENTS, m.toImmutable());
        return book;
    }

    private static ItemStack tool(HolderLookup.Provider reg, net.minecraft.world.item.Item item, boolean mending, boolean sharp) {
        ItemStack s = new ItemStack(item);
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        if (mending) {
            m.set(ench(reg, Enchantments.MENDING), 1);
        }
        if (sharp) {
            m.set(ench(reg, Enchantments.SHARPNESS), 2);
        }
        s.set(DataComponents.ENCHANTMENTS, m.toImmutable());
        return s;
    }

    private static Holder<Enchantment> ench(HolderLookup.Provider reg, ResourceKey<Enchantment> key) {
        return reg.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static boolean hasMending(ItemStack s) {
        return MendingUtil.hasMendingAny(s);
    }

    private void runAll(MinecraftServer server, BiConsumer<Integer, Runnable> later) throws Exception {
        ServerLevel level = server.overworld();
        HolderLookup.Provider reg = server.registryAccess();
        level.setChunkForced(0, 0, true);
        level.getChunk(0, 0);
        ItemStack vanillaBook = net.minecraft.world.item.enchantment.EnchantmentHelper.createBook(new net.minecraft.world.item.enchantment.EnchantmentInstance(ench(reg, Enchantments.MENDING), 1));
        LOG.info("SELFTEST INFO vanilla createBook components: {}", vanillaBook.getComponentsPatch());
        check("vanilla-created Mending book is recognized", hasMending(vanillaBook), "");
        LOG.info("SELFTEST START mode={}", hard ? "hard-removal" : "foundInChests");

        // A. Mixin target classes load (and so get transformed) without errors.
        for (String cn : List.of("net.minecraft.world.entity.ExperienceOrb", "net.minecraft.world.item.ItemStack",
                "net.minecraft.world.inventory.AnvilMenu", "net.minecraft.world.entity.projectile.FishingHook",
                "net.minecraft.server.level.ServerPlayer", "net.minecraft.world.item.trading.VillagerTrade",
                "net.minecraft.world.item.CreativeModeTab")) {
            try {
                Class.forName(cn);
                check("class-transforms " + cn.substring(cn.lastIndexOf('.') + 1), true, "");
            } catch (Throwable e) {
                check("class-transforms " + cn, false, e.toString());
            }
        }

        // B. Tag: mending is not tradeable, other enchantments still are.
        var enchLookup = reg.lookupOrThrow(Registries.ENCHANTMENT);
        var tradeable = enchLookup.getOrThrow(EnchantmentTags.TRADEABLE);
        boolean mendingInTradeable = tradeable.stream().anyMatch(h -> h.is(Enchantments.MENDING));
        check("tag tradeable excludes mending", !mendingInTradeable, "size=" + tradeable.size());
        check("tag tradeable still has other enchantments", tradeable.size() > 10, "size=" + tradeable.size());

        // C. Librarians never offer Mending.
        int books = 0;
        int mendingOffers = 0;
        int plainBookTrades = 0;
        int offersTotal = 0;
        var typeLookup = reg.lookupOrThrow(Registries.VILLAGER_TYPE);
        var profLookup = reg.lookupOrThrow(Registries.VILLAGER_PROFESSION);
        for (var typeHolder : typeLookup.listElements().toList()) {
            for (int lvl = 1; lvl <= 5; lvl++) {
                for (int rep = 0; rep < 40; rep++) {
                    Villager v = (Villager) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("villager")).create(level, EntitySpawnReason.COMMAND);
                    v.setPos(0.5, 200, 0.5);
                    v.setVillagerData(new VillagerData(typeHolder, profLookup.getOrThrow(VillagerProfession.LIBRARIAN), lvl));
                    for (MerchantOffer o : v.getOffers()) {
                        offersTotal++;
                        ItemStack r = o.getResult();
                        if (r.is(Items.ENCHANTED_BOOK)) {
                            books++;
                            if (hasMending(r)) {
                                mendingOffers++;
                            }
                        } else if (r.is(Items.BOOK)) {
                            plainBookTrades++;
                        }
                    }
                }
            }
        }
        check("librarian offers contain no Mending (" + offersTotal + " offers, " + books + " enchanted books)", mendingOffers == 0 && books > 0,
                "mendingOffers=" + mendingOffers + " plainBookTrades=" + plainBookTrades);

        // C2. Experimental trade rebalance pack: a swamp librarian level 5 trade names Mending directly (not via the tag).
        var tradeLookup = reg.lookupOrThrow(Registries.VILLAGER_TRADE);
        boolean rebalance = tradeLookup.get(ResourceKey.create(Registries.VILLAGER_TRADE, Identifier.withDefaultNamespace("librarian/5/emerald_and_book_swamp_enchanted_book"))).isPresent();
        LOG.info("SELFTEST INFO trade_rebalance data pack enabled: {}", rebalance);
        if (rebalance) {
            int swampBooks = 0;
            int swampMending = 0;
            int swampPlain = 0;
            for (int rep = 0; rep < 200; rep++) {
                Villager v = (Villager) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("villager")).create(level, EntitySpawnReason.COMMAND);
                v.setPos(0.5, 200, 0.5);
                v.setVillagerData(new VillagerData(typeLookup.getOrThrow(VillagerType.SWAMP), profLookup.getOrThrow(VillagerProfession.LIBRARIAN), 5));
                for (MerchantOffer o : v.getOffers()) {
                    ItemStack r = o.getResult();
                    if (r.is(Items.ENCHANTED_BOOK)) {
                        swampBooks++;
                        if (hasMending(r)) {
                            swampMending++;
                        }
                    } else if (r.is(Items.BOOK)) {
                        swampPlain++;
                    }
                }
            }
            check("trade_rebalance: swamp librarian L5 never offers Mending, Mending trade replaced by a Book trade", swampMending == 0 && swampPlain > 0,
                    "mending=" + swampMending + " plainBook=" + swampPlain + " enchantedBooks=" + swampBooks);
        }

        // D. Player behavior with a fake player.
        // D0. Login: a player whose saved data holds Mending items joins the server (placeNewPlayer = the real login path).
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes("OfflinePlayer:mr-selftest".getBytes()), "mr-selftest");
        ServerPlayer first = placeMockPlayer(server, level, profile);
        first.getInventory().clearContent();
        first.getInventory().setItem(0, mendingBook(reg, 0));
        first.getInventory().setItem(1, tool(reg, Items.IRON_SWORD, true, true));
        server.getPlayerList().remove(first);   // saves the player data with the Mending items still in it
        LOG.info("SELFTEST INFO playerdata files: {}", java.util.Arrays.toString(server.getWorldPath(net.minecraft.world.level.storage.LevelResource.PLAYER_DATA_DIR).toFile().list()));
        ServerPlayer p = placeMockPlayer(server, level, profile);
        check("login: Mending book " + (hard ? "removed on join" : "kept"), hard ? p.getInventory().getItem(0).isEmpty() : hasMending(p.getInventory().getItem(0)),
                "slot0=" + p.getInventory().getItem(0));
        check("login: Mending sword " + (hard ? "stripped on join" : "kept"),
                !p.getInventory().getItem(1).isEmpty() && hasMending(p.getInventory().getItem(1)) == !hard, "slot1=" + p.getInventory().getItem(1));
        p.setPos(0.5, 200, 0.5);

        // D1. hasFoil
        ItemStack onlyMendingSword = tool(reg, Items.IRON_SWORD, true, false);
        ItemStack mixedSword = tool(reg, Items.IRON_SWORD, true, true);
        ItemStack onlyMendingBook = mendingBook(reg, 0);
        check("hasFoil: mending-only sword", onlyMendingSword.hasFoil() == !hard, "hasFoil=" + onlyMendingSword.hasFoil());
        check("hasFoil: mending+sharpness sword keeps glint", mixedSword.hasFoil(), "");
        check("hasFoil: mending-only book", onlyMendingBook.hasFoil() == !hard, "hasFoil=" + onlyMendingBook.hasFoil());

        // D2. creative tabs and search
        try {
            CreativeModeTabs.tryRebuildTabContents(server.getWorldData().enabledFeatures(), true, reg);
            boolean inSearch = CreativeModeTabs.searchTab().getSearchTabDisplayItems().stream()
                    .anyMatch(s -> s.is(Items.ENCHANTED_BOOK) && hasMending(s));
            boolean inTabs = CreativeModeTabs.allTabs().stream().anyMatch(tab -> tab.getDisplayItems().stream()
                    .anyMatch(s -> s.is(Items.ENCHANTED_BOOK) && hasMending(s)));
            boolean sharpInSearch = CreativeModeTabs.searchTab().getSearchTabDisplayItems().stream()
                    .anyMatch(s -> s.is(Items.ENCHANTED_BOOK) && !hasMending(s));
            check("creative search " + (hard ? "hides" : "shows") + " Mending books", inSearch == !hard, "inSearch=" + inSearch);
            check("creative tabs " + (hard ? "hide" : "show") + " Mending books", inTabs == !hard, "inTabs=" + inTabs);
            check("creative search still has other enchanted books", sharpInSearch, "");
        } catch (Throwable e) {
            check("creative tabs", false, e.toString());
        }

        // D3. anvil
        {
            p.getInventory().clearContent();
            AnvilMenu anvil = new AnvilMenu(7, p.getInventory(), ContainerLevelAccess.create(level, BlockPos.ZERO));
            anvil.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
            anvil.getSlot(1).set(sharpnessBook(reg));
            boolean control = !anvil.getSlot(2).getItem().isEmpty();
            check("anvil control: sharpness book works", control, "");
            anvil.getSlot(1).set(mendingBook(reg, 0));
            ItemStack out = anvil.getSlot(2).getItem();
            check("anvil with Mending book " + (hard ? "gives no result" : "works"), hard ? out.isEmpty() : hasMending(out),
                    "result=" + out);
        }

        // D4. XP orb does not mend gear in hard mode.
        {
            p.getInventory().clearContent();
            ItemStack sword = tool(reg, Items.DIAMOND_SWORD, true, true);
            sword.setDamageValue(100);
            p.setItemSlot(EquipmentSlot.MAINHAND, sword);
            int xpBefore = p.totalExperience;
            ExperienceOrb orb = new ExperienceOrb(level, 0.5, 200, 0.5, 20);
            p.takeXpDelay = 0;
            orb.playerTouch(p);
            int dmg = sword.getDamageValue();
            boolean repaired = dmg < 100;
            check("xp orb " + (hard ? "does not repair Mending gear" : "repairs Mending gear"), repaired == !hard,
                    "damage=" + dmg + " xpGain=" + (p.totalExperience - xpBefore));
            check("xp orb still gives xp to the player", !hard || p.totalExperience - xpBefore > 0, "xpGain=" + (p.totalExperience - xpBefore));
        }

        // D5. open container + damage strip Mending from the inventory.
        {
            p.getInventory().clearContent();
            p.getInventory().setItem(0, mendingBook(reg, 0));
            p.getInventory().setItem(1, tool(reg, Items.IRON_SWORD, true, false));
            p.getInventory().setItem(2, tool(reg, Items.IRON_SWORD, true, true));
            p.getInventory().setItem(3, mendingBook(reg, 2));
            Container chest = new SimpleContainer(27);
            chest.setItem(0, mendingBook(reg, 0));
            chest.setItem(1, tool(reg, Items.IRON_AXE, true, true));
            chest.setItem(2, new ItemStack(Items.DIAMOND, 3));
            var opened = p.openMenu(new SimpleMenuProvider((id, inv, pl) -> ChestMenu.threeRows(id, inv, chest), Component.literal("selftest")));
            LOG.info("SELFTEST INFO openMenu={} menu={} inv0={}", opened, p.containerMenu, p.getInventory().getItem(0));
            check("open container: player inv Mending book " + (hard ? "removed" : "kept"), hard ? p.getInventory().getItem(0).isEmpty() : hasMending(p.getInventory().getItem(0)), "");
            check("open container: mending-only sword " + (hard ? "stripped but kept" : "kept as is"),
                    !p.getInventory().getItem(1).isEmpty() && (hasMending(p.getInventory().getItem(1)) == !hard), "stack=" + p.getInventory().getItem(1));
            check("open container: mending+sharpness sword " + (hard ? "keeps only sharpness" : "unchanged"),
                    hasMending(p.getInventory().getItem(2)) == !hard && p.getInventory().getItem(2).isEnchanted(), "");
            check("open container: mending+sharpness book " + (hard ? "keeps only sharpness" : "unchanged"),
                    hasMending(p.getInventory().getItem(3)) == !hard && p.getInventory().getItem(3).is(Items.ENCHANTED_BOOK) && !p.getInventory().getItem(3).isEmpty(), "");
            check("open container: chest Mending book " + (hard ? "removed" : "kept"), hard ? chest.getItem(0).isEmpty() : hasMending(chest.getItem(0)), "");
            check("open container: chest axe " + (hard ? "stripped" : "unchanged"), hasMending(chest.getItem(1)) == !hard && !chest.getItem(1).isEmpty(), "");
            check("open container: other items untouched", chest.getItem(2).is(Items.DIAMOND) && chest.getItem(2).getCount() == 3, "");
            p.closeContainer();

            p.getInventory().clearContent();
            p.getInventory().setItem(0, mendingBook(reg, 0));
            p.getInventory().setItem(1, tool(reg, Items.IRON_SWORD, true, true));
            boolean hurt = p.hurtServer(level, level.damageSources().generic(), 1.0F);
            LOG.info("SELFTEST INFO hurtServer returned {} menuOpened={} inv0={}", hurt, opened, p.getInventory().getItem(0));
            check("damage: player inv " + (hard ? "stripped" : "unchanged"),
                    hard ? (p.getInventory().getItem(0).isEmpty() && !hasMending(p.getInventory().getItem(1)))
                         : (hasMending(p.getInventory().getItem(0)) && hasMending(p.getInventory().getItem(1))), "");
        }

        // The chunk was only just force-loaded: wait a few ticks until entities can be added, then run the rest.
        later.accept(10, () -> phaseTwo(level, reg, p, later, 0));
    }

    private void phaseTwo(ServerLevel level, HolderLookup.Provider reg, ServerPlayer p, BiConsumer<Integer, Runnable> later, int attempt) {
        // D6. fishing: the test pack overrides gameplay/fishing so the catch is always a Mending book and a cod.
        try {
            p.getInventory().clearContent();
            ItemStack rod = new ItemStack(Items.FISHING_ROD);
            p.setItemSlot(EquipmentSlot.MAINHAND, rod);
            int caughtMending = 0;
            int caughtAny = 0;
            for (int i = 0; i < 5; i++) {
                FishingHook hook = new FishingHook(p, level, 0, 0);
                hook.setPos(2.5, 200, 2.5);
                Field nibble = FishingHook.class.getDeclaredField("nibble");
                nibble.setAccessible(true);
                nibble.setInt(hook, 20);
                level.addFreshEntity(hook);
                int dmgRet = hook.retrieve(rod);
                if (i == 0) {
                    LOG.info("SELFTEST INFO fishing retrieve returned {}", dmgRet);
                }
            }
            for (var ent : level.getAllEntities()) {
                if (ent instanceof ItemEntity ie2) {
                    LOG.info("SELFTEST INFO item entity {} {} at {}", ie2.getItem(), ie2.getItem().getComponentsPatch(), ie2.position());
                }
            }
            for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64, 64, 64))) {
                caughtAny++;
                if (hasMending(ie.getItem())) {
                    caughtMending++;
                }
                ie.discard();
            }
            if (caughtAny == 0 && attempt < 10) {
                later.accept(20, () -> phaseTwo(level, reg, p, later, attempt + 1));
                return;
            }
            check("fishing loot " + (hard ? "has Mending stripped" : "keeps Mending (foundInChests)"), (hard ? caughtMending == 0 : caughtMending > 0) && caughtAny > 0,
                    "items=" + caughtAny + " mendingItems=" + caughtMending);
        } catch (Throwable e) {
            check("fishing", false, e.toString());
        }

        // E. Periodic strip (every 200 ticks) for a player that is really in the player list and ticking.
        p.getInventory().clearContent();
        p.getInventory().setItem(0, mendingBook(reg, 0));
        p.getInventory().setItem(1, tool(reg, Items.IRON_SWORD, true, true));
        later.accept(450, () -> {
            try {
                check("tick: Mending book " + (hard ? "removed within 450 ticks" : "kept"), hard ? p.getInventory().getItem(0).isEmpty() : hasMending(p.getInventory().getItem(0)), "slot0=" + p.getInventory().getItem(0));
                check("tick: Mending sword " + (hard ? "stripped within 450 ticks" : "kept"), hasMending(p.getInventory().getItem(1)) == !hard && !p.getInventory().getItem(1).isEmpty(), "slot1=" + p.getInventory().getItem(1));
            } catch (Throwable e) {
                check("tick phase", false, e.toString());
            }
            done();
        });
    }
}
