/**
 * The places where Bevel reaches into the game, one class for each game class that it changes.
 *
 * <p>Everything added to a game class starts with {@code bevel$}, so that it cannot clash with the game or another mod.
 * Interfaces ending in Accessor or Invoker only open up something private. A new mixin also has to be listed in
 * {@code bevel.mixins.json}.
 */
package io.github.dalexen.bevel.mixin;
