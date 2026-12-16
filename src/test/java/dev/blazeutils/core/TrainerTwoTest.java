package dev.blazeutils.core;

import dev.blazeutils.core.stats.Sparkline;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TrainerTwoTest {
	@Test
	void sparklineAndTrace() {
		assertEquals("▁▅█", Sparkline.of(List.of(0.0, 5.0, 10.0)));
		assertEquals(List.of(1.5, 3.5), Sparkline.shrink(List.of(1.0, 2.0, 3.0, 4.0), 2));
		Sparkline.Trace tr = new Sparkline.Trace(1_000);
		tr.add(100, 10);
		tr.add(900, 20);
		tr.add(3_100, 40); // Lücke bei 1 und 2
		tr.mark(3_000);
		assertEquals(List.of(15.0, 0.0, 0.0, 40.0), tr.values());
		assertEquals("▄▁▁│█", Sparkline.withMarks(tr.values(), tr.marks()));
		assertArrayEquals(new int[]{15, 0, 0, 40}, tr.encode());
	}
}
