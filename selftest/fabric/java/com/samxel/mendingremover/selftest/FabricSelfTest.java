package com.samxel.mendingremover.selftest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import java.util.ArrayList;
import java.util.List;

public final class FabricSelfTest implements ModInitializer {

    private record Task(int dueTick, Runnable run) {
    }

    private final List<Task> tasks = new ArrayList<>();
    private int tick;

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tick++;
            for (Task t : List.copyOf(tasks)) {
                if (tick >= t.dueTick()) {
                    tasks.remove(t);
                    t.run().run();
                }
            }
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server ->
                SelfTest.run(server, (ticks, r) -> tasks.add(new Task(tick + ticks, r))));
    }
}
