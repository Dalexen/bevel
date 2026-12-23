package io.github.dalexen.bevel;

/** Implemented by every slot, to remember where its menu wanted it before Bevel moved it. */
public interface HomeSlot {
	int bevel$homeX();

	int bevel$homeY();
}
