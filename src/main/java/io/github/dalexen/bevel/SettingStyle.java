package io.github.dalexen.bevel;

/** How a button or slider is drawn. Every widget has one, and it is {@link #NORMAL} outside the settings screens. */
public enum SettingStyle {
	/** As in every other menu, with the label in the middle. */
	NORMAL,
	/** A line in a list of settings: the name on the left, and the value, switch or arrow on the right. */
	ROW,
	/** A large button on the main options screen, with an icon. */
	TILE;

	/** Implemented by every widget. */
	public interface Holder {
		/** How this widget is drawn. */
		SettingStyle bevel$style();

		/** Changes how this widget is drawn from the next frame on. */
		void bevel$setStyle(SettingStyle style);
	}

	/** The style of any widget. */
	public static SettingStyle of(final Object widget) {
		return ((Holder)widget).bevel$style();
	}

	/** Sets the style of any widget. */
	public static void set(final Object widget, final SettingStyle style) {
		((Holder)widget).bevel$setStyle(style);
	}
}
