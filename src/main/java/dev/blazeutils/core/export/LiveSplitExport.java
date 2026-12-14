package dev.blazeutils.core.export;

import java.util.List;
import java.util.Locale;

/**
 * Q8: PB-Splits als LiveSplit-Datei (.lss). Enthält Segmente, PB-Zwischenzeiten und beste Abschnitte (Gold).
 */
public final class LiveSplitExport {
	private LiveSplitExport() {
	}

	/** LiveSplit-Zeitformat „00:02:41.3000000“. */
	static String time(long ms) {
		long h = ms / 3_600_000, m = ms / 60_000 % 60, s = ms / 1000 % 60, rest = ms % 1000;
		return String.format(Locale.ROOT, "%02d:%02d:%02d.%03d0000", h, m, s, rest);
	}

	static String xml(String s) {
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}

	public static String lss(String category, List<String> segmentNames, long[] pbEnds, long[] bestSegments) {
		StringBuilder b = new StringBuilder();
		b.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<Run version=\"1.7.0\">\n");
		b.append("  <GameName>Hypixel SkyBlock</GameName>\n");
		b.append("  <CategoryName>").append(xml(category)).append("</CategoryName>\n");
		b.append("  <Offset>00:00:00</Offset>\n  <AttemptCount>0</AttemptCount>\n  <AttemptHistory />\n  <Segments>\n");
		for (int i = 0; i < segmentNames.size(); i++) {
			b.append("    <Segment>\n      <Name>").append(xml(segmentNames.get(i))).append("</Name>\n      <Icon />\n");
			b.append("      <SplitTimes>\n        <SplitTime name=\"Personal Best\">");
			if (pbEnds != null && i < pbEnds.length && pbEnds[i] > 0) b.append("<RealTime>").append(time(pbEnds[i])).append("</RealTime>");
			b.append("</SplitTime>\n      </SplitTimes>\n      <BestSegmentTime>");
			if (bestSegments != null && i < bestSegments.length && bestSegments[i] > 0) b.append("<RealTime>").append(time(bestSegments[i])).append("</RealTime>");
			b.append("</BestSegmentTime>\n      <SegmentHistory />\n    </Segment>\n");
		}
		b.append("  </Segments>\n  <AutoSplitterSettings />\n</Run>\n");
		return b.toString();
	}
}
