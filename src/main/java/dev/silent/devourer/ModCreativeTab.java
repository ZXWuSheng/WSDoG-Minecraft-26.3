package dev.silent.devourer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;

/** A fresh display component lets vanilla's glyph cache follow the subtle client shimmer. */
public final class ModCreativeTab extends CreativeModeTab {
    public ModCreativeTab(Builder builder) { super(builder); }
    @Override public Component getDisplayName() { return ModNames.tab; }
}
