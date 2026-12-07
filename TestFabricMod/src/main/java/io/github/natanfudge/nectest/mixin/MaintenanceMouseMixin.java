package io.github.natanfudge.nectest.mixin;

import io.github.natanfudge.nectest.MaintenanceScenario;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Automated scenarios don't need mouse input, so leave the cursor free for whoever is running them
@Mixin(MouseHandler.class)
public class MaintenanceMouseMixin {
    @Inject(method = "grabMouse", at = @At("HEAD"), cancellable = true)
    private void keepCursorFree(CallbackInfo ci) {
        if (MaintenanceScenario.isRunning()) ci.cancel();
    }
}
