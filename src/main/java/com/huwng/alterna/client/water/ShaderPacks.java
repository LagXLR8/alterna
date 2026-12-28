package com.huwng.alterna.client.water;

import java.lang.reflect.Method;
import net.neoforged.fml.ModList;

/** Whether a shader pack is drawing the world right now; asks Iris without needing it. */
public final class ShaderPacks {
    private static Object api;
    private static Method inUse;
    private static boolean looked;

    private ShaderPacks() {
    }

    public static boolean active() {
        if (!looked) {
            looked = true;
            if (ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus")) {
                try {
                    Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                    api = type.getMethod("getInstance").invoke(null);
                    inUse = type.getMethod("isShaderPackInUse");
                } catch (ReflectiveOperationException | LinkageError e) {
                    inUse = null;
                }
            }
        }
        if (inUse == null) return false;
        try {
            return (boolean) inUse.invoke(api);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
