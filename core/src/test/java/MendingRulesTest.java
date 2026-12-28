import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingRules.Anvil;
import com.samxel.mendingremover.PropertiesConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/** Plain-Java tests for the config rules. Run with scripts/test-core.sh. */
public class MendingRulesTest {

    private static int failures;
    private static int checks;

    private static void check(String name, boolean ok) {
        checks++;
        if (!ok) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }

    private static void use(boolean chests, boolean trades, Anvil anvil, boolean keep, boolean slow, int percent, String... allowed) {
        var v = new MendingRules.Values(chests, trades, anvil, keep, slow, percent, Set.of(allowed));
        MendingRules.setSource(() -> v);
    }

    public static void main(String[] args) throws Exception {
        String sword = "minecraft:iron_sword";
        String elytra = "minecraft:elytra";
        String book = MendingRules.ENCHANTED_BOOK;

        MendingRules.setSource(() -> MendingRules.DEFAULTS);
        check("default: not in game", !MendingRules.inGame());
        check("default: no loot", !MendingRules.lootAllowed() && !MendingRules.lootMayHave(sword));
        check("default: strips", MendingRules.stripping() && !MendingRules.keeps(sword) && !MendingRules.keeps(book));
        check("default: no repair", !MendingRules.repairs());
        check("default: no anvil", !MendingRules.anvilAllowed());
        check("default: anvil blocks a mending book", MendingRules.anvilBlocks(false, true, true, sword));
        check("default: anvil allows other books", !MendingRules.anvilBlocks(false, false, false, sword));

        use(true, false, Anvil.AUTO, false, false, 50);
        check("chests: loot", MendingRules.lootAllowed() && MendingRules.lootMayHave(sword));
        check("chests: no trades", !MendingRules.tradesAllowed());
        check("chests: keeps everything", !MendingRules.stripping() && MendingRules.keeps(sword));
        check("chests: repairs and anvil", MendingRules.repairs() && MendingRules.anvilAllowed());
        check("chests: anvil applies mending", !MendingRules.anvilBlocks(false, true, true, sword));

        use(false, true, Anvil.AUTO, false, false, 50);
        check("trades only: trades, no loot", MendingRules.tradesAllowed() && !MendingRules.lootAllowed());
        check("trades only: bought books survive and work", !MendingRules.stripping() && MendingRules.keeps(book)
                && MendingRules.repairs() && MendingRules.anvilAllowed());

        use(true, false, Anvil.OFF, false, false, 50);
        check("anvil off: no new mending", MendingRules.anvilBlocks(false, true, true, sword));
        check("anvil off: a tool cannot donate mending", MendingRules.anvilBlocks(false, false, true, sword));
        check("anvil off: repairing a mending tool still works", !MendingRules.anvilBlocks(true, false, true, sword));

        use(false, false, Anvil.ON, false, false, 50);
        check("anvil on alone: allowed", MendingRules.anvilAllowed());
        check("anvil on alone: still stripped", MendingRules.stripping());

        use(false, false, Anvil.AUTO, true, false, 50);
        check("keep: not in game", !MendingRules.inGame() && !MendingRules.lootAllowed() && !MendingRules.tradesAllowed());
        check("keep: existing stays and works", !MendingRules.stripping() && MendingRules.keeps(sword) && MendingRules.repairs());
        check("keep: auto anvil stays off", !MendingRules.anvilAllowed());
        check("keep: a mending tool can still be repaired", !MendingRules.anvilBlocks(true, false, true, sword));

        use(false, false, Anvil.AUTO, false, true, 25);
        check("slow: in game with loot", MendingRules.inGame() && MendingRules.lootAllowed() && !MendingRules.tradesAllowed());
        check("slow: quarter speed", MendingRules.scaleRepair(40, 0.99) == 10);
        check("slow: fraction rounds up sometimes", MendingRules.scaleRepair(2, 0.49) == 1 && MendingRules.scaleRepair(2, 0.51) == 0);
        double total = 0;
        java.util.Random random = new java.util.Random(1);
        for (int i = 0; i < 100_000; i++) {
            total += MendingRules.scaleRepair(2, random.nextDouble());
        }
        check("slow: small orbs average the rate", Math.abs(total / 100_000 - 0.5) < 0.01);

        use(false, false, Anvil.AUTO, false, false, 25);
        check("percent without slowMending does nothing", MendingRules.scaleRepair(40, 0.0) == 40 && !MendingRules.inGame());

        use(false, false, Anvil.AUTO, false, false, 50, "elytra");
        check("elytra: ids normalized", MendingRules.itemAllowed(elytra) && !MendingRules.itemAllowed(sword));
        check("elytra: loot only on elytra and books", MendingRules.lootMayHave(elytra) && MendingRules.lootMayHave(book)
                && !MendingRules.lootMayHave(sword));
        check("elytra: a plain book being enchanted is a carrier", MendingRules.lootMayHave("minecraft:book"));
        check("elytra: strips others", MendingRules.stripping() && MendingRules.keeps(elytra) && !MendingRules.keeps(sword));
        check("elytra: anvil on elytra", !MendingRules.anvilBlocks(false, true, true, elytra));
        check("elytra: anvil on sword blocked", MendingRules.anvilBlocks(false, true, true, sword));
        check("elytra: book + book", !MendingRules.anvilBlocks(false, true, true, book));

        use(false, false, Anvil.AUTO, true, false, 50, "minecraft:elytra");
        check("elytra + keep: old sword keeps it", MendingRules.keeps(sword) && !MendingRules.stripping());
        check("elytra + keep: no new sword loot", !MendingRules.lootMayHave(sword));
        check("elytra + keep: no new sword via anvil", MendingRules.anvilBlocks(false, true, true, sword));

        Path dir = Files.createTempDirectory("mr-config");
        Path file = dir.resolve("mendingremover.properties");
        var created = PropertiesConfig.load(file);
        check("config: created with defaults", Files.exists(file) && created.equals(MendingRules.DEFAULTS));
        check("config: all keys written", Files.readString(file).contains("slowMendingPercent=50"));
        Files.writeString(file, "# old file from the 1.21 jar\nfoundInChests=true\n");
        var upgraded = PropertiesConfig.load(file);
        check("config: old key kept", upgraded.foundInChests() && Files.readString(file).contains("foundInChests=true"));
        check("config: new keys added", Files.readString(file).contains("villagerTrades=false"));
        Files.writeString(file, "foundInChests=maybe\nvillagerTrades=TRUE\nanvil=Off\nkeepExistingMending=true\n"
                + "slowMending=true\nslowMendingPercent=500\nallowedItems=elytra, minecraft:bow ,\n");
        var custom = PropertiesConfig.load(file);
        check("config: parsed", !custom.foundInChests() && custom.villagerTrades() && custom.anvil() == Anvil.OFF
                && custom.keepExistingMending() && custom.slowMending() && custom.slowMendingPercent() == 100
                && custom.allowedItems().equals(Set.of("minecraft:elytra", "minecraft:bow")));

        System.out.println("MendingRulesTest: " + (checks - failures) + "/" + checks + " passed");
        System.exit(failures == 0 ? 0 : 1);
    }
}
