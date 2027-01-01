package dev.blazeutils.hud;

import dev.blazeutils.core.attributes.FusionBook.Recipe;
import dev.blazeutils.core.attributes.FusionBook.Shard;
import dev.blazeutils.core.attributes.FusionPlan;
import dev.blazeutils.core.attributes.FusionPlan.Line;
import dev.blazeutils.core.text.Fmt;

import java.util.List;

/** U3: Rezeptbaum zum Ablesen. Oben steht der gesuchte Shard, eingerückt darunter, woraus man ihn fusioniert. Gekauftes hat keinen Kasten. */
public final class FusionTree {
	private FusionTree() {
	}

	/**
	 * @param row so hoch ist eine Zeile, samt einem Pixel Abstand zur nächsten
	 * @return die Zeile unter der Maus, null = keine
	 */
	public static Line draw(Canvas c, FusionPlan plan, int x, int y, int right, int row, boolean german) {
		List<Line> lines = plan.tree();
		Line hovered = null;
		int deepest = lines.stream().mapToInt(Line::depth).max().orElse(0), indent = Math.min(14, 42 / Math.max(1, deepest)), stem = Math.min(6, indent / 2);
		int wire = Theme.alpha(Theme.light(ShardIcon.color(plan.shard().rarity()), .3f), 0x90);
		int[] drawn = new int[deepest + 1]; // je Ebene: bis hier geht der senkrechte Strich schon
		for (Line l : lines) {
			int left = x + l.depth() * indent, bottom = y + row - 1, middle = (y + bottom) / 2;
			if (l.depth() > 0) {
				int down = left - indent + stem;
				c.g.fill(down, drawn[l.depth() - 1], down + 1, middle, wire);
				c.g.fill(down, middle, left, middle + 1, wire);
				drawn[l.depth() - 1] = middle + 1;
			}
			drawn[l.depth()] = bottom;
			if (c.visible(y, bottom)) {
				boolean hover = c.hover(left, y, right, bottom + 1);
				line(c, l, left, y, right, bottom, hover, german);
				if (hover) {
					hovered = l;
					explain(c, plan, l, german);
				}
			}
			y += row;
		}
		return hovered;
	}

	private static void line(Canvas c, Line l, int x, int y, int right, int bottom, boolean hover, boolean german) {
		int icon = bottom - y - 2, ty = y + (bottom - y - 7) / 2, tx = x + icon + 7;
		if (l.step() != null) {
			c.g.fill(x, y, right, bottom, Theme.alpha(Theme.GOOD, hover ? 0x28 : 0x16));
			Ui.frame(c.g, x, y, right, bottom, Theme.alpha(Theme.GOOD, 0x50));
			String how = l.below() ? "see below" : "fuse " + Fmt.grouped(l.step().crafts(), german) + "×";
			c.textRight(how, right - 4, ty, l.below() ? Theme.TEXT_2 : Theme.GOOD);
			right -= 8 + c.font.width(how);
		}
		ShardIcon.draw(c.g, l.shard().id(), x + 3, y + 1, icon);
		c.text(Ui.cut(c.font, amount(l.amount(), l.shard(), german), right - tx), tx, ty, Theme.light(ShardIcon.color(l.shard().rarity()), l.step() == null ? .1f : .3f));
	}

	private static void explain(Canvas c, FusionPlan plan, Line l, boolean german) {
		Shard s = l.shard();
		c.tip(amount(l.amount(), s, german) + " Shard", Theme.light(ShardIcon.color(s.rarity()), .4f));
		if (l.step() == null) {
			if (plan.steps().stream().anyMatch(t -> t.result() == s)) c.tip("Buying these is cheaper than one more fusion.", Theme.TEXT_2);
		} else if (l.below()) {
			c.tip("You fuse them all at once further down.", Theme.TEXT_2);
		} else {
			Recipe r = l.step().recipe();
			c.tip("One fusion", Theme.TEXT_3, amount(r.first().fuseAmount(), r.first(), german) + " + " + amount(r.second().fuseAmount(), r.second(), german), Theme.TEXT);
			c.tip("You get", Theme.TEXT_3, amount(r.amount(), s, german), Theme.TEXT);
		}
	}

	/** „1,920× Drybark“ */
	public static String amount(int n, Shard s, boolean german) {
		return Fmt.grouped(n, german) + "× " + s.name();
	}
}
