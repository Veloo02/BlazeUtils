package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.coach.PillarTrainer;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * M2 Säulen-Trainer: Übungsspiel im eigenen Bildschirm. Klicks wirken nur hier, nichts erreicht das Spiel.
 * 8 Treffer auf das wandernde Ziel in 7 s, 5 Runden.
 */
public class PillarTrainerScreen extends Screen {
	private static final int KEY_SPACE = 32, KEY_ENTER = 257;
	private static final int TOP = 44, BOTTOM_PAD = 30;

	private PillarTrainer trainer;
	private boolean saved, newBest;
	private long flashUntil;
	private int flashColor;

	public PillarTrainerScreen() {
		super(Component.literal("Säulen-Trainer"));
		restart();
	}

	private void restart() {
		trainer = new PillarTrainer(System.nanoTime(), BlazeUtils.now());
		saved = false;
		newBest = false;
	}

	private int areaH() {
		return Math.max(50, height - TOP - BOTTOM_PAD);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, Theme.BG_BASE);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		super.extractRenderState(g, mx, my, delta);
		Font font = Minecraft.getInstance().font;
		long now = BlazeUtils.now();
		trainer.tick(now);
		int cx = width / 2;
		Ui.textCentered(g, font, "Säulen-Trainer", cx, 12, 1.5f, Theme.TEXT);
		Ui.textCentered(g, font, "Klicke 8× auf die Säule, bevor sie nach 7 s explodiert · Esc zurück", cx, 30, 1, Theme.TEXT_3);

		if (trainer.finished()) {
			finish();
			Ui.textCentered(g, font, "Fertig!", cx, height / 2f - 40, 3, Theme.GOLD);
			Ui.textCentered(g, font, "Ø " + (trainer.averageMs() < 0 ? "–" : String.format(java.util.Locale.GERMANY, "%.2f s", trainer.averageMs() / 1000.0))
					+ " · explodiert " + trainer.failed() + " · Fehlklicks " + trainer.misses() + " · Punkte " + trainer.score()
					+ (newBest ? "  · neuer Rekord!" : ""), cx, height / 2f, 1, Theme.TEXT);
			long best = BlazeUtils.records().pillarTrainerBest;
			if (best > 0) Ui.textCentered(g, font, "Rekord: " + best + " Punkte (kleiner ist besser)", cx, height / 2f + 14, 1, Theme.TEXT_3);
			Ui.textCentered(g, font, "Enter = nochmal", cx, height / 2f + 34, 1, Theme.TEXT_2);
			return;
		}
		if (!trainer.active()) {
			Ui.textCentered(g, font, "Runde " + (trainer.round() + 1) + " – gleich geht's los …", cx, height / 2f, 1.5f, Theme.TEXT_2);
		} else {
			double[] t = trainer.target(now);
			int h = areaH();
			int tx = (int) Math.round(t[0] * width), ty = TOP + (int) Math.round(t[1] * h);
			int r = (int) Math.round(PillarTrainer.RADIUS * h);
			int col = now < flashUntil ? flashColor : 0xFFF97316;
			g.fill(tx - r, ty - r, tx + r, ty + r, col & 0x60FFFFFF);
			g.fill(tx - r / 2, ty - r, tx + r / 2, ty + r, col);
			long left = trainer.remainingMs(now);
			int tc = left <= 2_000 ? Theme.BAD : left <= 4_000 ? Theme.WARN : Theme.TEXT;
			Ui.textCentered(g, font, (left + 999) / 1000 + "s", tx, ty - r - 22, 1.5f, tc);
			Ui.textCentered(g, font, trainer.hitsLeft() + " Treffer", tx, ty - r - 10, 1, Theme.TEXT_2);
		}
		Ui.textCentered(g, font, "Runde " + Math.min(trainer.round() + 1, PillarTrainer.ROUNDS) + "/" + PillarTrainer.ROUNDS
				+ " · explodiert " + trainer.failed() + " · Fehlklicks " + trainer.misses(), cx, height - 20, 1, Theme.TEXT_3);
	}

	private void finish() {
		if (saved) return;
		saved = true;
		var rec = BlazeUtils.records();
		long score = trainer.score();
		if (score > 0 && (rec.pillarTrainerBest <= 0 || score < rec.pillarTrainerBest)) {
			rec.pillarTrainerBest = score;
			newBest = true;
		}
		rec.pillarTrainerRuns++;
		rec.save();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (trainer.finished() || event.button() != 0) return super.mouseClicked(event, doubleClick);
		long now = BlazeUtils.now();
		double x = event.x() / Math.max(1, width), y = (event.y() - TOP) / areaH();
		var r = trainer.click(now, x, y, width / (double) areaH());
		if (r != PillarTrainer.Click.IGNORED) {
			flashUntil = now + 80;
			flashColor = r == PillarTrainer.Click.HIT ? 0xFFFFFFFF : Theme.BAD;
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (trainer.finished() && (event.key() == KEY_ENTER || event.key() == KEY_SPACE)) {
			restart();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(new SettingsScreen(SettingsScreen.PAGE_EXTRAS, 0));
	}

	public static String bestText() {
		long b = BlazeUtils.records().pillarTrainerBest;
		return b > 0 ? "Rekord " + b + " Punkte · " + BlazeUtils.records().pillarTrainerRuns + " Durchgänge" : "noch kein Durchgang";
	}
}
