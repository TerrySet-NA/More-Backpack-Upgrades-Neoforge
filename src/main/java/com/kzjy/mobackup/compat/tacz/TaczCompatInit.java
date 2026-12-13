package com.kzjy.mobackup.compat.tacz;

import net.neoforged.neoforge.common.NeoForge;

public final class TaczCompatInit {

    private TaczCompatInit() {}

    public static void init() {
        NeoForge.EVENT_BUS.register(TaczServerEvents.class);
    }
}