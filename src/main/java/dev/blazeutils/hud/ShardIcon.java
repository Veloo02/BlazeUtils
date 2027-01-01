package dev.blazeutils.hud;

import dev.blazeutils.core.attributes.ShardRarity;
import dev.blazeutils.mc.Heads;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2f;

/**
 * U2: Bild eines Attribut-Shards in jeder Größe. Das Spiel selbst rechnet Items nur in 16 Pixeln aus, vergrößert wären sie grob. Deshalb
 * zeichnen wir die drei sichtbaren Seiten des Würfels direkt aus seiner Textur, mit demselben Blickwinkel wie im Inventar.
 */
public final class ShardIcon {
	/** Blick 45° von der Seite und 30° von oben: So weit reicht eine Kante der Länge 1 nach rechts und nach oben, und so hoch ist der Würfel. */
	private static final float ACROSS = .70711f, RISE = .35355f, TALL = .86603f;
	/** Ganzer Würfel der Kantenlänge 1, oberste bis unterste Ecke. */
	private static final float HEIGHT = TALL + 2 * RISE;
	/** Licht wie bei Blöcken im Inventar: oben hell, links etwas dunkler, rechts am dunkelsten. */
	private static final int TOP = 0xFFFFFFFF, SIDE = 0xFFCCCCCC, FRONT = 0xFFA6A6A6, LOADING = 0xFF3A3A40;

	private ShardIcon() {
	}

	/** Farbe einer Seltenheit. */
	public static int color(ShardRarity r) {
		return switch (r) {
			case COMMON -> 0xFFB9C2D0;
			case UNCOMMON -> 0xFF22C55E;
			case RARE -> 0xFF338CED;
			case EPIC -> 0xFFA855F7;
			case LEGENDARY -> 0xFFF59E0B;
		};
	}

	/** @param x linke, @param y obere Kante, @param size Höhe des Bildes (es ist etwas schmaler als hoch und sitzt in der Mitte) */
	public static void draw(GuiGraphicsExtractor g, String shard, float x, float y, float size) {
		String look = Heads.shardLook(shard);
		if (look == null) look = "";
		float mx = x + size / 2, my = y + size / 2, edge = size / HEIGHT;
		switch (look) {
			case "minecraft:sunflower" -> flat(g, x, y, size);
			case "minecraft:zombie_head" -> head(g, texture("entity/zombie/zombie"), 64, mx, my, edge);
			case "minecraft:wither_skeleton_skull" -> head(g, texture("entity/skeleton/wither_skeleton"), 32, mx, my, edge);
			case "minecraft:sea_lantern" -> block(g, texture("block/sea_lantern"), 80, mx, my, edge); // fünf Bilder übereinander, wir nehmen das erste
			default -> {
				if (look.startsWith("minecraft:")) block(g, texture("block/" + look.substring(10)), 16, mx, my, edge);
				else head(g, look.isEmpty() ? null : Heads.skin(look), 64, mx, my, edge);
			}
		}
	}

	private static Identifier texture(String path) {
		return Identifier.withDefaultNamespace("textures/" + path + ".png");
	}

	private static void flat(GuiGraphicsExtractor g, float x, float y, float size) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size / 16);
		g.fakeItem(Items.SUNFLOWER.getDefaultInstance(), 0, 0);
		g.pose().popMatrix();
	}

	private static void block(GuiGraphicsExtractor g, Identifier t, int height, float mx, float my, float edge) {
		new Cube(g, t, 16, height, mx, my, edge).sides(0, 0, 0, 0, 0, 0, 16);
	}

	/** Kopf aus einer Spieler-Textur. Die Hut-Schicht ist 9 statt 8 Pixel groß und liegt außen herum. */
	private static void head(GuiGraphicsExtractor g, Identifier t, int height, float mx, float my, float edge) {
		Cube head = new Cube(g, t, 64, height, mx, my, edge * 8 / 9), hat = new Cube(g, t, 64, height, mx, my, edge);
		if (t != null) hat.inside(64, 56);
		head.sides(8, 0, 8, 8, 0, 8, 8);
		if (t != null) hat.sides(40, 0, 40, 8, 32, 8, 8);
	}

	/** @param texture null = nur graue Flächen, solange das Spiel die Textur noch lädt */
	private record Cube(GuiGraphicsExtractor g, Identifier texture, int width, int height, float mx, float my, float edge) {
		/** Oben, vorne (rechts im Bild) und die Seite (links im Bild). {@code u}/{@code v} = Ecke der jeweiligen Fläche in der Textur. */
		void sides(int topU, int topV, int frontU, int frontV, int sideU, int sideV, int pixels) {
			float a = edge * ACROSS, r = edge * RISE, h = edge * TALL;
			face(mx - a, my - h / 2, a, -r, a, r, topU, topV, pixels, pixels, TOP);
			face(mx - a, my - h / 2, a, r, 0, h, sideU, sideV, pixels, pixels, SIDE);
			face(mx, my - h / 2 + r, a, -r, 0, h, frontU, frontV, pixels, pixels, FRONT);
		}

		/** Die beiden hinteren Flächen der Hut-Schicht von innen, man sieht sie durch ihre Lücken. {@code u} = rechte Kante in der Textur. */
		void inside(int backU, int farU) {
			float a = edge * ACROSS, r = edge * RISE, h = edge * TALL;
			face(mx - a, my - h / 2, a, -r, 0, h, backU, 8, -8, 8, SIDE);
			face(mx, my - h / 2 - r, a, r, 0, h, farU, 8, -8, 8, SIDE);
		}

		/** Eine Fläche ab der Ecke (x, y): Ihre Oberkante geht um (ax, ay) weiter, ihre linke Kante um (bx, by). */
		private void face(float x, float y, float ax, float ay, float bx, float by, int u, int v, int uw, int vh, int light) {
			g.pose().pushMatrix();
			g.pose().mul(new Matrix3x2f(ax, ay, bx, by, x, y));
			if (texture == null) g.fill(0, 0, 1, 1, light & 0xFF000000 | mix(light & 0xFF));
			else g.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, u, v, 1, 1, uw, vh, width, height, light);
			g.pose().popMatrix();
		}

		private static int mix(int light) {
			int c = (LOADING & 0xFF) * light / 0xFF;
			return c << 16 | c << 8 | c;
		}
	}
}
