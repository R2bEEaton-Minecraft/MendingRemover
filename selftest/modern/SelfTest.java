package com.samxel.mendingremover.selftest;

import com.mojang.authlib.GameProfile;
import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingRules.Anvil;
import com.samxel.mendingremover.MendingRules.Values;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * In-server behaviour checks for the 1.21+ jars. Not shipped. Every config option is exercised in one boot by swapping
 * the rule values; a second boot (-Dmr.scenario=configfile) checks that a non-default config file is read.
 * Every result is logged as "SELFTEST PASS|FAIL name" and the run ends with "SELFTEST DONE".
 *
 * The expected behaviour below is written out by hand per scenario on purpose: it must not be computed from
 * MendingRules, which is what is being tested.
 */
public final class SelfTest {

    private static final Logger LOG = LoggerFactory.getLogger("MendingRemoverSelfTest");

    /**
     * @param loot      loot can contain Mending at all
     * @param trades    librarians may sell Mending
     * @param keepSword a sword that already has Mending keeps it
     * @param keepElytra an elytra that already has Mending keeps it
     * @param keepBook  a Mending book keeps it
     * @param anvilSword a Mending book can be put on a sword
     * @param anvilElytra a Mending book can be put on an elytra
     * @param anvilBooks two books can be combined into a Mending book
     * @param repairs   XP orbs repair Mending gear
     * @param creative  Mending books are listed in the creative inventory
     * @param glintSword a sword with only Mending glints
     */
    private record Scenario(String name, Values values, boolean loot, boolean lootSword, boolean trades, boolean keepSword,
                            boolean keepElytra, boolean keepBook, boolean anvilSword, boolean anvilElytra, boolean anvilBooks,
                            boolean repairs, boolean creative, boolean glintSword) {
    }

    private static Values values(boolean chests, boolean trades, Anvil anvil, boolean keep, boolean slow, String... allowed) {
        return new Values(chests, trades, anvil, keep, slow, 25, Set.of(allowed));
    }

    private static final Values DEFAULT_VALUES = values(false, false, Anvil.AUTO, false, false);
    private static final Values KEEP_VALUES = values(false, false, Anvil.AUTO, true, false);

    private static final boolean Y = true;
    private static final boolean N = false;

    private static final List<Scenario> SCENARIOS = List.of(
            //           name                 values                                             loot lSwd trd  kSwd kEly kBk  aSwd aEly aBk  rep  crea glnt
            new Scenario("default", DEFAULT_VALUES, N, N, N, N, N, N, N, N, N, N, N, N),
            new Scenario("foundInChests", values(Y, N, Anvil.AUTO, N, N), Y, Y, N, Y, Y, Y, Y, Y, Y, Y, Y, Y),
            new Scenario("villagerTrades", values(N, Y, Anvil.AUTO, N, N), N, N, Y, Y, Y, Y, Y, Y, Y, Y, Y, Y),
            new Scenario("anvil-off", values(Y, N, Anvil.OFF, N, N), Y, Y, N, Y, Y, Y, N, N, N, Y, Y, Y),
            new Scenario("keepExisting", KEEP_VALUES, N, N, N, Y, Y, Y, N, N, N, Y, N, Y),
            new Scenario("keepExisting+anvil-on", values(N, N, Anvil.ON, Y, N), N, N, N, Y, Y, Y, Y, Y, Y, Y, N, Y),
            new Scenario("slowMending", values(N, N, Anvil.AUTO, N, Y), Y, Y, N, Y, Y, Y, Y, Y, Y, Y, Y, Y),
            new Scenario("elytra-only", values(N, N, Anvil.AUTO, N, N, "minecraft:elytra"), Y, N, N, N, Y, Y, N, Y, Y, Y, Y, N),
            new Scenario("elytra-only+keep", values(N, N, Anvil.AUTO, Y, N, "minecraft:elytra"), Y, N, N, Y, Y, Y, N, Y, Y, Y, Y, Y),
            new Scenario("elytra-only+trades", values(N, Y, Anvil.AUTO, N, N, "minecraft:elytra"), Y, N, Y, N, Y, Y, N, Y, Y, Y, Y, N)
    );

    private int pass;
    private int fail;
    private int creativeToggle;
    private MinecraftServer server;
    private ServerLevel level;
    private HolderLookup.Provider reg;
    private BiConsumer<Integer, Runnable> later;
    private ServerPlayer player;
    private Compat.Joined joined;
    private final GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes("OfflinePlayer:mr-selftest".getBytes()), "mr-selftest");

    private void check(String name, boolean ok, String detail) {
        if (ok) {
            pass++;
            LOG.info("SELFTEST PASS {} {}", name, detail);
        } else {
            fail++;
            LOG.error("SELFTEST FAIL {} {}", name, detail);
        }
    }

    /** @param later runs something after the given number of server ticks (provided by the loader entrypoint) */
    public static void run(MinecraftServer server, BiConsumer<Integer, Runnable> later) {
        SelfTest t = new SelfTest();
        t.server = server;
        t.later = later;
        // Not straight away: from 1.21.6 a join waits for entity chunks, which may never arrive before the first tick.
        server.overworld().setChunkForced(0, 0, true);
        later.accept(40, () -> t.guard("start", t::start));
    }

    private void guard(String phase, Runnable work) {
        try {
            work.run();
        } catch (Throwable e) {
            LOG.error("SELFTEST FAIL crashed in {}", phase, e);
            fail++;
            done();
        }
    }

    private void done() {
        LOG.info("SELFTEST DONE scenario={} pass={} fail={}", System.getProperty("mr.scenario", "all"), pass, fail);
    }

    private void start() {
        level = server.overworld();
        reg = server.registryAccess();
        level.setChunkForced(0, 0, true);
        level.getChunk(0, 0);

        if ("configfile".equals(System.getProperty("mr.scenario"))) {
            Values expected = new Values(false, true, Anvil.OFF, true, true, 30, Set.of("minecraft:elytra", "minecraft:bow"));
            check("non-default config file is read", expected.equals(MendingRules.values()), MendingRules.describe());
            done();
            return;
        }

        check("config defaults remove Mending", MendingRules.values().equals(MendingRules.DEFAULTS), MendingRules.describe());
        boolean rebalance = server.getWorldData().enabledFeatures().contains(FeatureFlags.TRADE_REBALANCE);
        LOG.info("SELFTEST INFO trade_rebalance data pack enabled: {}", rebalance);

        joined = Compat.join(server, level, profile);
        player = joined.player();
        player.setPos(0.5, 200, 0.5);

        MendingRules.setSource(() -> DEFAULT_VALUES);
        if (rebalance) {
            checkRebalanceTrade();
            done();
            return;
        }
        for (Scenario s : SCENARIOS) {
            MendingRules.setSource(() -> s.values());
            guard(s.name(), () -> scenario(s));
        }
        guard("login", () -> login(true));
    }

    private void scenario(Scenario s) {
        LOG.info("SELFTEST INFO ---- {} : {}", s.name(), MendingRules.describe());
        loot(s);
        openContainer(s);
        glint(s);
        creative(s);
        anvil(s);
        xpRepair(s);
        trades(s);
        joined.channel().releaseOutbound();
    }

    // ---- loot -----------------------------------------------------------------------------------------------------

    private int[] roll(String table, int times) {
        LootTable loot = server.reloadableRegistries().getLootTable(Compat.lootKey(table));
        LootParams params = new LootParams.Builder(level).create(LootContextParamSets.EMPTY);
        int[] out = new int[3]; // items, with Mending, plain books
        for (int i = 0; i < times; i++) {
            for (ItemStack stack : loot.getRandomItems(params)) {
                out[0]++;
                if (hasMending(stack)) {
                    out[1]++;
                }
                if (stack.is(Items.BOOK)) {
                    out[2]++;
                }
            }
        }
        return out;
    }

    private void loot(Scenario s) {
        for (String table : List.of("random_book", "levels_book")) {
            int[] r = roll(table, 1500);
            check(s.name() + " loot " + table, r[0] == 1500 && (r[1] > 0) == s.loot(), "mending=" + r[1] + " plainBooks=" + r[2]);
        }
        for (String table : List.of("random_sword", "levels_sword")) {
            int[] r = roll(table, 1500);
            check(s.name() + " loot " + table, r[0] == 1500 && (r[1] > 0) == s.lootSword(), "mending=" + r[1]);
        }
        int[] elytra = roll("random_elytra", 600);
        check(s.name() + " loot random_elytra", (elytra[1] > 0) == s.loot(), "mending=" + elytra[1]);
        int[] book = roll("fixed_book", 5);
        check(s.name() + " loot fixed Mending book", s.loot() ? book[1] == 5 : book[2] == 5 && book[1] == 0,
                "mending=" + book[1] + " plainBooks=" + book[2]);
        ItemStack sword = server.reloadableRegistries().getLootTable(Compat.lootKey("fixed_sword"))
                .getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY)).get(0);
        check(s.name() + " loot fixed Mending sword", hasMending(sword) == s.lootSword() && has(sword, Enchantments.SHARPNESS),
                String.valueOf(sword.getComponentsPatch()));
        // chest filling goes through the same path
        SimpleContainer chest = new SimpleContainer(27);
        server.reloadableRegistries().getLootTable(Compat.lootKey("fixed_book"))
                .fill(chest, new LootParams.Builder(level).create(LootContextParamSets.EMPTY), 1L);
        boolean chestMending = false;
        boolean chestFilled = false;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            chestFilled |= !chest.getItem(i).isEmpty();
            chestMending |= hasMending(chest.getItem(i));
        }
        check(s.name() + " loot chest fill", chestFilled && chestMending == s.loot(), "mending=" + chestMending);
    }

    // ---- inventory and container cleaning ---------------------------------------------------------------------------

    private void openContainer(Scenario s) {
        var inv = player.getInventory();
        inv.clearContent();
        inv.setItem(0, book(Enchantments.MENDING));
        inv.setItem(1, gear(Items.IRON_SWORD, true, false));
        inv.setItem(2, gear(Items.IRON_SWORD, true, true));
        inv.setItem(3, gear(Items.ELYTRA, true, false));
        inv.setItem(4, book(Enchantments.MENDING, Enchantments.SHARPNESS));
        Container chest = new SimpleContainer(27);
        chest.setItem(0, book(Enchantments.MENDING));
        chest.setItem(1, gear(Items.IRON_SWORD, true, true));
        chest.setItem(2, new ItemStack(Items.DIAMOND, 3));
        chest.setItem(3, gear(Items.ELYTRA, true, false));
        player.openMenu(new SimpleMenuProvider((id, i, pl) -> ChestMenu.threeRows(id, i, chest), Component.literal("selftest")));

        ItemStack bookSlot = inv.getItem(0);
        check(s.name() + " inventory: Mending book", s.keepBook() ? hasMending(bookSlot) : bookSlot.is(Items.BOOK), bookSlot.toString());
        check(s.name() + " inventory: mending-only sword", inv.getItem(1).is(Items.IRON_SWORD) && hasMending(inv.getItem(1)) == s.keepSword(), "");
        check(s.name() + " inventory: mending+sharpness sword", hasMending(inv.getItem(2)) == s.keepSword()
                && has(inv.getItem(2), Enchantments.SHARPNESS), "");
        check(s.name() + " inventory: elytra", inv.getItem(3).is(Items.ELYTRA) && hasMending(inv.getItem(3)) == s.keepElytra(), "");
        check(s.name() + " inventory: mending+sharpness book", inv.getItem(4).is(Items.ENCHANTED_BOOK)
                && hasMending(inv.getItem(4)) == s.keepBook() && has(inv.getItem(4), Enchantments.SHARPNESS), "");
        check(s.name() + " chest: Mending book", s.keepBook() ? hasMending(chest.getItem(0)) : chest.getItem(0).is(Items.BOOK), "");
        check(s.name() + " chest: sword", hasMending(chest.getItem(1)) == s.keepSword() && has(chest.getItem(1), Enchantments.SHARPNESS), "");
        check(s.name() + " chest: elytra", hasMending(chest.getItem(3)) == s.keepElytra(), "");
        check(s.name() + " chest: other items untouched", chest.getItem(2).is(Items.DIAMOND) && chest.getItem(2).getCount() == 3, "");
        player.closeContainer();
    }

    private void glint(Scenario s) {
        check(s.name() + " glint: mending-only sword", gear(Items.IRON_SWORD, true, false).hasFoil() == s.glintSword(), "");
        check(s.name() + " glint: mending+sharpness sword", gear(Items.IRON_SWORD, true, true).hasFoil(), "");
    }

    private void creative(Scenario s) {
        // flipping the permission flag forces the tabs to be rebuilt
        CreativeModeTabs.tryRebuildTabContents(server.getWorldData().enabledFeatures(), (creativeToggle++ & 1) == 0, reg);
        boolean inSearch = CreativeModeTabs.searchTab().getSearchTabDisplayItems().stream()
                .anyMatch(i -> i.is(Items.ENCHANTED_BOOK) && hasMending(i));
        boolean inTabs = CreativeModeTabs.allTabs().stream().anyMatch(tab -> tab.getDisplayItems().stream()
                .anyMatch(i -> i.is(Items.ENCHANTED_BOOK) && hasMending(i)));
        boolean others = CreativeModeTabs.searchTab().getSearchTabDisplayItems().stream()
                .anyMatch(i -> i.is(Items.ENCHANTED_BOOK) && !hasMending(i));
        check(s.name() + " creative inventory", inSearch == s.creative() && inTabs == s.creative() && others,
                "search=" + inSearch + " tabs=" + inTabs + " otherBooks=" + others);
    }

    // ---- anvil ------------------------------------------------------------------------------------------------------

    private ItemStack anvilResult(ItemStack left, ItemStack right) {
        player.getInventory().clearContent();
        AnvilMenu anvil = new AnvilMenu(7, player.getInventory(), ContainerLevelAccess.create(level, BlockPos.ZERO));
        anvil.getSlot(0).set(left);
        anvil.getSlot(1).set(right);
        return anvil.getSlot(2).getItem().copy();
    }

    private void anvil(Scenario s) {
        check(s.name() + " anvil: sharpness book works", !anvilResult(new ItemStack(Items.IRON_SWORD), book(Enchantments.SHARPNESS)).isEmpty(), "");
        ItemStack sword = anvilResult(new ItemStack(Items.IRON_SWORD), book(Enchantments.MENDING));
        check(s.name() + " anvil: Mending book on sword", hasMending(sword) == s.anvilSword(), sword.toString());
        ItemStack elytra = anvilResult(new ItemStack(Items.ELYTRA), book(Enchantments.MENDING));
        check(s.name() + " anvil: Mending book on elytra", hasMending(elytra) == s.anvilElytra(), elytra.toString());
        ItemStack books = anvilResult(book(Enchantments.SHARPNESS), book(Enchantments.MENDING));
        check(s.name() + " anvil: book + Mending book", hasMending(books) == s.anvilBooks(), books.toString());
        ItemStack donor = gear(Items.IRON_SWORD, true, false);
        donor.setDamageValue(10);
        ItemStack target = new ItemStack(Items.IRON_SWORD);
        target.setDamageValue(100);
        ItemStack donated = anvilResult(target, donor);
        check(s.name() + " anvil: Mending cannot sneak in from a second sword", hasMending(donated) == s.anvilSword(), donated.toString());
        ItemStack damaged = gear(Items.IRON_SWORD, true, true);
        damaged.setDamageValue(100);
        ItemStack repaired = anvilResult(damaged, new ItemStack(Items.IRON_INGOT, 2));
        check(s.name() + " anvil: a Mending sword can still be repaired", !repaired.isEmpty() && hasMending(repaired), repaired.toString());
    }

    // ---- XP repair --------------------------------------------------------------------------------------------------

    /** @return durability repaired by the given number of 10 XP orbs */
    private int repair(EquipmentSlot slot, Item item, int orbs) {
        player.getInventory().clearContent();
        ItemStack stack = gear(item, true, false);
        int damage = stack.getMaxDamage() - 1;
        stack.setDamageValue(damage);
        player.setItemSlot(slot, stack);
        for (int i = 0; i < orbs; i++) {
            ExperienceOrb orb = new ExperienceOrb(level, 0.5, 200, 0.5, 10);
            player.takeXpDelay = 0;
            orb.playerTouch(player);
        }
        return damage - stack.getDamageValue();
    }

    private void xpRepair(Scenario s) {
        int xpBefore = player.totalExperience;
        int sword = repair(EquipmentSlot.MAINHAND, Items.NETHERITE_SWORD, 1);
        int xpGain = player.totalExperience - xpBefore;
        boolean swordRepairs = s.repairs() && s.keepSword();
        check(s.name() + " xp: sword repair", (sword > 0) == swordRepairs, "repaired=" + sword);
        check(s.name() + " xp: unused XP goes to the player", swordRepairs || xpGain > 0, "xpGain=" + xpGain);
        int elytra = repair(EquipmentSlot.CHEST, Items.ELYTRA, 3);
        check(s.name() + " xp: elytra repair", (elytra > 0) == (s.repairs() && s.keepElytra()), "repaired=" + elytra);
        if (swordRepairs) {
            // vanilla: 2 durability per XP, so 40 orbs of 10 XP repair 800; slowMending at 25 percent repairs about 200
            int total = repair(EquipmentSlot.MAINHAND, Items.NETHERITE_SWORD, 40);
            boolean ok = s.values().slowMending() ? total >= 150 && total <= 250 : total == 800;
            check(s.name() + " xp: repair speed", ok, "repaired=" + total + " from 400 xp");
        }
    }

    // ---- villagers --------------------------------------------------------------------------------------------------

    private void trades(Scenario s) {
        int books = 0;
        int mending = 0;
        int offers = 0;
        for (int type = 0; type < Compat.villagerTypes(); type++) {
            for (int villagerLevel = 1; villagerLevel <= 5; villagerLevel++) {
                for (int rep = 0; rep < 40; rep++) {
                    Merchant v = Compat.librarian(level, type, villagerLevel);
                    player.sendMerchantOffers(0, v.getOffers(), villagerLevel, 0, false, false);
                    for (MerchantOffer o : v.getOffers()) {
                        offers++;
                        if (o.getResult().is(Items.ENCHANTED_BOOK)) {
                            books++;
                            if (hasMending(o.getResult())) {
                                mending++;
                            }
                        }
                    }
                }
            }
            joined.channel().releaseOutbound();
        }
        check(s.name() + " villagers: random librarian trades", books > 100 && (mending > 0) == s.trades(),
                "offers=" + offers + " enchantedBooks=" + books + " mending=" + mending);

        // an offer a villager already has (saved in an existing world), seen through the real trade screen
        Merchant v = Compat.librarian(level, 0, 1);
        int index = v.getOffers().size();
        v.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 10), book(Enchantments.MENDING), 12, 1, 0.05F));
        v.setTradingPlayer(player);
        v.openTradingScreen(player, Component.literal("librarian"), 1);
        ItemStack sold = v.getOffers().get(index).getResult();
        check(s.name() + " villagers: saved Mending offer", s.trades() ? hasMending(sold) : sold.is(Items.BOOK), sold.toString());
        player.closeContainer();
        v.setTradingPlayer(null);
    }

    /** The experimental trade rebalance pack has a swamp librarian level 5 trade that names Mending directly. */
    private void checkRebalanceTrade() {
        for (boolean allowed : new boolean[] {false, true}) {
            Values values = values(false, allowed, Anvil.AUTO, false, false);
            MendingRules.setSource(() -> values);
            int mending = 0;
            for (int rep = 0; rep < 200; rep++) {
                Merchant v = Compat.librarian(level, Compat.swampType(level), 5);
                player.sendMerchantOffers(0, v.getOffers(), 5, 0, false, false);
                for (MerchantOffer o : v.getOffers()) {
                    if (hasMending(o.getResult())) {
                        mending++;
                    }
                }
            }
            joined.channel().releaseOutbound();
            check("trade_rebalance swamp librarian, villagerTrades=" + allowed, (mending > 0) == allowed, "mendingOffers=" + mending);
        }
    }

    // ---- login and the periodic check (need server ticks) -----------------------------------------------------------

    private void fillForTicking() {
        player.getInventory().clearContent();
        player.getInventory().setItem(0, book(Enchantments.MENDING));
        player.getInventory().setItem(1, gear(Items.IRON_SWORD, true, true));
    }

    private void checkCleaned(String name, boolean removed) {
        ItemStack first = player.getInventory().getItem(0);
        ItemStack sword = player.getInventory().getItem(1);
        check(name + ": Mending book", removed ? first.is(Items.BOOK) : hasMending(first), first.toString());
        check(name + ": Mending sword", hasMending(sword) != removed && has(sword, Enchantments.SHARPNESS), sword.toString());
    }

    /** Saves a player holding Mending items and lets them join again, through the real login path. */
    private void login(boolean removed) {
        Values values = removed ? DEFAULT_VALUES : KEEP_VALUES;
        MendingRules.setSource(() -> KEEP_VALUES);
        fillForTicking();
        server.getPlayerList().remove(player);
        MendingRules.setSource(() -> values);
        joined = Compat.join(server, level, profile);
        player = joined.player();
        player.setPos(0.5, 200, 0.5);
        later.accept(5, () -> guard("login", () -> {
            checkCleaned((removed ? "default" : "keepExisting") + " login", removed);
            fillForTicking();
            later.accept(450, () -> guard("tick", () -> {
                checkCleaned((removed ? "default" : "keepExisting") + " after 450 ticks", removed);
                if (removed) {
                    login(false);
                } else {
                    MendingRules.setSource(() -> DEFAULT_VALUES);
                    done();
                }
            }));
        }));
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------

    private Holder<Enchantment> ench(ResourceKey<Enchantment> key) {
        return reg.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    @SafeVarargs
    private final ItemStack book(ResourceKey<Enchantment>... keys) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (ResourceKey<Enchantment> key : keys) {
            m.set(ench(key), 1);
        }
        book.set(DataComponents.STORED_ENCHANTMENTS, m.toImmutable());
        return book;
    }

    private ItemStack gear(Item item, boolean mending, boolean sharpness) {
        ItemStack stack = new ItemStack(item);
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        if (mending) {
            m.set(ench(Enchantments.MENDING), 1);
        }
        if (sharpness) {
            m.set(ench(Enchantments.SHARPNESS), 2);
        }
        stack.set(DataComponents.ENCHANTMENTS, m.toImmutable());
        return stack;
    }

    private static boolean hasMending(ItemStack stack) {
        return MendingUtil.hasMending(stack);
    }

    private static boolean has(ItemStack stack, ResourceKey<Enchantment> key) {
        for (var type : List.of(DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS)) {
            for (Holder<Enchantment> holder : stack.getOrDefault(type, ItemEnchantments.EMPTY).keySet()) {
                if (holder.is(key)) {
                    return true;
                }
            }
        }
        return false;
    }
}
