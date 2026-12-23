package io.github.dalexen.bevel.test;

import io.github.dalexen.bevel.DockedRecipeBook;
import io.github.dalexen.bevel.Recolour;
import io.github.dalexen.bevel.SettingRow;
import io.github.dalexen.bevel.SettingsRail;
import io.github.dalexen.bevel.SettingsTab;
import io.github.dalexen.bevel.Sidebar;
import io.github.dalexen.bevel.SplashText;
import io.github.dalexen.bevel.test.mixin.ContainerPosition;
import io.github.dalexen.bevel.test.mixin.PlayerLatency;
import com.mojang.authlib.GameProfile;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Opens every kind of redesigned screen in the real game, checks the sidebar layout and takes screenshots. */
@SuppressWarnings("UnstableApiUsage")
public class BevelGameTest implements FabricClientGameTest {
	private static final int WIDTH = 1280;
	private static final int HEIGHT = 720;
	/** In ticks. Reloading every resource can take a slow computer a while. */
	private static final int RELOAD_TIMEOUT = 1200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		context.getInput().resizeWindow(WIDTH, HEIGHT);
		context.runOnClient(minecraft -> {
			minecraft.options.guiScale().set(3);
			minecraft.resizeGui();
		});
		context.waitForScreen(TitleScreen.class);
		context.waitTicks(20);
		checkSidebar(context);
		checkSplashes(context);
		shot(context, "title");
		hover(context, "menu.singleplayer");
		shot(context, "title_hover");

		// The narrowest layout the game allows: 320 by 240 GUI pixels.
		context.getInput().resizeWindow(960, HEIGHT);
		context.waitTicks(4);
		checkSidebar(context);
		context.takeScreenshot(TestScreenshotOptions.of("title_small").disableCounterPrefix().withSize(960, HEIGHT));
		context.getInput().resizeWindow(WIDTH, HEIGHT);
		context.waitTicks(4);

		checkSettings(context);
		// Opened from the title screen, this has no main options screen behind it and so no rail.
		screen(context, "language", () -> {
			var minecraft = Minecraft.getInstance();
			return new LanguageSelectScreen(new TitleScreen(), minecraft.options, minecraft.getLanguageManager());
		});

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : new String[] {
				"give @a diamond_sword[enchantments={sharpness:5,unbreaking:3}]", "give @a iron_pickaxe", "give @a oak_log 32",
				"give @a bread 12", "give @a diamond_block 20", "give @a lapis_lazuli 40", "effect give @a speed 600", "effect give @a haste 600",
				"item replace entity @a weapon.offhand with shield", "experience add @a 34 levels", "experience add @a 40 points",
				"bossbar add bevel:test \"Boss\"", "bossbar set bevel:test color purple", "bossbar set bevel:test value 60",
				"bossbar set bevel:test players @a", "scoreboard objectives add gems dummy \"Gems\"",
				"scoreboard objectives setdisplay sidebar gems",
				"scoreboard objectives setdisplay list gems", "scoreboard players set Alex gems 12", "say Hello from Bevel"
			}) {
				world.getServer().runCommand(command);
			}

			context.waitTicks(20);
			shot(context, "hud");
			context.getInput().pressKey(options -> options.keyHotbarSlots[4]);
			context.waitTicks(10);
			context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
			context.getInput().holdKey(options -> options.keyPlayerList);
			context.waitTicks(4);
			context.waitTicks(4);
			shot(context, "player_list");
			fillPlayerList(context, 7);
			context.waitTicks(1);
			shot(context, "player_list_some");
			fillPlayerList(context, 70);
			context.runOnClient(minecraft -> {
				minecraft.gui.hud.getTabList().setHeader(Component.literal("Welcome to the server"));
				minecraft.gui.hud.getTabList().setFooter(Component.literal("Two lines of footer\nfrom the server"));
			});
			context.waitTicks(1);
			shot(context, "player_list_full");
			// Hearts beside every name, and a score of your own.
			world.getServer().runCommand("scoreboard objectives add hearts dummy");
			world.getServer().runCommand("scoreboard objectives modify hearts rendertype hearts");
			world.getServer().runCommand("scoreboard players set @a hearts 13");
			for (int i = 0; i < 1000; i += 200) {
				world.getServer().runCommand("scoreboard players set Builder" + i * 7919 % 1000 + " hearts 20");
			}

			world.getServer().runCommand("scoreboard players set Builder84 hearts 7");
			world.getServer().runCommand("scoreboard objectives setdisplay list hearts");
			context.waitTicks(4);
			shot(context, "player_list_hearts");
			world.getServer().runCommand("scoreboard objectives setdisplay list gems");
			world.getServer().runCommand("scoreboard players set @a gems 1234");
			context.waitTicks(4);
			shot(context, "player_list_scores");
			world.getServer().runCommand("scoreboard players reset @a gems");
			context.runOnClient(minecraft -> {
				minecraft.gui.hud.getTabList().reset();
				minecraft.player.connection.getListedOnlinePlayers().removeIf(info -> !info.getProfile().id().equals(minecraft.player.getUUID()));
			});
			context.getInput().releaseKey(options -> options.keyPlayerList);

			context.setScreen(() -> new PauseScreen(true));
			context.waitTicks(10);
			checkSidebar(context);
			context.runOnClient(minecraft -> {
				String reporting = Component.translatable("menu.playerReporting").getString();
				if (Screens.getWidgets(minecraft.gui.screen()).stream().anyMatch(widget -> widget.getMessage().getString().equals(reporting))) {
					throw new AssertionError("The player reporting button is still there");
				}
			});
			shot(context, "pause");
			context.setScreen(() -> new ChatScreen("Typing in chat", false));
			context.waitTicks(4);
			shot(context, "chat");
			screen(context, "advancements", () -> {
				var minecraft = Minecraft.getInstance();
				return new AdvancementsScreen(minecraft.player.connection.getAdvancements(), null);
			});
			screen(context, "statistics", () -> {
				var minecraft = Minecraft.getInstance();
				return new StatsScreen(null, minecraft.player.getStats());
			});

			context.setScreen(() -> null);
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(4);
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			shot(context, "inventory_opening");
			context.waitTicks(10);
			checkMerged(context, 36);
			checkHotbarClicks(context, 36);
			checkColumns(context, 36);
			// A click on the widened edge must not throw the carried item away.
			hoverSlot(context, 36);
			context.getInput().pressMouse(1);
			context.waitTicks(2);
			clickInContainer(context, -2, 30);
			context.runOnClient(minecraft -> {
				if (minecraft.player.containerMenu.getCarried().isEmpty()) {
					throw new AssertionError("A click on the edge of the panel threw the item away");
				}
			});
			context.waitTicks(10);
			hoverSlot(context, 36);
			context.getInput().pressMouse(1);
			context.waitTicks(2);
			shot(context, "inventory");
			toggleRecipeBook(context);
			context.waitTicks(2);
			shot(context, "recipe_book_opening");
			context.waitTicks(8);
			checkMerged(context, 36);
			shot(context, "recipe_book");
			context.setScreen(() -> null);

			// Left open, the book must wait for the panel.
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.waitTicks(4);
			shot(context, "recipe_book_left_open_1");
			context.waitTicks(3);
			shot(context, "recipe_book_left_open_2");
			context.waitTicks(10);
			for (int width : new int[] {960, 1920}) {
				context.getInput().resizeWindow(width, HEIGHT);
				context.waitTicks(4);
				checkMerged(context, 36);
				context.takeScreenshot(TestScreenshotOptions.of("recipe_book_" + width).disableCounterPrefix().withSize(width, HEIGHT));
			}

			context.getInput().resizeWindow(WIDTH, HEIGHT);
			context.waitTicks(4);
			// A recipe can be picked from where it is shown, which also proves the book takes clicks again.
			clickInContainer(context, -DockedRecipeBook.WIDTH - DockedRecipeBook.GAP + 20, 12);
			context.waitTicks(4);
			context.runOnClient(minecraft -> {
				if (minecraft.player.containerMenu.slots.subList(1, 5).stream().noneMatch(slot -> slot.hasItem())) {
					throw new AssertionError("Clicking a recipe in the book did nothing");
				}
			});
			shot(context, "recipe_book_clicked");
			toggleRecipeBook(context);
			context.waitTicks(10);
			context.setScreen(() -> null);

			menu(context, world, "chest", ChestMenu::threeRows);
			menu(context, world, "chestDouble", ChestMenu::sixRows);
			menu(context, world, "crafting", CraftingMenu::new);
			resourcePackKeepsItsColours(context);
			menu(context, world, "furnace", (id, inventory) -> {
				SimpleContainerData data = new SimpleContainerData(4);
				int[] halfway = {100, 200, 100, 200};
				for (int i = 0; i < halfway.length; i++) {
					data.set(i, halfway[i]);
				}

				return new FurnaceMenu(id, inventory, new SimpleContainer(3), data);
			});
			world.getServer().runCommand("execute at @p run setblock ~ ~3 ~ enchanting_table");
			menu(context, world, "enchant", (id, inventory) -> {
				var access = ContainerLevelAccess.create(inventory.player.level(), inventory.player.blockPosition().above(3));
				EnchantmentMenu menu = new EnchantmentMenu(id, inventory, access);
				menu.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
				menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 2));
				return menu;
			});
			menu(context, world, "repair", AnvilMenu::new);
			menu(context, world, "upgrade", SmithingMenu::new);
			menu(context, world, "grindstone_title", GrindstoneMenu::new);
			menu(context, world, "cartography_table", CartographyTableMenu::new);
			menu(context, world, "hopper", HopperMenu::new);
			menu(context, world, "dispenser", DispenserMenu::new);
			menu(context, world, "shulkerBox", (id, inventory) -> new ShulkerBoxMenu(id, inventory, new SimpleContainer(27)));
			menu(context, world, "trading", MerchantMenu::new);
			menu(context, world, "loom", LoomMenu::new);
			menu(context, world, "stonecutter", StonecutterMenu::new);
			menu(context, world, "brewing", BrewingStandMenu::new);
			menu(context, world, "beacon", BeaconMenu::new);

			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(4);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(6);
			context.waitTicks(6);
			checkMerged(context, 45);
			checkHotbarClicks(context, 45);
			shot(context, "creative");
			clickInContainer(context, 207, 96);
			checkMerged(context, 36);
			checkHotbarClicks(context, 36);
			shot(context, "creative_inventory");
			clickInContainer(context, -12, 33);
			shot(context, "creative_side_tab");
			context.setScreen(() -> null);

			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("kill @a");
			context.waitForScreen(DeathScreen.class);
			context.waitTicks(6);
			shot(context, "death_opening");
			context.waitTicks(24);
			shot(context, "death");
			context.getInput().resizeWindow(960, HEIGHT);
			context.waitTicks(30);
			context.takeScreenshot(TestScreenshotOptions.of("death_small").disableCounterPrefix().withSize(960, HEIGHT));
			context.getInput().resizeWindow(WIDTH, HEIGHT);
			context.waitTicks(30);
			world.getServer().runCommand("gamerule immediate_respawn true");
			context.clickScreenButton("deathScreen.respawn");
			context.waitTicks(10);
		}

		context.waitForScreen(TitleScreen.class);
		screen(context, "worlds", () -> new SelectWorldScreen(new TitleScreen()));
		context.clickScreenButton("selectWorld.create");
		context.waitTicks(20);
		shot(context, "create_world");
		context.setScreen(TitleScreen::new);

		context.runOnClient(Minecraft::reloadResourcePacks);
		context.waitTicks(12);
		shot(context, "loading");
		context.waitFor(minecraft -> minecraft.gui.overlay() == null, RELOAD_TIMEOUT);
	}

	/** Opens every settings screen from the main one, the way a player would. */
	private static void checkSettings(final ClientGameTestContext context) {
		context.setScreen(() -> new OptionsScreen(new TitleScreen(), Minecraft.getInstance().options));
		context.waitTicks(4);
		checkOnScreen(context);
		hover(context, "options.video");
		shot(context, "options");
		String[] names = {"online", "skinCustomisation", "sounds", "video", "controls", "language", "chat", "accessibility"};
		context.clickScreenButton("options.online");
		for (String name : names) {
			// From the second one on, this goes from one settings screen straight to the next.
			click(context, tab(context, name));
			checkOnScreen(context);
			context.runOnClient(minecraft -> {
				String label = SettingRow.withoutDots(Component.translatable("options." + name)).getString();
				var current = tabs(minecraft).stream().filter(SettingsTab::isCurrent).map(tab -> tab.getMessage().getString()).toList();
				if (!current.equals(List.of(label))) {
					throw new AssertionError("Clicked the tab " + label + " but the open one is " + current);
				}
			});
			context.getInput().setCursorPos(0, 0);
			context.waitTicks(2);
			shot(context, "settings_" + name);
		}

		click(context, tab(context, "video"));
		boolean vsync = context.computeOnClient(minecraft -> minecraft.options.enableVsync().get());
		click(context, setting(context, "options.vsync"));
		context.runOnClient(minecraft -> {
			if (minecraft.options.enableVsync().get() == vsync) {
				throw new AssertionError("Clicking the VSync row did not switch it");
			}
		});
		click(context, setting(context, "options.vsync"));

		click(context, tab(context, "sounds"));
		int[] volume = context.computeOnClient(minecraft -> {
			var slider = settings(minecraft).stream().filter(AbstractSliderButton.class::isInstance).findFirst().orElseThrow();
			int scale = (int)minecraft.getWindow().getGuiScale();
			return new int[] {(slider.getX() + slider.getWidth() / 4) * scale, (slider.getY() + 10) * scale};
		});
		click(context, volume);
		context.runOnClient(minecraft -> {
			double level = minecraft.options.getSoundSourceOptionInstance(SoundSource.MASTER).get();
			if (Math.abs(level - 0.25) > 0.02) {
				throw new AssertionError("Clicking a quarter along the volume row set it to " + level);
			}

			minecraft.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1.0);
		});

		// Further levels keep the rail, and their tab leads back up.
		click(context, tab(context, "controls"));
		click(context, setting(context, "controls.keybinds"));
		context.waitTicks(4);
		checkOnScreen(context);
		shot(context, "settings_key_binds");
		for (int width : new int[] {960, 1110, 1920}) {
			context.getInput().resizeWindow(width, HEIGHT);
			context.waitTicks(4);
			if (width > 960) {
				click(context, tab(context, "video"));
			} else {
				context.setScreen(() -> new OptionsScreen(new TitleScreen(), Minecraft.getInstance().options));
				context.waitTicks(4);
				checkOnScreen(context);
				context.takeScreenshot(TestScreenshotOptions.of("options_" + width).disableCounterPrefix().withSize(width, HEIGHT));
				context.clickScreenButton("options.video");
				context.waitTicks(4);
			}

			checkOnScreen(context);
			context.takeScreenshot(TestScreenshotOptions.of("settings_video_" + width).disableCounterPrefix().withSize(width, HEIGHT));
		}

		context.getInput().resizeWindow(WIDTH, HEIGHT);
		context.waitTicks(4);
	}

	private static List<SettingsTab> tabs(final Minecraft minecraft) {
		return Screens.getWidgets(minecraft.gui.screen()).stream().filter(SettingsTab.class::isInstance).map(SettingsTab.class::cast).toList();
	}

	/** Every widget inside a list of settings. */
	private static List<AbstractWidget> settings(final Minecraft minecraft) {
		List<AbstractWidget> found = new ArrayList<>();
		for (var child : minecraft.gui.screen().children()) {
			if (child instanceof OptionsList list) {
				for (Object entry : list.children()) {
					((ContainerEventHandler)entry).children().forEach(widget -> found.add((AbstractWidget)widget));
				}
			}
		}

		return found;
	}

	private static int[] centreOf(final Minecraft minecraft, final AbstractWidget widget) {
		int scale = (int)minecraft.getWindow().getGuiScale();
		return new int[] {(widget.getX() + widget.getWidth() / 2) * scale, (widget.getY() + widget.getHeight() / 2) * scale};
	}

	private static int[] tab(final ClientGameTestContext context, final String name) {
		context.waitTicks(3);
		return context.computeOnClient(minecraft -> {
			String label = SettingRow.withoutDots(Component.translatable("options." + name)).getString();
			return centreOf(minecraft, tabs(minecraft).stream().filter(tab -> tab.getMessage().getString().equals(label)).findFirst().orElseThrow());
		});
	}

	private static int[] setting(final ClientGameTestContext context, final String key) {
		return context.computeOnClient(minecraft -> {
			String name = Component.translatable(key).getString();
			return centreOf(minecraft, settings(minecraft).stream().filter(widget -> widget.getMessage().getString().startsWith(name)).findFirst().orElseThrow());
		});
	}

	private static void click(final ClientGameTestContext context, final int[] point) {
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(1);
		context.getInput().pressMouse(1);
		context.waitTicks(4);
	}

	/** No button may leave the screen or touch another one, and no setting may leave its list. */
	private static void checkOnScreen(final ClientGameTestContext context) {
		context.runOnClient(minecraft -> {
			Screen screen = minecraft.gui.screen();
			var widgets = Screens.getWidgets(screen).stream().filter(widget -> widget.visible).toList();
			for (AbstractWidget widget : widgets) {
				String where = widget.getMessage().getString() + " on " + screen.getTitle().getString();
				if (widget.getX() < 0 || widget.getRight() > screen.width || widget.getY() < 0 || widget.getBottom() > screen.height) {
					throw new AssertionError("Off the screen: " + where);
				}

				for (AbstractWidget other : widgets) {
					if (other != widget && widget.getRectangle().overlaps(other.getRectangle())) {
						throw new AssertionError(where + " overlaps " + other.getMessage().getString());
					}
				}
			}

			int rail = SettingsRail.width(screen);
			for (AbstractWidget setting : settings(minecraft)) {
				// Rows that were never scrolled into view have not been placed yet.
				if (setting.getY() > 0 && setting.getBottom() < screen.height && (setting.getX() < rail || setting.getRight() > screen.width)) {
					throw new AssertionError("Outside its list: " + setting.getMessage().getString());
				}
			}
		});
	}

	/** Splashes of any length, font and format must fit between the logo and the first button. */
	private static void checkSplashes(final ClientGameTestContext context) {
		context.runOnClient(minecraft -> {
			int room = Sidebar.contentWidth(minecraft.gui.screen());
			for (String text : new String[] {
				"Hi!", "Place hanging sign here", "This splash text is about as long as the longest ones that the game has",
				"\u00a7c\u00a7lBold \u00a7a\u00a7oand colorful \u00a7rsplash from a pack", "W".repeat(90)
			}) {
				SplashText.Fit fit = SplashText.fit(minecraft.font, Component.literal(text), room);
				if (fit.width() * fit.scale() > room + 0.5F || fit.lines().size() * 9 * fit.scale() > SplashText.HEIGHT) {
					throw new AssertionError("The splash does not fit: " + text);
				}

				if (text.length() < 75 && fit.scale() < 0.75F) {
					throw new AssertionError("The splash is too small to read: " + text + " at " + fit.scale());
				}
			}
		});
	}

	/** An inventory from a resource pack must stay as drawn, with the dark labels it was made for. */
	private static void resourcePackKeepsItsColours(final ClientGameTestContext context) {
		context.runOnClient(minecraft -> {
			writeLightPack(minecraft.getResourcePackDirectory().resolve("light"));
			minecraft.getResourcePackRepository().reload();
			List<String> selected = new ArrayList<>(minecraft.getResourcePackRepository().getSelectedIds());
			selected.add("file/light");
			minecraft.getResourcePackRepository().setSelected(selected);
			minecraft.reloadResourcePacks();
		});
		context.waitTicks(4);
		context.waitFor(minecraft -> minecraft.gui.overlay() == null, RELOAD_TIMEOUT);
		screen(context, "resource_pack", () -> new InventoryScreen(Minecraft.getInstance().player));
		context.runOnClient(minecraft -> {
			var slots = minecraft.player.containerMenu.slots;
			if (slots.get(10).x - slots.get(9).x != 18) {
				throw new AssertionError("Slots were moved on a panel that a resource pack drew");
			}

			if (Recolour.hasOwnWidgets()) {
				throw new AssertionError("The buttons of the resource pack were not noticed");
			}
		});
		screen(context, "resource_pack_title", TitleScreen::new);
		context.setScreen(() -> new OptionsScreen(new TitleScreen(), Minecraft.getInstance().options));
		context.waitTicks(4);
		context.clickScreenButton("options.sounds");
		context.waitTicks(6);
		checkOnScreen(context);
		shot(context, "resource_pack_settings");
		context.runOnClient(minecraft -> {
			if (Recolour.label(0xFF404040) != 0xFF404040) {
				throw new AssertionError("Labels were lightened on a light resource pack");
			}

			minecraft.gui.setScreen(null);
			List<String> selected = new ArrayList<>(minecraft.getResourcePackRepository().getSelectedIds());
			selected.remove("file/light");
			minecraft.getResourcePackRepository().setSelected(selected);
			minecraft.reloadResourcePacks();
		});
		context.waitTicks(4);
		context.waitFor(minecraft -> minecraft.gui.overlay() == null, RELOAD_TIMEOUT);
		context.runOnClient(minecraft -> {
			if (Recolour.label(0xFF404040) == 0xFF404040) {
				throw new AssertionError("Labels stayed dark on Bevel's own panels");
			}
		});
	}

	private static void writeLightPack(final Path pack) {
		try {
			Path image = pack.resolve("assets/minecraft/textures/gui/container/inventory.png");
			Files.createDirectories(image.getParent());
			Files.writeString(pack.resolve("pack.mcmeta"), "{\"pack\":{\"description\":\"Light\",\"min_format\":70,\"max_format\":9999}}");
			BufferedImage light = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
			for (int i = 0; i < 176 * 166; i++) {
				light.setRGB(i % 176, i / 176, 0xFFC6C6C6);
			}

			ImageIO.write(light, "png", image.toFile());
			Path button = pack.resolve("assets/minecraft/textures/gui/sprites/widget/button.png");
			Files.createDirectories(button.getParent());
			ImageIO.write(light.getSubimage(0, 0, 100, 20), "png", button.toFile());
			Path splashes = pack.resolve("assets/minecraft/texts/splashes.txt");
			Files.createDirectories(splashes.getParent());
			Files.writeString(splashes, "\u00a7bA rather long splash, with \u00a7dcolors\u00a7b, from a resource pack!\n");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void screen(final ClientGameTestContext context, final String name, final Supplier<Screen> screen) {
		context.setScreen(screen);
		context.waitTicks(10);
		shot(context, name);
	}

	private static void menu(
		final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final BiFunction<Integer, Inventory, AbstractContainerMenu> menu
	) {
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
			.openMenu(new SimpleMenuProvider((id, inventory, player) -> menu.apply(id, inventory), Component.translatable("container." + name))));
		context.waitFor(minecraft -> minecraft.gui.screen() instanceof AbstractContainerScreen);
		if (name.equals("enchant")) {
			shot(context, name + "_opening");
		}

		context.waitTicks(10);
		int firstHotbarSlot = context.computeOnClient(minecraft -> minecraft.player.containerMenu.slots.stream()
			.filter(slot -> slot.container instanceof Inventory && slot.getContainerSlot() == 0)
			.findFirst()
			.orElseThrow()
			.index);
		checkMerged(context, firstHotbarSlot);
		if (!name.equals("trading")) {
			checkColumns(context, firstHotbarSlot);
		}

		shot(context, name);
		context.runOnClient(minecraft -> minecraft.player.closeContainer());
		context.waitTicks(2);
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(WIDTH, HEIGHT));
	}

	private static void hover(final ClientGameTestContext context, final String key) {
		int[] centre = context.computeOnClient(minecraft -> {
			AbstractWidget widget = Screens.getWidgets(minecraft.gui.screen()).stream()
				.filter(candidate -> candidate.getMessage().getString().equals(Component.translatable(key).getString()))
				.findFirst()
				.orElseThrow();
			int scale = (int)minecraft.getWindow().getGuiScale();
			return new int[] {(widget.getX() + widget.getWidth() / 2) * scale, (widget.getY() + widget.getHeight() / 2) * scale};
		});
		context.getInput().setCursorPos(centre[0], centre[1]);
		context.waitTicks(8);
	}

	/** Adds made-up players to the list, with every kind of connection. */
	private static void fillPlayerList(final ClientGameTestContext context, final int count) {
		context.runOnClient(minecraft -> {
			int[] latencies = {-1, 40, 200, 400, 800, 2000};
			for (int i = 0; i < count; i++) {
				PlayerInfo info = new PlayerInfo(new GameProfile(new UUID(count, i), "Builder" + (i * 7919 % 1000)), false);
				((PlayerLatency)info).callSetLatency(latencies[i % latencies.length]);
				minecraft.player.connection.getListedOnlinePlayers().add(info);
			}
		});
	}

	private static void toggleRecipeBook(final ClientGameTestContext context) {
		context.runOnClient(minecraft -> Screens.getWidgets(minecraft.gui.screen()).stream()
			.filter(ImageButton.class::isInstance)
			.findFirst()
			.ifPresent(button -> ((ImageButton)button).onPress(new KeyEvent(0, 0, 0))));
		context.getInput().setCursorPos(0, 0);
	}

	/** Clicks a point measured from the top left of the panel, in GUI pixels. */
	private static void clickInContainer(final ClientGameTestContext context, final int x, final int y) {
		int[] point = context.computeOnClient(minecraft -> {
			var position = (ContainerPosition)minecraft.gui.screen();
			int scale = (int)minecraft.getWindow().getGuiScale();
			return new int[] {(position.getLeftPos() + x) * scale, (position.getTopPos() + y) * scale};
		});
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(1);
		context.getInput().pressMouse(1);
		context.waitTicks(4);
	}

	/** Where a slot of the open container is on screen, in window pixels. */
	private static int[] slotCentre(final ClientGameTestContext context, final int index) {
		return context.computeOnClient(minecraft -> {
			var screen = (AbstractContainerScreen<?>)minecraft.gui.screen();
			var slot = screen.getMenu().slots.get(index);
			var position = (ContainerPosition)screen;
			int scale = (int)minecraft.getWindow().getGuiScale();
			return new int[] {(position.getLeftPos() + slot.x + 8) * scale, (position.getTopPos() + slot.y + 8) * scale};
		});
	}

	private static void hoverSlot(final ClientGameTestContext context, final int index) {
		int[] centre = slotCentre(context, index);
		context.getInput().setCursorPos(centre[0], centre[1]);
		context.waitTicks(4);
	}

	/** The slots must sit exactly on the hotbar that the HUD draws, and the panel must fit on the screen. */
	private static void checkMerged(final ClientGameTestContext context, final int firstHotbarSlot) {
		for (int i = 0; i < 9; i++) {
			int[] centre = slotCentre(context, firstHotbarSlot + i);
			int column = i;
			context.runOnClient(minecraft -> {
				var window = minecraft.getWindow();
				int scale = (int)window.getGuiScale();
				int x = window.getGuiScaledWidth() / 2 - 80 + 20 * column;
				int y = window.getGuiScaledHeight() - 11;
				if (centre[0] != x * scale || centre[1] != y * scale) {
					throw new AssertionError("Slot " + column + " is not on the hotbar in " + minecraft.gui.screen().getTitle().getString());
				}

				if (((ContainerPosition)minecraft.gui.screen()).getTopPos() < 0) {
					throw new AssertionError("Off the top of the screen: " + minecraft.gui.screen().getTitle().getString());
				}
			});
		}
	}

	/** On panels that Bevel widens, each column of the inventory must be directly above one of the hotbar. */
	private static void checkColumns(final ClientGameTestContext context, final int firstHotbarSlot) {
		context.runOnClient(minecraft -> {
			var slots = minecraft.player.containerMenu.slots;
			for (int i = 0; i < 27; i++) {
				if (slots.get(firstHotbarSlot - 27 + i).x != slots.get(firstHotbarSlot + i % 9).x) {
					throw new AssertionError("Slot " + i + " is not above the hotbar in " + minecraft.gui.screen().getTitle().getString());
				}
			}
		});
	}

	/** Picks an item up from the hotbar and puts it back, with real clicks. */
	private static void checkHotbarClicks(final ClientGameTestContext context, final int slot) {
		hoverSlot(context, slot);
		for (boolean carrying : new boolean[] {true, false}) {
			context.getInput().pressMouse(1);
			// Long enough that the next click does not count as a double click.
			context.waitTicks(10);
			context.runOnClient(minecraft -> {
				if (minecraft.player.containerMenu.getCarried().isEmpty() == carrying) {
					throw new AssertionError(carrying ? "Could not pick up from the hotbar" : "Could not put back on the hotbar");
				}
			});
		}
	}

	/** Every button must sit inside the panel, on screen, without touching another one. */
	private static void checkSidebar(final ClientGameTestContext context) {
		context.runOnClient(minecraft -> {
			Screen screen = minecraft.gui.screen();
			var widgets = Screens.getWidgets(screen).stream().filter(widget -> !(widget instanceof PlainTextButton)).toList();
			for (AbstractWidget widget : widgets) {
				if (widget.getX() < 0 || widget.getRight() > Sidebar.width(screen) || widget.getY() < 0 || widget.getBottom() > screen.height) {
					throw new AssertionError("Outside the sidebar: " + widget.getMessage().getString());
				}

				for (AbstractWidget other : widgets) {
					if (other != widget && widget.getRectangle().overlaps(other.getRectangle())) {
						throw new AssertionError(widget.getMessage().getString() + " overlaps " + other.getMessage().getString());
					}
				}
			}
		});
	}
}
