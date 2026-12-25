package dev.addon.subaru;

import com.awakenedmod.awakened.core.data.PowerData;
import com.awakenedmod.awakened.core.power.Power;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

public final class SubaruPower extends Power {
    public SubaruPower() {
        // id, coste de energía, nivel (1 = todo disponible para probar)
        super("subaru", List.of(
                new Abilities.Whip("subaru_guiltywhip", 15f, 1),
                new Abilities.Shamac("subaru_shamac", 30f, 1),
                new Abilities.Providence("subaru_providence", 50f, 1),
                new Abilities.CorLeonis("subaru_cor_leonis", 30f, 1),
                new Abilities.Emm("subaru_emm", 70f, 1)));
    }

    @Override
    public int themeColor() {
        return 0xFF7B3FA0;
    }

    @Override
    public void passiveTick(ServerPlayer player, PowerData data) {
        ReturnByDeath.tick(player);
    }
}
