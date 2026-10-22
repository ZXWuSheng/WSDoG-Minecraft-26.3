package dev.silent.devourer.item;

import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class CosmicWormItem extends Item {
    public CosmicWormItem(Properties properties) { super(properties); }
    @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack, Item.TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines,
            net.minecraft.world.item.TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.wsdog.cosmic_worm").withColor(0xA8D9EF));
        lines.accept(Component.translatable("tooltip.wsdog.arena").withColor(0xCBA0EB));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            String error = DevourerEntity.trySummon(server, player);
            if (error != null) {
                player.sendOverlayMessage(Component.translatable(error));
                return InteractionResult.FAIL;
            }
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 40);
        }
        return InteractionResult.SUCCESS;
    }
}
