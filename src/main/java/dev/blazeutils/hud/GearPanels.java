package dev.blazeutils.hud;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.BlazeConfig.HudPos;
import dev.blazeutils.core.loot.DropRarity;
import dev.blazeutils.core.prep.FlareTimer;
import dev.blazeutils.core.prep.Loadout;
import dev.blazeutils.core.prep.PetCheck.Pet;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.mc.Heads;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;
import java.util.Map;

/** B42 Flare-Timer, E19 Pet, E18 Loadout: drei eigene HUD-Elemente, jedes für sich schaltbar (Nutzerwunsch). */
final class GearPanels {
	private static final int W = 112;
	/** Text rechts neben dem 16-px-Symbol. */
	private static final int TEXT_X = 21;
	/** Höhe einer Karte: zwei Textzeilen und der Strich darunter. */
	private static final int CARD_H = 21;
	/** So lange leuchtet ein Wechsel nach. */
	private static final long GLOW_MS = 1_500;

	private static ItemStack rocket;
	private static Map<Integer, String> loadoutNames = Map.of();
	private static String loadoutNamesFrom = "";

	private GearPanels() {
	}

	/** Platz des Elements belegen und in seinem Koordinatensystem zeichnen. */
	private static void frame(GuiGraphicsExtractor g, BlazeConfig cfg, String name, int w, int h, Runnable body) {
		HudPos p = HudRenderer.pos(cfg, name);
		int sw = Math.round(w * p.scale), sh = Math.round(h * p.scale);
		int[] at = HudRenderer.place(p, sw, sh);
		HudRenderer.BOUNDS.put(name, new int[]{at[0], at[1], at[0] + sw, at[1] + sh});
		HudRenderer.background(g, cfg, at[0], at[1], sw, sh);
		g.pose().pushMatrix();
		try {
			g.pose().translate(at[0], at[1]);
			g.pose().scale(p.scale, p.scale);
			body.run();
		} finally {
			g.pose().popMatrix();
		}
	}

	/** Nachleuchten eines Wechsels: 1 = gerade eben, 0 = vorbei. */
	private static float glow(BlazeConfig cfg, long since) {
		if (since < 0 || cfg.reduceMotion) return 0;
		return Math.max(0, 1 - (BlazeUtils.now() - since) / (float) GLOW_MS);
	}

	// ------------------------------------------------------------------ B42 Flare

	static void flare(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		FlareTimer.View live = BlazeUtils.FLARE.view(BlazeUtils.now());
		FlareTimer.View v = live == null && HudRenderer.previewAll
				? new FlareTimer.View(FlareTimer.Type.SOS, 134_000, 12, FlareTimer.State.RUNNING) : live;
		if (v == null) {
			HudRenderer.BOUNDS.remove("flare");
			return;
		}
		if (rocket == null) rocket = new ItemStack(Items.FIREWORK_ROCKET);
		int name = switch (v.type()) {
			case SOS -> DropRarity.EPIC;
			case ALERT -> DropRarity.RARE;
			case WARNING -> DropRarity.UNCOMMON;
		};
		boolean far = v.state() == FlareTimer.State.OUT_OF_RANGE;
		int time = v.ended() || v.leftMs() <= 10_000 ? Theme.BAD : v.leftMs() <= 30_000 ? Theme.WARN : HudRenderer.mainColor();
		String text = switch (v.state()) {
			case EXPIRED -> "expired";
			case TOO_FAR -> "too far away";
			default -> Fmt.timeShort(v.leftMs());
		};
		frame(g, cfg, "flare", W, CARD_H, () -> {
			g.fakeItem(rocket, 0, 1);
			Ui.text(g, font, v.type().label, TEXT_X, 0, 1, name, Ui.shadow);
			Ui.text(g, font, text, TEXT_X, 10, 1, time, Ui.shadow);
			if (far) Ui.textRight(g, font, "out of range", W, 10, 1, Theme.BAD);
			Ui.hairBar(g, 0, CARD_H - 1, W, v.fraction(), far ? Theme.BAD : time);
		});
	}

	// ------------------------------------------------------------------ E19 Pet

	static void pet(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		var state = BlazeUtils.PETS;
		boolean none = state.pet().name().isEmpty();
		if (none && !state.known() && !HudRenderer.previewAll) {
			HudRenderer.BOUNDS.remove("pet");
			return;
		}
		boolean sample = none && HudRenderer.previewAll;
		Pet pet = sample ? new Pet("Golden Dragon", 164, "6") : state.pet();
		double xp = sample ? 0.42 : state.progress();
		float glow = sample ? 0 : glow(cfg, state.since());
		int color = none && !sample ? Theme.TEXT_3 : DropRarity.forCode(pet.rarity());
		String name = none && !sample ? "No pet" : pet.name();
		ItemStack head = Heads.pet(pet.name());
		switch (cfg.petLayout) {
			case 1 -> petLine(g, font, cfg, pet, name, color, head, glow);
			case 2 -> petIcon(g, font, cfg, pet, color, head, glow);
			default -> petCard(g, font, cfg, pet, name, color, head, glow, xp, sample ? 12_000 : sinceSwap(state.since()));
		}
	}

	private static long sinceSwap(long since) {
		return since < 0 ? -1 : BlazeUtils.now() - since;
	}

	/** Kopf, Name in Seltenheitsfarbe, Level mit XP, Zeit seit dem Wechsel; der Strich zeigt den Weg bis zum höchsten Level. */
	private static void petCard(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, Pet pet, String name, int color, ItemStack head,
								float glow, double xp, long swapped) {
		frame(g, cfg, "pet", W, CARD_H, () -> {
			slot(g, head, color, glow);
			Ui.text(g, font, font.plainSubstrByWidth(name, W - TEXT_X), TEXT_X, 0, 1, color, Ui.shadow);
			int right = W;
			if (swapped >= 0 && swapped < 3_600_000) {
				String ago = Fmt.timeShort(swapped);
				Ui.textRight(g, font, ago, W, 10, 1, Theme.TEXT_3);
				right -= font.width(ago) + 4;
			}
			if (pet.level() < 0) return;
			String level = "Lvl " + pet.level();
			Ui.text(g, font, level, TEXT_X, 10, 1, HudRenderer.mainColor(), Ui.shadow);
			int x = TEXT_X + font.width(level) + 4;
			String extra = pet.isMax() ? "MAX" : xp >= 0 ? String.format(Locale.ROOT, "%.0f%%", Math.floor(xp * 100)) : "";
			if (!extra.isEmpty() && x + font.width(extra) <= right) Ui.text(g, font, extra, x, 10, 1, pet.isMax() ? Theme.GOLD : Theme.TEXT_2, Ui.shadow);
			Ui.hairBar(g, 0, CARD_H - 1, W, pet.toMax(Math.max(0, xp)), color);
		});
	}

	private static void petLine(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, Pet pet, String name, int color, ItemStack head, float glow) {
		String level = pet.level() < 0 ? "" : " " + pet.level();
		int w = 14 + font.width(name + level);
		frame(g, cfg, "pet", w, 10, () -> {
			if (glow > 0) g.fill(0, 0, 10, 10, Theme.withAlpha(color, 0.6f * glow));
			g.pose().pushMatrix();
			g.pose().scale(10 / 16f, 10 / 16f);
			g.fakeItem(head, 0, 0);
			g.pose().popMatrix();
			Ui.text(g, font, name, 14, 1, 1, color, Ui.shadow);
			Ui.text(g, font, level, 14 + font.width(name), 1, 1, Theme.TEXT_2, Ui.shadow);
		});
	}

	/** Nur der Kopf, das Level unten rechts wie eine Stückzahl. */
	private static void petIcon(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, Pet pet, int color, ItemStack head, float glow) {
		frame(g, cfg, "pet", 18, 18, () -> {
			slot(g, head, color, glow);
			if (pet.level() >= 0) Ui.textRight(g, font, "" + pet.level(), 18, 10, 1, color);
		});
	}

	private static void slot(GuiGraphicsExtractor g, ItemStack head, int color, float glow) {
		if (glow > 0) g.fill(-1, 0, 17, 18, Theme.withAlpha(color, 0.6f * glow));
		g.fakeItem(head, 0, 1);
	}

	// ------------------------------------------------------------------ E18 Loadout

	static void loadout(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		int n = BlazeUtils.LOADOUT.active();
		if (n < 0 && !HudRenderer.previewAll) {
			HudRenderer.BOUNDS.remove("loadout");
			return;
		}
		if (n < 0) n = 1;
		if (!cfg.loadoutNames.equals(loadoutNamesFrom)) {
			loadoutNamesFrom = cfg.loadoutNames;
			loadoutNames = Loadout.names(loadoutNamesFrom);
		}
		String own = loadoutNames.get(n), label = "Loadout ", value = own == null ? "" + n : n + " · " + own;
		int lw = font.width(label);
		int color = glow(cfg, BlazeUtils.LOADOUT.since()) > 0 ? Theme.ACCENT : HudRenderer.mainColor();
		frame(g, cfg, "loadout", lw + font.width(value), 9, () -> {
			Ui.text(g, font, label, 0, 0, 1, Theme.TEXT_3, Ui.shadow);
			Ui.text(g, font, value, lw, 0, 1, color, Ui.shadow);
		});
	}
}
