package net.typho.waih;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

public class WAIH {
    public static final ThreadLocal<Boolean> SELECT_SHOWN_THREAD_LOCAL = ThreadLocal.withInitial(() -> false);
    public static final ThreadLocal<Boolean> ENTITY_SELECTED_THREAD_LOCAL = ThreadLocal.withInitial(() -> false);
    public static final RenderStateDataKey<Boolean> ENTITY_SELECTED_STATE = RenderStateDataKey.create();
}
