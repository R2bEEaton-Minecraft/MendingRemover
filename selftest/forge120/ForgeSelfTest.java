package com.samxel.mendingremover.selftest;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod("mendingremover_selftest")
public final class ForgeSelfTest {

    private record Task(int dueTick, Runnable run) {
    }

    private final List<Task> tasks = new ArrayList<>();
    private int tick;

    public ForgeSelfTest() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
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
