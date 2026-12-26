package com.motorworks.mc;

import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemActionResult;

/** Since 1.20.5 clicking a block with a hand answers in its own kind of result. */
public final class Uses {
    private Uses() {
    }

    public static ItemActionResult result(ActionResult r) {
        return r == ActionResult.PASS ? ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION : r == ActionResult.FAIL ? ItemActionResult.FAIL
                : r == ActionResult.CONSUME ? ItemActionResult.CONSUME : ItemActionResult.SUCCESS;
    }
}
