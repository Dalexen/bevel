package io.github.dalexen.bevel;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * Draws the splash text on its own strip below the logo.
 *
 * <p>The game pins the splash to the corner of a logo in the middle of the screen, where it has all the room it wants. In
 * Bevel's narrow sidebar that made it cross the edge of the panel and shrink until nobody could read it. Here it is
 * wrapped, scaled and tilted to fit whatever it says, because resource packs can bring their own splashes, fonts and
 * formatting codes, and any of those can change how wide the text is.
 */
public final class SplashText {
	/** The height that the title screen keeps free for the splash. */
	public static final int HEIGHT = 26;
	private static final int LINE_HEIGHT = 9;
	private static final int MOST_LINES = 3;
	private static final float LARGEST = 1.3F;
	/** How far one end of the text may be above the other. */
	private static final float SINGLE_LINE_RISE = 9.0F;
	private static final float WRAPPED_RISE = 3.0F;
	private static final float STEEPEST = (float)Math.toRadians(9.0);

	private SplashText() {
	}

	/** Text that has been broken into lines, and the scale at which those lines fit. */
	public record Fit(List<FormattedCharSequence> lines, int width, float scale) {
	}

	/** Uses as few lines as it can without shrinking the text, and otherwise whatever leaves it largest. */
	public static Fit fit(final Font font, final Component text, final int room) {
		Fit best = null;
		int whole = font.width(text);
		for (int count = 1; count <= MOST_LINES; count++) {
			// Lines never break evenly, so allow each a little more than its share.
			int wrapAt = count == 1 ? Integer.MAX_VALUE : whole / count + 24;
			List<FormattedCharSequence> lines = font.split(text, wrapAt);
			int width = Math.max(lines.stream().mapToInt(font::width).max().orElse(0), 1);
			float rise = lines.size() > 1 ? WRAPPED_RISE : SINGLE_LINE_RISE;
			float scale = Math.min(LARGEST, Math.min((float)room / width, (HEIGHT - rise) / (Math.max(lines.size(), 1) * LINE_HEIGHT)));
			if (best == null || scale > best.scale) {
				best = new Fit(lines, width, scale);
			}

			if (best.scale >= 1.0F) {
				break;
			}
		}

		return best;
	}

	/** Draws the text around a middle point, no wider than {@code room} even when it is at its largest. */
	public static void extract(
		final GuiGraphicsExtractor graphics, final Font font, final Component text, final float middleX, final float middleY, final int room, final float alpha
	) {
		if (text.getString().isBlank() || alpha < 0.02F) {
			return;
		}

		Fit fit = fit(font, text, room);
		// The same beat as the original: twice a second, but shrinking from full size so that it never outgrows its room.
		float beat = 1.0F - 0.06F * Mth.abs(Mth.sin((float)(Util.getMillis() % 1000L) / 1000.0F * (float)(Math.PI * 2)));
		float rise = fit.lines.size() > 1 ? WRAPPED_RISE : SINGLE_LINE_RISE;
		float tilt = Math.min(STEEPEST, rise / (fit.width * fit.scale));
		graphics.pose().pushMatrix();
		graphics.pose().translate(middleX, middleY);
		graphics.pose().rotate(-tilt);
		graphics.pose().scale(fit.scale * beat, fit.scale * beat);
		int y = -(fit.lines.size() * LINE_HEIGHT - 1) / 2;
		for (FormattedCharSequence line : fit.lines) {
			// White here only sets the opacity. The splash brings its own colour, which a pack may have changed.
			graphics.text(font, line, -font.width(line) / 2, y, ARGB.white(alpha));
			y += LINE_HEIGHT;
		}

		graphics.pose().popMatrix();
	}
}
