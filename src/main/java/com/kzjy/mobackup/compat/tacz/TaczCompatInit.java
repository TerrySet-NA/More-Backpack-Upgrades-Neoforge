/*
 * Copyright (C) 2026 TerrySet
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 */

package com.kzjy.mobackup.compat.tacz;

import net.neoforged.neoforge.common.NeoForge;

public final class TaczCompatInit {

    private TaczCompatInit() {}

    public static void init() {
        NeoForge.EVENT_BUS.register(TaczServerEvents.class);
    }
}