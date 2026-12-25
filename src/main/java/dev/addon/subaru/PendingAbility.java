package dev.addon.subaru;

import com.awakenedmod.awakened.core.power.Ability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Marcador temporal: cada habilidad tendrá su propia clase en las siguientes fases. */
final class PendingAbility extends Ability {
    PendingAbility(String id, float staminaCost, int unlockLevel) {
        super(id, staminaCost, unlockLevel);
    }

    @Override
    public boolean activate(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("awakened.subaru.pending"), true);
        return false;
    }
}
