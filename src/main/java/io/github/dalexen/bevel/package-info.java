/**
 * Bevel, a redesign of the Minecraft interface.
 *
 * <p>The classes here know where things go and what they look like. They are called by the mixins in
 * {@link io.github.dalexen.bevel.mixin}, which only connect them to the game:
 *
 * <ul>
 *   <li>{@link io.github.dalexen.bevel.Sidebar} arranges the title screen and the pause menu.
 *   <li>{@link io.github.dalexen.bevel.ContainerSlide} makes containers grow out of the hotbar.
 *   <li>{@link io.github.dalexen.bevel.SettingsRail} and {@link io.github.dalexen.bevel.SettingRow} are the settings.
 *   <li>{@link io.github.dalexen.bevel.SplashText} fits the splash text below the logo.
 *   <li>{@link io.github.dalexen.bevel.Recolour} repaints the game's own textures and respects resource packs.
 *   <li>{@link io.github.dalexen.bevel.Palette} holds the colours.
 * </ul>
 *
 * <p>For how these work together, see {@code docs/ARCHITECTURE.md}.
 */
package io.github.dalexen.bevel;
