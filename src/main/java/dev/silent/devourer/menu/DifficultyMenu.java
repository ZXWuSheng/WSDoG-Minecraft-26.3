package dev.silent.devourer.menu;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Vanilla container IDs and ownership protect the selection; no client-provided combat values. */
public final class DifficultyMenu extends AbstractContainerMenu {
    private final BossDifficulty.Stats[] offers = new BossDifficulty.Stats[4];
    private final float[][] received = new float[4][8];
    private final InteractionHand hand;
    private final ItemStack token;
    private final Level origin;
    private final long expires;
    private boolean submitted;

    public DifficultyMenu(int id, Inventory inventory) { this(id, inventory, InteractionHand.MAIN_HAND); }
    public DifficultyMenu(int id, Inventory inventory, InteractionHand hand) {
        super(DevourerMod.DIFFICULTY_MENU.get(), id);
        this.hand = hand;
        this.origin = inventory.player.level();
        this.token = inventory.player.getItemInHand(hand);
        this.expires = origin.getGameTime() + 2400;
        for (var tier : BossDifficulty.values()) {
            int row = tier.ordinal();
            offers[row] = tier.snapshot();
            received[row] = offers[row].values();
            for (int column = 0; column < 8; column++) {
                final int c = column;
                // Container data uses signed 16-bit values on the wire. Split float bits explicitly.
                for (int half = 0; half < 2; half++) {
                    final int shift = half * 16;
                    addDataSlot(new DataSlot() {
                        public int get() { return (Float.floatToIntBits(received[row][c]) >>> shift) & 0xffff; }
                        public void set(int value) {
                            int bits = Float.floatToIntBits(received[row][c]);
                            received[row][c] = Float.intBitsToFloat((bits & ~(0xffff << shift)) | ((value & 0xffff) << shift));
                        }
                    });
                }
            }
        }
    }
    public static String open(ServerPlayer player, InteractionHand hand) {
        String error = DevourerEntity.summonError(player.level(), player);
        if (error != null) return error;
        if (!player.getItemInHand(hand).is(DevourerMod.COSMIC_WORM.get())) return "message.wsdog.selection_expired";
        if (player.containerMenu instanceof DifficultyMenu) return null;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new DifficultyMenu(id, inventory, hand),
                Component.translatable("screen.wsdog.difficulty")));
        return null;
    }
    public BossDifficulty.Stats preview(BossDifficulty tier) { return BossDifficulty.Stats.from(received[tier.ordinal()]); }
    @Override public boolean stillValid(Player player) {
        return !submitted && player.isAlive() && !player.isSpectator() && player.level() == origin
                && origin.getGameTime() <= expires && player.getItemInHand(hand) == token
                && token.is(DevourerMod.COSMIC_WORM.get());
    }
    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer server) || player.containerMenu != this || !stillValid(player)
                || id < 0 || id >= 4) return false;
        submitted = true; // This menu can commit at most once, even when packets arrive together.
        var tier = BossDifficulty.byId(id);
        String error = DevourerEntity.trySummon(server.level(), server, tier, offers[id]);
        server.closeContainer();
        if (error != null) server.sendOverlayMessage(Component.translatable(error));
        else {
            server.getCooldowns().addCooldown(token, 40);
            server.sendOverlayMessage(Component.translatable("message.wsdog.difficulty_selected", Component.translatable(tier.translation())));
        }
        return error == null;
    }
    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
