package dev.silent.devourer.combat;

import dev.silent.devourer.DevourerMod;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import java.util.Collections;
import java.util.WeakHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Per-level, non-persistent index of this mod's heads/segments only. No global query-radius increase. */
public final class LargeHitboxes {
    // A temporarily untracked entity may be removed without a second tracking-end callback.
    // The level owns its lifetime; this supplementary lookup must not keep old fights alive.
    private final Set<Entity> entities=Collections.newSetFromMap(new WeakHashMap<>());
    public static void add(Entity entity) { entity.level().getData(DevourerMod.LARGE_HITBOXES).entities.add(entity); }
    public static void remove(Entity entity) {
        // Visibility can stop temporarily when entering a loading section. The same object
        // becomes queryable again when Level's visible-entity lookup restores it.
        if(!entity.isRemoved())return;
        var index=entity.level().getExistingDataOrNull(DevourerMod.LARGE_HITBOXES);
        if(index!=null)index.entities.remove(entity);
    }
    private boolean matches(Level level,Entity e,AABB area) {
        return !e.isRemoved()&&e.level()==level&&level.getEntity(e.getId())==e&&e.getBoundingBox().intersects(area);
    }
    public void append(Level level,Entity except,AABB area,Predicate<? super Entity> selector,List<Entity> output) {
        for(var e:entities)if(e!=except&&matches(level,e,area)&&!output.contains(e)&&selector.test(e))output.add(e);
    }
    public <T extends Entity> void append(Level level,EntityTypeTest<Entity,T> type,AABB area,Predicate<? super T> selector,List<? super T> output,int limit) {
        for(var e:entities) {
            if(output.size()>=limit)return;
            if(!matches(level,e,area))continue;
            T cast=type.tryCast(e);
            if(cast!=null&&!output.contains(cast)&&selector.test(cast))output.add(cast);
        }
    }
    public <T extends Entity> boolean any(Level level,EntityTypeTest<Entity,T> type,AABB area,Predicate<? super T> selector) {
        for(var e:entities)if(matches(level,e,area)) {
            T cast=type.tryCast(e);if(cast!=null&&selector.test(cast))return true;
        }
        return false;
    }
}
