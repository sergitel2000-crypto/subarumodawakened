package dev.addon.subaru;

import com.awakenedmod.awakened.core.power.Power;
import java.util.List;

public final class SubaruPower extends Power {
    public SubaruPower() {
        // id de habilidad, coste de energía, nivel de desbloqueo
        super("subaru", List.of(
                new PendingAbility("subaru_guiltywhip", 15f, 1),
                new PendingAbility("subaru_shamac", 30f, 2),
                new PendingAbility("subaru_providence", 50f, 4),
                new PendingAbility("subaru_cor_leonis", 30f, 5),
                new PendingAbility("subaru_emm", 70f, 7)));
    }

    @Override
    public int themeColor() {
        return 0xFF7B3FA0;
    }
}
