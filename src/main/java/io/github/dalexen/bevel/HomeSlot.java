package io.github.dalexen.bevel;

/** Implemented by every slot, to remember where its menu wanted it before Bevel moved it. */
public interface HomeSlot {
	/** The x that the menu gave this slot, measured from the left of the panel. */
	int bevel$homeX();

	/** The y that the menu gave this slot, measured from the top of the panel. */
	int bevel$homeY();
}
