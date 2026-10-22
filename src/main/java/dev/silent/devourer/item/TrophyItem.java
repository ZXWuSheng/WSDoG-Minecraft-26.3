package dev.silent.devourer.item;
import dev.silent.devourer.ModNames;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
public final class TrophyItem extends BlockItem {
    public TrophyItem(Block block,Properties properties){super(block,properties);}
    @Override public Component getName(ItemStack stack){return ModNames.trophy;}
}
