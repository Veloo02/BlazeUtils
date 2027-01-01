package dev.blazeutils.mc;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Tasten- und Mauscodes zur Laufzeit nachschlagen: 26.2 nutzt GLFW, 26.3 SDL mit anderen Codes.
 * Nie feste Zahlen im Code verwenden. (Name „KeyCodes“, weil {@code ChatFilterSettings.Keys} schon existiert.)
 */
public final class KeyCodes {
	private KeyCodes() {
	}

	private static int code(String name) {
		return InputConstants.getKey(name).getValue();
	}

	public static final int LEFT = code("key.keyboard.left");
	public static final int RIGHT = code("key.keyboard.right");
	public static final int UP = code("key.keyboard.up");
	public static final int DOWN = code("key.keyboard.down");
	public static final int TAB = code("key.keyboard.tab");
	public static final int BACKSPACE = code("key.keyboard.backspace");
	public static final int ENTER = code("key.keyboard.enter");
	public static final int KP_ENTER = code("key.keyboard.keypad.enter");
	public static final int ESCAPE = code("key.keyboard.escape");
	public static final int V = code("key.keyboard.v");
	public static final int I = code("key.keyboard.i");
	public static final int MOUSE_LEFT = code("key.mouse.left");
	public static final int MOUSE_RIGHT = code("key.mouse.right");

	/** Tastatur-Typ: 26.2 KEYSYM, 26.3 KEYBOARD. */
	public static InputConstants.Type keyboard() {
		return InputConstants.getKey("key.keyboard.left").getType();
	}
}
