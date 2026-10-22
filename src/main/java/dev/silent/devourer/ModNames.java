package dev.silent.devourer;
import net.minecraft.network.chat.*;
/** Common-side fallbacks; clients replace complete components to avoid cached glyph colors. */
public final class ModNames {
    public static Component tab=Component.translatable("itemGroup."+DevourerMod.ID);
    public static Component trophy=Component.translatable("item."+DevourerMod.ID+".devourer_trophy");
}
