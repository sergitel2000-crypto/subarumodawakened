package dev.addon.subaru;

import com.awakenedmod.awakened.core.data.AwakenedAttachments;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = "awakened_subaru")
final class ReturnByDeath {
    private static final int EVERY = 20 * 60 * 5;
    private static final int SAFE = 20 * 30;

    private record Point(ResourceKey<Level> dimension, Vec3 pos, float yaw, float pitch,
            float health, int food, List<MobEffectInstance> effects,
            Map<UUID, Float> enemies, long time) {}

    private static final class State {
        Point current;
        Point previous;
        long lastHurt;
        long scentUntil;
        int deaths;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    static void hurt(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        if (state != null) state.lastHurt = player.server.overworld().getGameTime();
    }

    static void tick(ServerPlayer player) {
        if (player.tickCount % 20 != 0 || !player.isAlive() || player.isSpectator()) return;
        State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        long now = player.server.overworld().getGameTime();

        if (now < state.scentUntil) {
            for (Monster m : player.serverLevel().getEntitiesOfClass(Monster.class,
                    player.getBoundingBox().inflate(24))) {
                m.setTarget(player);
            }
        }

        boolean due = state.current == null || now - state.current.time() >= EVERY;
        boolean safe = player.onGround() && !player.isInLava() && !player.isOnFire()
                && now - state.lastHurt >= SAFE;
        if (due && safe) {
            state.previous = state.current;
            state.current = snapshot(player, now);
            state.deaths = 0;
        }
    }

    private static Point snapshot(ServerPlayer player, long now) {
        List<MobEffectInstance> effects = new ArrayList<>();
        player.getActiveEffects().forEach(e -> effects.add(new MobEffectInstance(e)));
        Map<UUID, Float> enemies = new HashMap<>();
        player.serverLevel().getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(32))
                .forEach(m -> enemies.put(m.getUUID(), m.getHealth()));
        return new Point(player.level().dimension(), player.position(), player.getYRot(), player.getXRot(),
                player.getHealth(), player.getFoodData().getFoodLevel(), effects, enemies, now);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getSource().is(DamageTypes.GENERIC_KILL)) return;
        if (!player.getData(AwakenedAttachments.POWER_DATA).powerId().equals("subaru")) return;
        State state = STATES.get(player.getUUID());
        if (state == null || state.current == null) return;

        state.deaths++;
        Point point = state.deaths >= 3 && state.previous != null ? state.previous : state.current;
        ServerLevel level = player.server.getLevel(point.dimension());
        if (level == null) return;

        event.setCanceled(true);
        player.stopRiding();
        player.setHealth(Math.max(point.health(), 10f));
        player.clearFire();
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.setAirSupply(player.getMaxAirSupply());
        player.teleportTo(level, point.pos().x, point.pos().y, point.pos().z, point.yaw(), point.pitch());
        player.getFoodData().setFoodLevel(point.food());
        player.removeAllEffects();
        point.effects().forEach(e -> player.addEffect(new MobEffectInstance(e)));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
        point.enemies().forEach((id, health) -> {
            if (level.getEntity(id) instanceof Monster m && m.isAlive()) {
                m.setHealth(health);
                m.setTarget(null);
            }
        });
        state.scentUntil = player.server.overworld().getGameTime() + 20 * 60;
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT,
                SoundSource.PLAYERS, 3f, 0.6f);
        Abilities.say(player, "Regreso de la Muerte");
    }
}
