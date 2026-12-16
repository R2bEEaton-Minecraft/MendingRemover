package com.samxel.mendingremover;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Every "what does the config mean" decision, in one place. Pure Java (no Minecraft classes), shared by all jars.
 * Loaders install a {@link Supplier} once; the values are read again on every call.
 */
public final class MendingRules {

    public static final String ENCHANTED_BOOK = "minecraft:enchanted_book";
    /** Plain books only ever carry enchantments as the input of loot enchanting. */
    public static final String BOOK = "minecraft:book";

    public enum Anvil {
        AUTO, ON, OFF;

        public static Anvil parse(String text) {
            if (text != null) {
                for (Anvil a : values()) {
                    if (a.name().equalsIgnoreCase(text.trim())) {
                        return a;
                    }
                }
            }
            return AUTO;
        }
    }

    /** The raw config values. The defaults (see {@link #DEFAULTS}) remove Mending completely. */
    public record Values(boolean foundInChests, boolean villagerTrades, Anvil anvil, boolean keepExistingMending,
                         boolean slowMending, int slowMendingPercent, Set<String> allowedItems) {

        public Values {
            slowMendingPercent = Math.max(1, Math.min(100, slowMendingPercent));
            allowedItems = normalizeIds(allowedItems);
        }
    }

    public static final Values DEFAULTS = new Values(false, false, Anvil.AUTO, false, false, 50, Set.of());

    private static volatile Supplier<Values> source = () -> DEFAULTS;

    private MendingRules() {
    }

    public static void setSource(Supplier<Values> supplier) {
        source = supplier;
    }

    public static Supplier<Values> source() {
        return source;
    }

    public static Values values() {
        return source.get();
    }

    /** "elytra" and " Minecraft:Elytra " both become "minecraft:elytra"; blanks are dropped. */
    public static Set<String> normalizeIds(Collection<?> ids) {
        Set<String> out = new LinkedHashSet<>();
        if (ids != null) {
            for (Object raw : ids) {
                String id = String.valueOf(raw).trim().toLowerCase(Locale.ROOT);
                if (!id.isEmpty()) {
                    out.add(id.indexOf(':') < 0 ? "minecraft:" + id : id);
                }
            }
        }
        return java.util.Collections.unmodifiableSet(out);
    }

    /** Mending appears in loot (chests, fishing, mob drops). */
    public static boolean lootAllowed() {
        Values v = values();
        return v.foundInChests() || v.slowMending() || !v.allowedItems().isEmpty();
    }

    /** Librarians may sell Mending. */
    public static boolean tradesAllowed() {
        return values().villagerTrades();
    }

    /** True if players can get Mending at all. False = the classic "Mending does not exist" behaviour. */
    public static boolean inGame() {
        return lootAllowed() || tradesAllowed();
    }

    /** May this item carry Mending under the allow list? Books are only carriers, so always yes. */
    public static boolean itemAllowed(String itemId) {
        Set<String> allowed = values().allowedItems();
        return allowed.isEmpty() || ENCHANTED_BOOK.equals(itemId) || BOOK.equals(itemId) || allowed.contains(itemId);
    }

    /** May an existing stack of this item keep the Mending it has? */
    public static boolean keeps(String itemId) {
        return values().keepExistingMending() || (inGame() && itemAllowed(itemId));
    }

    /** May freshly generated loot of this item have Mending? */
    public static boolean lootMayHave(String itemId) {
        return lootAllowed() && itemAllowed(itemId);
    }

    /** False when nothing can ever need stripping, so inventory scans can be skipped. */
    public static boolean stripping() {
        Values v = values();
        return !v.keepExistingMending() && (!inGame() || !v.allowedItems().isEmpty());
    }

    /** Does XP repair gear through Mending at all? */
    public static boolean repairs() {
        return inGame() || values().keepExistingMending();
    }

    /** Can Mending be moved around in an anvil? */
    public static boolean anvilAllowed() {
        return switch (values().anvil()) {
            case ON -> true;
            case OFF -> false;
            case AUTO -> inGame();
        };
    }

    /**
     * Whether an anvil operation must give no result.
     *
     * @param leftHasMending  the item in the left slot already has Mending
     * @param rightIsMendingBook  the right slot is an enchanted book with Mending
     * @param resultHasMending  the computed result has Mending
     * @param resultId  item id of the computed result
     */
    public static boolean anvilBlocks(boolean leftHasMending, boolean rightIsMendingBook, boolean resultHasMending, String resultId) {
        if (!anvilAllowed()) {
            return rightIsMendingBook || (resultHasMending && !leftHasMending);
        }
        return resultHasMending && !leftHasMending && !itemAllowed(resultId);
    }

    public static boolean slowed() {
        Values v = values();
        return v.slowMending() && v.slowMendingPercent() < 100;
    }

    /**
     * Scales the durability one XP orb would repair. The fraction is rounded up with matching probability
     * ({@code roll} is uniform in [0, 1)), so small orbs still add up to the configured rate.
     */
    public static int scaleRepair(int durability, double roll) {
        if (!slowed() || durability <= 0) {
            return durability;
        }
        double scaled = durability * (values().slowMendingPercent() / 100.0);
        int whole = (int) Math.floor(scaled);
        return roll < scaled - whole ? whole + 1 : whole;
    }

    public static String describe() {
        Values v = values();
        return "foundInChests=" + v.foundInChests() + " villagerTrades=" + v.villagerTrades()
                + " anvil=" + v.anvil().name().toLowerCase(Locale.ROOT) + " keepExistingMending=" + v.keepExistingMending()
                + " slowMending=" + v.slowMending() + " slowMendingPercent=" + v.slowMendingPercent()
                + " allowedItems=" + v.allowedItems();
    }
}
