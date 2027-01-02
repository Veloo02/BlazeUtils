package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.BlazeUtilsClient;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * A1 Debug-Dump: schreibt Sidebar, Entities mit Namen, letzte Chatzeilen und Hotbar in eine Datei,
 * damit die Muster in HYPIXEL-SIGNALS.md mit echten Daten bestätigt werden können.
 */
public final class DumpWriter {
	private static final int CHAT_BUFFER = 200;
	private static final Deque<String> CHAT = new ArrayDeque<>();

	private DumpWriter() {
	}

	static void rememberChat(String raw) {
		CHAT.addLast(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_TIME) + "  " + raw);
		while (CHAT.size() > CHAT_BUFFER) CHAT.removeFirst();
	}

	/**
	 * Jeder Quest-Start mit allem, was in den Sekunden darum an der Purse passiert ist. Offene Frage: Kostet die Quest,
	 * die Auto-Slayer nach einem Kokon startet, etwas?
	 */
	private static void questCosts(StringBuilder b) {
		b.append("\n== Quest starts (purse changes 10 s before to 20 s after) ==\n");
		List<Run> runs = new ArrayList<>(BlazeUtils.SESSION.runs());
		if (BlazeUtils.TRACKER.current() != null) runs.add(BlazeUtils.TRACKER.current());
		for (int i = Math.max(0, runs.size() - 40); i < runs.size(); i++) {
			Run r = runs.get(i);
			b.append(clock(r.acceptedAt)).append("  T").append(r.tier() == null ? "?" : r.tier().number)
					.append(i == 0 ? "  first" : runs.get(i - 1).cocooned() ? "  AFTER COCOON" : "  after " + runs.get(i - 1).outcome())
					.append("  bank=").append(r.questCost()).append(" purse=").append(r.purseCharge()).append(" counted=").append(BlazeUtils.questCost(r))
					.append("  |");
			for (var c : BlazeUtils.PURSE.between(r.acceptedAt - 10_000, r.acceptedAt + 20_000)) {
				b.append(String.format(Locale.ROOT, "  %s %+,d", clock(c.at()), c.delta()));
			}
			b.append('\n');
		}
	}

	/** Uhrzeit zu einem Wert der monotonen Uhr, passend zu den Chatzeilen. */
	private static String clock(long at) {
		return LocalDateTime.now().minusNanos((BlazeUtils.now() - at) * 1_000_000L).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
	}

	/** B42/E18/E19: was die Mod von Flare, Pet und Loadout weiß, und die Kopf-Texturen in der Nähe (falls sich eine Flare ändert). */
	private static void gear(StringBuilder b, Minecraft mc) {
		b.append("\n== Gear ==\n");
		long now = BlazeUtils.now();
		var pets = BlazeUtils.PETS;
		b.append("Pet: ").append(pets.pet()).append(" known=").append(pets.known()).append(" progress=").append(pets.progress())
				.append(pets.since() < 0 ? "" : " swapped " + clock(pets.since())).append('\n');
		b.append("Tab list pet block: ").append(GearReader.petBlock(mc)).append('\n');
		b.append("Loadout: ").append(BlazeUtils.LOADOUT.active()).append(BlazeUtils.LOADOUT.since() < 0 ? "" : " since " + clock(BlazeUtils.LOADOUT.since())).append('\n');
		b.append("Flare: ").append(BlazeUtils.FLARE.view(now)).append('\n');
		if (mc.level == null || mc.player == null) return;
		int n = 0;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand stand) || e.distanceTo(mc.player) > 60 || n >= 40) continue;
			String texture = Heads.texture(stand.getItemBySlot(EquipmentSlot.HEAD));
			if (texture.isEmpty()) continue;
			n++;
			b.append(String.format(Locale.ROOT, "Head #%d d=%.1f age=%ds %s%n", e.getId(), e.distanceTo(mc.player), e.tickCount / 20, texture));
		}
	}

	/** @return Pfad der geschriebenen Datei oder null bei Fehler */
	public static Path write(Minecraft mc) {
		StringBuilder b = new StringBuilder();
		b.append("BlazeUtils ").append(BlazeUtilsClient.modVersion()).append(" Dump ").append(LocalDateTime.now()).append("\n\n");

		b.append("== State ==\n");
		b.append("Tracker: ").append(BlazeUtils.TRACKER.state()).append("  Run: ").append(BlazeUtils.TRACKER.current()).append('\n');
		b.append("Scan: boss=").append(BlazeUtils.SCAN.bossFound).append(" hp=").append(BlazeUtils.SCAN.bossHp)
				.append(" att=").append(BlazeUtils.SCAN.attunement).append(' ').append(BlazeUtils.SCAN.hitsLeft)
				.append(" demons=").append(BlazeUtils.SCAN.demonsVisible)
				.append('\n');
		b.append("Area: '").append(BlazeUtils.area).append("'\n");

		// Profit-Diagnose (Nutzer: „Profit macht meistens nix“)
		b.append("\n== Profit ==\n");
		var cfg = BlazeUtils.config();
		var prices = BlazeUtils.PRICES;
		b.append("D2 on: ").append(cfg != null && cfg.feature("D2")).append("  prices known: ").append(prices.known())
				.append("  last update: ").append(prices.lastUpdateMillis() <= 0 ? "never" : (System.currentTimeMillis() - prices.lastUpdateMillis()) / 1000 + " s ago")
				.append("  last try: ").append(prices.lastAttemptMillis() <= 0 ? "never" : (System.currentTimeMillis() - prices.lastAttemptMillis()) / 1000 + " s ago")
				.append("  error: '").append(prices.lastError()).append("'\n");
		b.append("BIN source: ").append(prices.binSourceUsed().isEmpty() ? "none" : prices.binSourceUsed())
				.append("  BIN age: ").append(prices.lastBinsMillis() <= 0 ? "never" : (System.currentTimeMillis() - prices.lastBinsMillis()) / 1000 + " s").append('\n');
		var mayor = prices.mayor();
		b.append("Mayor: ").append(mayor.known() ? mayor.name() + " (minister " + (mayor.minister().isEmpty() ? "none" : mayor.minister()) + ") " + mayor.perks() : "unknown")
				.append("  half price: ").append(BlazeUtils.halfPrice()).append("  slayer XP: x").append(BlazeUtils.slayerXpMultiplier())
				.append("  purse: ").append(BlazeUtils.lastPurse).append('\n');
		b.append("Session: kills=").append(BlazeUtils.SESSION.kills()).append(" fails=").append(BlazeUtils.SESSION.fails())
				.append(" stopped=").append(BlazeUtils.SESSION.stopped()).append(" profit=").append(Math.round(BlazeUtils.sessionProfit))
				.append(" profitKills=").append(BlazeUtils.SESSION_PROFIT.size()).append('\n');
		var runs = BlazeUtils.SESSION.runs();
		for (int i = Math.max(0, runs.size() - 20); i < runs.size(); i++) {
			var r = runs.get(i);
			b.append("Run ").append(i + 1).append(": ").append(r.outcome()).append(" T").append(r.tier() == null ? "?" : r.tier().number)
					.append(" partial=").append(r.partial).append(" sim=").append(r.simulated).append(" cocoon=").append(r.cocooned()).append(" bank=").append(r.questCost())
					.append(" purse=").append(r.purseCharge()).append('\n');
			if (cfg != null) {
				// Aufschlüsselung wie im Session-Panel: Drops (nach Gebühr) + Derelict-Schätzung − Questkosten
				var items = r.drops().stream().map(d -> new dev.blazeutils.core.loot.ProfitCalc.Item(d.item(), d.amount())).toList();
				double mf = BlazeUtils.runMagicFind(r);
				var res = dev.blazeutils.core.loot.ProfitCalc.run(r.tier(), items, prices::price, cfg.sellTaxPercent,
						BlazeUtils.questCost(r), mf, cfg.includeDerelict && r.outcome() == dev.blazeutils.core.state.Run.Outcome.KILLED);
				b.append(String.format(java.util.Locale.ROOT, "   = drops %,.0f + derelict %,.0f - cost %,.0f = %,.0f (unpriced %d, mf %.0f)%n",
						res.dropValue(), res.derelictValue(), res.cost(), res.profit(), res.unpriced(), mf));
			}
			for (var d : r.drops()) {
				var pr = prices.price(d.item());
				var q = prices.quote(d.item());
				b.append("   ").append(d.amount()).append("x '").append(d.item()).append("' -> ")
						.append(pr.isPresent() ? Math.round(pr.getAsDouble()) : "NO PRICE")
						.append(q == null ? "" : String.format(java.util.Locale.ROOT, "  [instant %.0f, offer %.0f, bin %.0f, npc %.0f]",
								q.instantSell(), q.sellOffer(), q.lowestBin(), q.npc())).append('\n');
			}
		}
		for (String probe : new String[]{"Derelict Ashe", "Kelvin Inverter", "Scorched Power Crystal", "Blaze Ashes", "Archfiend Dice", "High Class Archfiend Dice", "Mana Disintegrator", "Inferno Fragment"}) {
			var pr = prices.price(probe);
			b.append("price '").append(probe).append("' = ").append(pr.isPresent() ? Math.round(pr.getAsDouble()) : "NO PRICE").append('\n');
		}

		questCosts(b);
		dev.blazeutils.Slayers.dump(b);
		gear(b, mc);

		b.append("\n== Signals (newest first, seconds ago) ==\n");
		long nowSig = BlazeUtils.now();
		for (var e : BlazeUtils.SIGNALS.entries()) {
			b.append(String.format(java.util.Locale.ROOT, "%7.1f  %-7s %s%s%n", (nowSig - e.at()) / 1000.0, e.kind(), e.text(),
					e.repeats() > 1 ? "  (x" + e.repeats() + ")" : ""));
		}

		b.append("\n== Sidebar (raw | cleaned) ==\n");
		b.append("Title: ").append(SidebarReader.title(mc)).append('\n');
		b.append("Actionbar: ").append(ActionBarReader.last()).append('\n');
		for (String line : SidebarReader.rawLines(mc)) {
			b.append(line).append("   |   ").append(Text.clean(line)).append('\n');
		}

		b.append("\n== Named entities (≤ 20 blocks) ==\n");
		if (mc.level != null && mc.player != null) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e == mc.player || e.distanceTo(mc.player) > 20) continue;
				Component name = e.getCustomName();
				if (name == null) continue;
				b.append(String.format(Locale.ROOT, "%-16s #%-7d %7.1f %6.1f %7.1f  d=%5.1f  \"%s\"  |  \"%s\"%n",
						EntityType.getKey(e.getType()).getPath(), e.getId(), e.getX(), e.getY(), e.getZ(), e.distanceTo(mc.player),
						name.getString(), Text.clean(name.getString())));
			}
		}

		b.append("\n== Last chat lines (raw) ==\n");
		for (String c : CHAT) b.append(c).append('\n');

		b.append("\n== Hidden chat lines ==\n");
		b.append("Hiding: ").append(ChatDisplay.hides()).append("  quiet boss fight: ").append(BlazeUtils.config().feature("G14"))
				.append("  waiting: ").append(ChatDisplay.waiting()).append('\n');
		for (var r : BlazeUtils.config().chat.hideLines) b.append(r.hidden).append("x  ").append(r.text).append("  any=").append(r.any).append('\n');

		b.append("\n== Hotbar ==\n");
		if (mc.player != null) {
			for (int i = 0; i < 9; i++) {
				ItemStack stack = mc.player.getInventory().getItem(i);
				if (stack.isEmpty()) continue;
				b.append(i).append(": ").append(stack.getHoverName().getString()).append('\n');
				ItemLore lore = stack.getComponents().get(DataComponents.LORE);
				if (lore != null) {
					for (Component line : lore.lines()) b.append("     ").append(line.getString()).append('\n');
				}
			}
		}

		try {
			Path dir = ConfigManager.dataDir().resolve("dumps");
			Files.createDirectories(dir);
			Path file = dir.resolve("dump-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".txt");
			Files.writeString(file, b.toString(), StandardCharsets.UTF_8);
			return file;
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Dump failed", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Dump failed", e);
			return null;
		}
	}
}
