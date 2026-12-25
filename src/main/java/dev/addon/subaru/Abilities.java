package dev.addon.subaru;

import com.awakenedmod.awakened.core.power.Ability;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class Abilities {
    private Abilities() {}

    static void say(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }

    /** Primer ser vivo en la línea de visión, hasta cierta distancia. */
    static LivingEntity aimed(ServerPlayer player, double range, boolean throughWalls) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(range));
        return player.serverLevel()
                .getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                        e -> e != player && e.isAlive()
                                && e.getBoundingBox().inflate(0.4).clip(start, end).isPresent()
                                && (throughWalls || player.hasLineOfSight(e)))
                .stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    static final class Whip extends Ability {
        Whip(String id, float cost, int level) {
            super(id, cost, level);
        }

        @Override
        public boolean activate(ServerPlayer player) {
            if (player.isShiftKeyDown()) {
                HitResult hit = player.pick(20, 0, false);
                if (hit.getType() != HitResult.Type.BLOCK) {
                    say(player, "No hay dónde engancharse");
                    return false;
                }
                Vec3 pull = hit.getLocation().subtract(player.position()).normalize().scale(1.5);
                player.setDeltaMovement(pull.x, pull.y + 0.35, pull.z);
                player.hurtMarked = true;
                player.resetFallDistance();
            } else {
                LivingEntity target = aimed(player, 12, false);
                if (target == null) {
                    say(player, "No hay objetivo");
                    return false;
                }
                Vec3 pull = player.position().subtract(target.position()).normalize();
                target.hurt(player.damageSources().playerAttack(player), 3f);
                target.setDeltaMovement(pull.x, 0.4, pull.z);
                target.hurtMarked = true;
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            }
            player.serverLevel().playSound(null, player.blockPosition(),
                    SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1f, 0.6f);
            startCooldown(player, 30);
            return true;
        }
    }

    static final class Shamac extends Ability {
        Shamac(String id, float cost, int level) {
            super(id, cost, level);
        }

        @Override
        public boolean activate(ServerPlayer player) {
            player.serverLevel().sendParticles(ParticleTypes.SQUID_INK,
                    player.getX(), player.getY() + 1, player.getZ(), 300, 3.5, 1.2, 3.5, 0.02);
            for (LivingEntity e : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(8), e -> e != player)) {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120, 0));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
                if (e instanceof Mob mob) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
            }
            startCooldown(player, 300);
            return true;
        }
    }

    static final class Providence extends Ability {
        Providence(String id, float cost, int level) {
            super(id, cost, level);
        }

        @Override
        public boolean activate(ServerPlayer player) {
            if (player.getHealth() <= 6f) {
                say(player, "Tu cuerpo no lo resistiría");
                return false;
            }
            LivingEntity target = aimed(player, 6, true);
            if (target == null) {
                say(player, "La mano no alcanza a nadie");
                return false;
            }
            Vec3 start = player.getEyePosition().add(0, -0.4, 0);
            Vec3 step = target.getBoundingBox().getCenter().subtract(start).scale(1.0 / 20);
            for (int i = 1; i <= 20; i++) {
                Vec3 p = start.add(step.scale(i));
                player.serverLevel().sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 3, 0.05, 0.05, 0.05, 0);
            }
            target.hurt(player.damageSources().indirectMagic(player, player), 14f);
            Vec3 push = player.getLookAngle();
            target.setDeltaMovement(push.x, 0.5, push.z);
            target.hurtMarked = true;
            player.setHealth(player.getHealth() - 6f);
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0));
            startCooldown(player, 200);
            return true;
        }
    }

    static final class CorLeonis extends Ability {
        CorLeonis(String id, float cost, int level) {
            super(id, cost, level);
        }

        @Override
        public boolean activate(ServerPlayer player) {
            List<LivingEntity> allies = player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(64),
                    e -> e != player && (e instanceof ServerPlayer
                            || e instanceof TamableAnimal pet && pet.isOwnedBy(player)));
            if (allies.isEmpty()) {
                say(player, "No sientes a ningún aliado");
                return false;
            }
            boolean absorb = player.isShiftKeyDown();
            for (LivingEntity ally : allies) {
                ally.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                if (!absorb) continue;
                for (MobEffectInstance effect : new ArrayList<>(ally.getActiveEffects())) {
                    if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                        player.addEffect(new MobEffectInstance(effect));
                        ally.removeEffect(effect.getEffect());
                    }
                }
                if (ally.getHealth() < ally.getMaxHealth() && player.getHealth() > 4f) {
                    ally.heal(6f);
                    player.setHealth(player.getHealth() - 3f);
                }
            }
            say(player, "Sientes a " + allies.size() + " aliado(s)");
            startCooldown(player, 200);
            return true;
        }
    }

    private static final Map<UUID, Long> BARRIER = new HashMap<>();

    static final class Emm extends Ability {
        Emm(String id, float cost, int level) {
            super(id, cost, level);
        }

        @Override
        public boolean activate(ServerPlayer player) {
            BARRIER.put(player.getUUID(), player.serverLevel().getGameTime() + 80);
            player.serverLevel().sendParticles(ParticleTypes.END_ROD,
                    player.getX(), player.getY() + 1, player.getZ(), 80, 0.8, 1, 0.8, 0.02);
            say(player, "¡E.M.M.!");
            startCooldown(player, 600);
            return true;
        }
    }

    @EventBusSubscriber(modid = "awakened_subaru")
    static final class Events {
        @SubscribeEvent
        static void onDamage(LivingIncomingDamageEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                ReturnByDeath.hurt(player);
                Long until = BARRIER.get(player.getUUID());
                if (until != null && player.serverLevel().getGameTime() < until) {
                    event.setCanceled(true);
                }
            }
        }
    }
}
