package dev.silent.devourer;

import dev.silent.devourer.entity.CosmicHazard;
import dev.silent.devourer.entity.DevourerEntity;
import dev.silent.devourer.entity.DevourerSegment;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import java.util.ArrayList;

public final class BossCommands {
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("devourer")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("summon").executes(c -> {
                String error = DevourerEntity.trySummon(c.getSource().getLevel(), c.getSource().getPlayerOrException());
                if (error != null) { c.getSource().sendFailure(Component.translatable(error)); return 0; }
                c.getSource().sendSuccess(() -> Component.translatable("command.wsdog.summoned"), true); return 1;
            }))
            .then(Commands.literal("clear").executes(c -> {
                var entities = new ArrayList<Entity>();
                for (var e : c.getSource().getLevel().getAllEntities())
                    if (e instanceof DevourerEntity || e instanceof DevourerSegment || e instanceof CosmicHazard || e instanceof dev.silent.devourer.entity.SummoningRitual || e instanceof dev.silent.devourer.entity.LaserVolleyEntity) entities.add(e);
                entities.forEach(Entity::discard);
                c.getSource().sendSuccess(() -> Component.translatable("command.wsdog.cleared", entities.size()), true);
                return entities.size();
            }))
            .then(Commands.literal("status").executes(c -> {
                int count = 0;
                for (var e : c.getSource().getLevel().getAllEntities()) if (e instanceof DevourerEntity boss) {
                    count++;
                    c.getSource().sendSuccess(() -> Component.literal("stage=" + boss.stage() + " phase=" + boss.phase()
                        + " tick=" + boss.phaseTicks() + " hp=" + boss.battleHealth() + "/" + boss.battleMaxHealth()
                        + " parts=" + boss.segments().size() + " hazards=" + boss.hazards().size()), false);
                }
                return count;
            }))
            .then(Commands.literal("hitboxes").executes(c -> {
                c.getSource().sendSuccess(() -> Component.translatable("command.wsdog.hitboxes"), false); return 1;
            })));
    }
    private BossCommands() { }
}
