package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Bevel;
import io.github.dalexen.bevel.Palette;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One framed panel below the boss bars, with a player count, taller rows and your own row marked. */
@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
	@Unique
	private static final Identifier BEVEL$PANEL = Identifier.fromNamespaceAndPath(Bevel.ID, "player_list");
	@Unique
	private static final Component BEVEL$ONLINE = Component.translatable("multiplayer.status.online");
	@Unique
	private static final int BEVEL$SPECTATOR = 0x90FFFFFF;
	@Unique
	private static final int BEVEL$PADDING = 6;
	@Unique
	private static final int BEVEL$COLUMN_GAP = 4;
	@Unique
	private static final int BEVEL$ROWS_PER_COLUMN = 20;
	@Unique
	private static final int BEVEL$ROW_HEIGHT = 13;
	/** Rows are squeezed down to this on a full server. */
	@Unique
	private static final int BEVEL$MIN_ROW_HEIGHT = 9;
	@Unique
	private static final int BEVEL$HEAD_WIDTH = 11;
	@Unique
	private static final int BEVEL$PING_WIDTH = 15;
	@Unique
	private static final int BEVEL$HEARTS_WIDTH = 90;
	/** Hearts overlap to fit in this when there is more than one column. */
	@Unique
	private static final int BEVEL$NARROW_HEARTS_WIDTH = 45;
	@Unique
	private static final int BEVEL$MIN_WIDTH = 110;
	/** The line with the player count, and the accent below it. */
	@Unique
	private static final int BEVEL$TITLE_HEIGHT = 15;
	@Unique
	private static final float BEVEL$DROP_MILLIS = 160.0F;

	@Unique
	private long bevel$shownAt;

	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	private @Nullable Component footer;
	@Shadow
	private @Nullable Component header;
	@Shadow
	private boolean visible;

	@Shadow
	public abstract Component getNameForDisplay(PlayerInfo info);

	@Shadow
	private List<PlayerInfo> getPlayerInfos() {
		throw new AssertionError();
	}

	@Shadow
	protected abstract void extractPingIcon(GuiGraphicsExtractor graphics, int slotWidth, int xo, int yo, PlayerInfo info);

	@Shadow
	private void extractTablistHearts(final int yo, final int left, final int right, final UUID profileId, final GuiGraphicsExtractor graphics, final int score) {
		throw new AssertionError();
	}

	/** What is known about one player before the columns are measured. */
	@Unique
	private record Row(PlayerInfo info, Component name, int score, @Nullable Component scoreText) {
	}

	/** Remembers when the list was opened, for the motion. */
	@Inject(method = "setVisible", at = @At("HEAD"))
	private void bevel$startDrop(final boolean visible, final CallbackInfo ci) {
		if (visible && !this.visible) {
			this.bevel$shownAt = Util.getMillis();
		}
	}

	/** Replaces the vanilla list: measures everything first, then draws the panel, the lines of text and the rows. */
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void bevel$extractPanel(
		final GuiGraphicsExtractor graphics, final int screenWidth, final Scoreboard scoreboard, final @Nullable Objective objective, final CallbackInfo ci
	) {
		ci.cancel();
		Font font = this.minecraft.font;
		boolean hearts = objective != null && objective.getRenderType() == ObjectiveCriteria.RenderType.HEARTS;
		boolean heads = this.minecraft.getConnection().onlineMode();
		int nameWidth = 0;
		List<PlayerInfo> players = this.getPlayerInfos();
		int columns = Math.max(Mth.positiveCeilDiv(players.size(), BEVEL$ROWS_PER_COLUMN), 1);
		int perColumn = Mth.positiveCeilDiv(players.size(), columns);
		int heartsWidth = hearts ? columns > 1 ? BEVEL$NARROW_HEARTS_WIDTH : BEVEL$HEARTS_WIDTH : 0;
		int scoreWidth = heartsWidth;
		List<Row> rows = new ArrayList<>();
		for (PlayerInfo info : players) {
			Row row = this.bevel$row(info, scoreboard, objective, hearts);
			rows.add(row);
			nameWidth = Math.max(nameWidth, font.width(row.name));
			if (row.scoreText != null) {
				scoreWidth = Math.max(scoreWidth, font.width(row.scoreText) + 8);
			}
		}

		int maxWidth = screenWidth - 40;
		List<FormattedCharSequence> headerLines = this.header == null ? List.of() : font.split(this.header, maxWidth);
		List<FormattedCharSequence> footerLines = this.footer == null ? List.of() : font.split(this.footer, maxWidth);

		int fixedHeight = 2 * BEVEL$PADDING + BEVEL$TITLE_HEIGHT + bevel$textHeight(headerLines) + bevel$textHeight(footerLines);
		int room = graphics.guiHeight() - fixedHeight - 8;

		int gaps = (columns - 1) * BEVEL$COLUMN_GAP;
		int width = Math.max(columns * ((heads ? BEVEL$HEAD_WIDTH : 0) + nameWidth + scoreWidth + BEVEL$PING_WIDTH + 6) + gaps, BEVEL$MIN_WIDTH);
		for (FormattedCharSequence line : headerLines) {
			width = Math.max(width, font.width(line));
		}

		for (FormattedCharSequence line : footerLines) {
			width = Math.max(width, font.width(line));
		}

		int columnWidth = Mth.positiveCeilDiv(width - gaps, columns);
		width = columnWidth * columns + gaps;

		int rowHeight = Mth.clamp(room / Math.max(perColumn, 1), BEVEL$MIN_ROW_HEIGHT, BEVEL$ROW_HEIGHT);
		int height = fixedHeight + perColumn * rowHeight;
		// A crowded server with a long header or footer may not fit. Everything shrinks a little then, so no name is cut off.
		float scale = Math.min(1.0F, Math.min((screenWidth - 8.0F) / (width + 2 * BEVEL$PADDING), (graphics.guiHeight() - 8.0F) / height));
		int shownHeight = Mth.ceil(height * scale);
		// Below the boss bars, unless the list needs their space.
		int shownTop = Math.max(Math.min(this.bevel$belowBossBars(graphics.guiHeight()), graphics.guiHeight() - shownHeight - 4), 4);

		float hidden = 1.0F - Mth.clamp((Util.getMillis() - this.bevel$shownAt) / BEVEL$DROP_MILLIS, 0.0F, 1.0F);
		graphics.pose().pushMatrix();
		graphics.pose().translate(screenWidth / 2, shownTop - Math.round((shownTop + shownHeight) * hidden * hidden * hidden));
		graphics.pose().scale(scale, scale);
		// From here on, x is measured from the middle of the panel and y from its top.
		int left = -width / 2;
		graphics.blitSprite(
			RenderPipelines.GUI_TEXTURED, BEVEL$PANEL, left - BEVEL$PADDING, 0, width + 2 * BEVEL$PADDING, height
		);

		int y = bevel$extractLines(graphics, font, headerLines, 0, BEVEL$PADDING);
		if (!headerLines.isEmpty()) {
			y += 4;
		}

		String count = Integer.toString(this.minecraft.getConnection().getListedOnlinePlayers().size());
		graphics.text(font, BEVEL$ONLINE, left, y, Palette.LIGHT);
		graphics.text(font, count, left + width - font.width(count), y, Palette.ACCENT);
		graphics.fill(left, y + 11, left + width, y + 12, Palette.EDGE);
		graphics.fill(left, y + 11, left + Math.min(font.width(BEVEL$ONLINE), width), y + 12, Palette.ACCENT);
		y += BEVEL$TITLE_HEIGHT;

		for (int i = 0; i < rows.size(); i++) {
			int x = left + i / perColumn * (columnWidth + BEVEL$COLUMN_GAP);
			this.bevel$extractRow(graphics, font, rows.get(i), x, y + i % perColumn * rowHeight, columnWidth, rowHeight - 1, heads, heartsWidth);
		}

		bevel$extractLines(graphics, font, footerLines, 0, y + perColumn * rowHeight + 4);
		graphics.pose().popMatrix();
	}

	/** Looks up the name and score of a player. */
	@Unique
	private Row bevel$row(final PlayerInfo info, final Scoreboard scoreboard, final @Nullable Objective objective, final boolean hearts) {
		Component name = this.getNameForDisplay(info);
		var score = objective == null ? null : scoreboard.getPlayerScoreInfo(ScoreHolder.fromGameProfile(info.getProfile()), objective);
		if (score == null) {
			return new Row(info, name, 0, null);
		}

		Component text = hearts ? null : score.formatValue(objective.numberFormatOrDefault(StyledFormat.PLAYER_LIST_DEFAULT));
		return new Row(info, name, score.value(), text);
	}

	/** Draws one player: background, head, name, score or hearts, and connection. */
	@Unique
	private void bevel$extractRow(
		final GuiGraphicsExtractor graphics,
		final Font font,
		final Row row,
		final int x,
		final int y,
		final int width,
		final int height,
		final boolean heads,
		final int heartsWidth
	) {
		UUID id = row.info.getProfile().id();
		boolean you = this.minecraft.player != null && id.equals(this.minecraft.player.getUUID());
		graphics.fill(x, y, x + width, y + height, you ? Palette.alpha(Palette.ACCENT_DARK, 0x70) : Palette.alpha(Palette.PANEL, 0xB0));
		if (you) {
			graphics.fill(x, y, x + 1, y + height, Palette.ACCENT);
		}

		int contentY = y + (height - 8) / 2;
		int nameX = x + 3;
		if (heads) {
			Player player = this.minecraft.level.getPlayerByUUID(id);
			boolean flip = player != null && AvatarRenderer.isPlayerUpsideDown(player);
			PlayerFaceExtractor.extractRenderState(graphics, row.info.getSkin().body().texturePath(), nameX, contentY, 8, row.info.showHat(), flip, -1);
			nameX += BEVEL$HEAD_WIDTH;
		}

		boolean spectator = row.info.getGameMode() == GameType.SPECTATOR;
		int right = x + width - BEVEL$PING_WIDTH;
		if (!spectator && heartsWidth > 0) {
			this.extractTablistHearts(contentY, right - heartsWidth, right, id, graphics, row.score);
		} else if (!spectator && row.scoreText != null) {
			graphics.text(font, row.scoreText, right - font.width(row.scoreText) - 2, contentY, -1);
		}

		graphics.text(font, row.name, nameX, contentY, spectator ? BEVEL$SPECTATOR : -1);
		this.extractPingIcon(graphics, width - 2, x, contentY, row.info);
	}

	/** The first free height below the boss bars. */
	@Unique
	private int bevel$belowBossBars(final int screenHeight) {
		int bars = ((BossHealthOverlayAccessor)this.minecraft.gui.hud.getBossOverlay()).bevel$events().size();
		// The game stops drawing boss bars a third of the way down.
		return bars == 0 ? 8 : Math.min(4 + bars * 19, screenHeight / 3 + 11);
	}

	/** The height of a header or footer with the gap that sets it apart, or 0 if there is none. */
	@Unique
	private static int bevel$textHeight(final List<FormattedCharSequence> lines) {
		return lines.isEmpty() ? 0 : lines.size() * 9 + 4;
	}

	/** Draws centred lines of text and returns the height below them. */
	@Unique
	private static int bevel$extractLines(final GuiGraphicsExtractor graphics, final Font font, final List<FormattedCharSequence> lines, final int middle, final int top) {
		int y = top;
		for (FormattedCharSequence line : lines) {
			graphics.text(font, line, middle - font.width(line) / 2, y, -1);
			y += 9;
		}

		return y;
	}
}
