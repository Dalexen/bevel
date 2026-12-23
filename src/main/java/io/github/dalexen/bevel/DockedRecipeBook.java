package io.github.dalexen.bevel;

/** Implemented by the recipe book, which slides out from behind the panel it belongs to. */
public interface DockedRecipeBook {
	/** The narrowest screen, in GUI pixels, that fits the book beside the panel. */
	int MIN_SCREEN_WIDTH = 330;
	int WIDTH = 147;
	/** Between the book and where the game thinks the panel starts. The widened panel takes up all but one pixel of it. */
	int GAP = 4;
	int HEIGHT = 166;
	int TAB_WIDTH = 26;
	int TAB_HEIGHT = 28;
	/** From the foot of the book to the top of its tabs, with the gap that keeps it clear of the off-hand slot. */
	int RISE = HEIGHT + TAB_HEIGHT + 2;

	/** @param docked false leaves the book where the game puts it */
	void bevel$dock(boolean docked, int hotbarTop);

	/** @param openness 0 while the book is hidden, 1 once it is fully out */
	void bevel$setOpenness(float openness, int panelLeft);

	/** Where the left edge of the panel goes to make room for the book. */
	static int panelLeft(final int screenWidth, final int panelWidth) {
		return Math.max((screenWidth - panelWidth) / 2, WIDTH + GAP + 2);
	}
}
