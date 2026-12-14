package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.coach.AttunementTrainer;
import dev.blazeutils.core.model.Attunement;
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
 * M1 Attunement-Trainer: reines Übungsspiel in einem eigenen Bildschirm. Tasten wirken nur hier,
 * nichts davon erreicht das Spiel oder den Server.
 * 1/2 = Dolch wählen, R oder Rechtsklick = Attunement umschalten, Leertaste oder Linksklick = zuschlagen.
 */
public class TrainerScreen extends Screen {
	private static final int KEY_1 = 49, KEY_2 = 50, KEY_R = 82, KEY_SPACE = 32, KEY_ENTER = 257;

	private AttunementTrainer trainer;
	private String feedback = "";
	private int feedbackColor = Theme.TEXT_2;
	private boolean saved;
	private boolean newBest;

	public TrainerScreen() {
		super(Component.literal("Attunement-Trainer"));
		restart();
	}

	private void restart() {
		trainer = new AttunementTrainer(System.nanoTime(), BlazeUtils.now());
		feedback = "Warte auf den ersten Wechsel …";
		feedbackColor = Theme.TEXT_2;
		saved = false;
		newBest = false;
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
		Ui.textCentered(g, font, "Attunement-Trainer", cx, 12, 1.5f, Theme.TEXT);
		Ui.textCentered(g, font, "1/2 Dolch wählen · R/Rechtsklick umschalten · Leertaste/Linksklick zuschlagen · Esc zurück", cx, 30, 1, Theme.TEXT_3);

		if (trainer.finished()) {
			finish();
			Ui.textCentered(g, font, "Fertig!", cx, height / 2f - 40, 3, Theme.GOLD);
			Ui.textCentered(g, font, "Ø Reaktion " + trainer.averageMs() + " ms · Fehler " + trainer.errors() + " · Punkte " + trainer.score()
					+ (newBest ? "  · neuer Rekord!" : ""), cx, height / 2f, 1, Theme.TEXT);
			long best = BlazeUtils.records().trainerBest;
			if (best > 0) Ui.textCentered(g, font, "Rekord: " + best + " Punkte (kleiner ist besser)", cx, height / 2f + 14, 1, Theme.TEXT_3);
			Ui.textCentered(g, font, "Enter = nochmal", cx, height / 2f + 34, 1, Theme.TEXT_2);
			return;
		}

		// Ziel-Attunement groß in der Mitte (wie das Namensschild im Kampf)
		if (trainer.waiting()) {
			Ui.textCentered(g, font, "…", cx, height / 2f - 50, 3, Theme.TEXT_3);
		} else {
			Attunement a = trainer.target();
			Ui.textCentered(g, font, a.name(), cx, height / 2f - 50, 3, a.color);
		}
		Ui.textCentered(g, font, feedback, cx, height / 2f - 14, 1, feedbackColor);

		// Zwei Dolche wie in der Hotbar
		for (int slot = 0; slot < 2; slot++) {
			int x = cx - 90 + slot * 100, y = height / 2 + 10;
			boolean sel = trainer.selected() == slot;
			Ui.pixelRect(g, x, y, x + 80, y + 36, sel ? Theme.BG_HOVER : Theme.BG_RAISED);
			if (sel) g.fill(x, y + 34, x + 80, y + 36, Theme.ACCENT);
			Ui.textCentered(g, font, (slot + 1) + "  " + (slot == 0 ? "Twilight" : "Firedust"), x + 40, y + 6, 1, Theme.TEXT_2);
			Attunement d = trainer.dagger(slot);
			Ui.textCentered(g, font, d.name(), x + 40, y + 20, 1, d.color);
		}
		Ui.textCentered(g, font, "Runde " + Math.min(trainer.round() + 1, AttunementTrainer.ROUNDS) + "/" + AttunementTrainer.ROUNDS
				+ " · Fehler " + trainer.errors() + (trainer.averageMs() >= 0 ? " · Ø " + trainer.averageMs() + " ms" : ""), cx, height - 20, 1, Theme.TEXT_3);
	}

	private void finish() {
		if (saved) return;
		saved = true;
		var rec = BlazeUtils.records();
		long score = trainer.score();
		if (score > 0 && (rec.trainerBest <= 0 || score < rec.trainerBest)) {
			rec.trainerBest = score;
			newBest = true;
		}
		rec.trainerRuns++;
		rec.save();
	}

	private void hit() {
		var r = trainer.hit(BlazeUtils.now());
		switch (r) {
			case CORRECT -> {
				feedback = "Richtig!";
				feedbackColor = Theme.GOOD;
			}
			case WRONG -> {
				feedback = "Falsches Attunement – kein Schaden";
				feedbackColor = Theme.BAD;
			}
			case TOO_EARLY -> {
				feedback = "Noch kein Wechsel";
				feedbackColor = Theme.WARN;
			}
			default -> {
			}
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (trainer.finished()) {
			if (key == KEY_ENTER || key == KEY_SPACE) {
				restart();
				return true;
			}
			return super.keyPressed(event);
		}
		switch (key) {
			case KEY_1 -> trainer.select(0);
			case KEY_2 -> trainer.select(1);
			case KEY_R -> trainer.toggle();
			case KEY_SPACE -> hit();
			default -> {
				return super.keyPressed(event);
			}
		}
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (trainer.finished()) return super.mouseClicked(event, doubleClick);
		if (event.button() == 0) hit();
		else if (event.button() == 1) trainer.toggle();
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(new SettingsScreen(SettingsScreen.PAGE_EXTRAS, 0));
	}

	/** Für die Statuszeile im Menü. */
	public static String bestText() {
		long b = BlazeUtils.records().trainerBest;
		return b > 0 ? "Rekord " + b + " Punkte · " + BlazeUtils.records().trainerRuns + " Durchgänge" : "noch kein Durchgang";
	}
}
