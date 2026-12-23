package io.github.dalexen.bevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** The panel docked to the left edge that holds the title screen and pause screen menus. */
public final class Sidebar {
	public static final int PADDING = 12;
	private static final int GAP = 4;
	private static final int ICON_SIZE = 20;
	/** Space above the dock, which the dividing line sits in. */
	private static final int DOCK_MARGIN = 9;
	private static final float SLIDE_MILLIS = 220.0F;

	private Sidebar() {
	}

	/** The width of the panel: two fifths of the screen, within limits that suit the logo and the buttons. */
	public static int width(final Screen screen) {
		return Math.min(Mth.clamp((int)(screen.width * 0.4F), 172, 204), screen.width);
	}

	/** The width between the paddings, which is how wide the buttons are. */
	public static int contentWidth(final Screen screen) {
		return width(screen) - PADDING * 2;
	}

	/** How much the vanilla logo, 256 wide, shrinks to fit. */
	public static float logoScale(final Screen screen) {
		return contentWidth(screen) / 256.0F;
	}

	/** How far left of its resting place the panel is, as it slides in. */
	public static float slide(final Screen screen, final long openedAt) {
		float left = 1.0F - Mth.clamp((Util.getMillis() - openedAt) / SLIDE_MILLIS, 0.0F, 1.0F);
		return -width(screen) * left * left * left;
	}

	/** Draws the panel with its accent line and a soft shadow on the side of the world. */
	public static void extractPanel(final GuiGraphicsExtractor graphics, final Screen screen) {
		int right = width(screen);
		int height = screen.height;
		graphics.fill(0, 0, right, height, Palette.alpha(Palette.INK, 0xD8));
		graphics.fill(right, 0, right + 1, height, Palette.ACCENT);
		graphics.fill(right + 1, 0, right + 2, height, Palette.alpha(Palette.OUTLINE, 0xC0));
		for (int i = 0; i < 10; i++) {
			graphics.fill(right + 2 + i, 0, right + 3 + i, height, Palette.alpha(Palette.OUTLINE, 0x50 - i * 8));
		}
	}

	/** Where the header starts, and where the dock starts. The dock is empty when a menu has no icons. */
	public record Layout(int headerTop, int dockTop, boolean hasDock) {
	}

	/**
	 * Moves the widgets of a vanilla style menu into the panel. Rows stay rows, so buttons that other mods add end up
	 * next to the ones they were placed beside. Rows made only of icons move to a dock at the foot of the panel.
	 *
	 * @param header the height to leave free above the first row
	 * @param footer the height to leave free below the dock
	 */
	public static Layout arrange(final Screen screen, final Font font, final List<AbstractWidget> widgets, final int header, final int footer) {
		Map<Integer, List<AbstractWidget>> byHeight = new TreeMap<>();
		for (AbstractWidget widget : widgets) {
			if (!(widget instanceof StringWidget) && !(widget instanceof PlainTextButton)) {
				byHeight.computeIfAbsent(widget.getY(), y -> new ArrayList<>()).add(widget);
			}
		}

		List<List<AbstractWidget>> rows = new ArrayList<>();
		List<AbstractWidget> icons = new ArrayList<>();
		for (List<AbstractWidget> row : byHeight.values()) {
			row.sort(Comparator.comparingInt(AbstractWidget::getX));
			if (row.stream().allMatch(Sidebar::isIcon)) {
				icons.addAll(row);
			} else {
				rows.add(row);
			}
		}

		int width = contentWidth(screen);
		int dockTop = placeDock(icons, width, screen.height - footer);
		int bottom = icons.isEmpty() ? dockTop : dockTop - DOCK_MARGIN;
		splitCrampedRows(rows, font, width, bottom - header - PADDING);

		int total = header + rows.stream().mapToInt(row -> rowHeight(row) + GAP).sum();
		int top = Math.max(Math.min(PADDING, bottom - total), (bottom - total) / 2);
		int y = top + header;
		for (List<AbstractWidget> row : rows) {
			placeRow(row, y, width);
			y += rowHeight(row) + GAP;
		}

		return new Layout(top, dockTop, !icons.isEmpty());
	}

	/** Lines the icons up from the left, on as many lines as they need, and returns the top of the first line. */
	private static int placeDock(final List<AbstractWidget> icons, final int width, final int bottom) {
		int perLine = Math.max(1, (width + GAP) / (ICON_SIZE + GAP));
		int lines = (icons.size() + perLine - 1) / perLine;
		int top = bottom - Math.max(0, lines * (ICON_SIZE + GAP) - GAP);
		for (int i = 0; i < icons.size(); i++) {
			icons.get(i).setPosition(PADDING + i % perLine * (ICON_SIZE + GAP), top + i / perLine * (ICON_SIZE + GAP));
		}

		return top;
	}

	/** Draws the line between the buttons and the dock, if there is a dock. */
	public static void extractDockLine(final GuiGraphicsExtractor graphics, final Screen screen, final Layout layout) {
		if (layout.hasDock()) {
			int y = layout.dockTop() - DOCK_MARGIN + 2;
			graphics.fill(PADDING, y, PADDING + contentWidth(screen), y + 1, Palette.alpha(Palette.EDGE, 0xA0));
		}
	}

	/** Gives each button its own row when a label would not fit beside its neighbour and there is height to spare. */
	private static void splitCrampedRows(final List<List<AbstractWidget>> rows, final Font font, final int width, final int room) {
		int used = rows.stream().mapToInt(row -> rowHeight(row) + GAP).sum();
		for (int i = 0; i < rows.size(); i++) {
			List<AbstractWidget> row = rows.get(i);
			int share = (width - GAP * (row.size() - 1)) / row.size();
			boolean cramped = row.size() > 1 && row.stream().anyMatch(widget -> !isIcon(widget) && font.width(widget.getMessage()) + 8 > share);
			int extra = (row.size() - 1) * (rowHeight(row) + GAP);
			if (cramped && row.stream().noneMatch(Sidebar::isIcon) && used + extra <= room) {
				used += extra;
				rows.remove(i);
				for (AbstractWidget widget : row) {
					rows.add(i++, List.of(widget));
				}

				i--;
			}
		}
	}

	/** Spreads a row over the full width. Icons keep their size and buttons share what is left. */
	private static void placeRow(final List<AbstractWidget> row, final int y, final int width) {
		int icons = (int)row.stream().filter(Sidebar::isIcon).count();
		int wide = row.size() - icons;
		int free = width - GAP * (row.size() - 1) - row.stream().filter(Sidebar::isIcon).mapToInt(AbstractWidget::getWidth).sum();
		int x = PADDING;
		int placed = 0;
		for (AbstractWidget widget : row) {
			if (!isIcon(widget)) {
				// Spread the rounding so that the last button always ends flush with the panel's padding.
				widget.setWidth(free * (placed + 1) / wide - free * placed / wide);
				placed++;
			}

			widget.setPosition(x, y);
			x += widget.getWidth() + GAP;
		}
	}

	/** Whether a widget is one of the small square buttons. */
	private static boolean isIcon(final AbstractWidget widget) {
		return widget.getWidth() <= ICON_SIZE;
	}

	/** The height of the tallest widget in a row. */
	private static int rowHeight(final List<AbstractWidget> row) {
		return row.stream().mapToInt(AbstractWidget::getHeight).max().orElse(0);
	}
}
