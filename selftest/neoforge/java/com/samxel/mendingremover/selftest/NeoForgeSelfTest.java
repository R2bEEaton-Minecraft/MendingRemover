package com.samxel.mendingremover.selftest;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

@Mod("mendingremover_selftest")
public final class NeoForgeSelfTest {

    private record Task(int dueTick, Runnable run) {
    }

    private final List<Task> tasks = new ArrayList<>();
    private int tick;

    public NeoForgeSelfTest() {
        NeoForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onTick(ServerTickEvent.Post event) {
        tick++;
        for (Task t : List.copyOf(tasks)) {
            if (tick >= t.dueTick()) {
                tasks.remove(t);
                t.run().run();
            }
        }
    }

    @SubscribeEvent
    public void onStarted(ServerStartedEvent event) {
        SelfTest.run(event.getServer(), (ticks, r) -> tasks.add(new Task(tick + ticks, r)));
    }
}
