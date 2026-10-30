package io.github.natanfudge.nectest.mixin;

import io.github.natanfudge.nectest.NecTestCrash;
import io.github.natanfudge.nectest.NecTestMod;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public class MixinMinecraftServer {
    private static boolean crashed = false;
    private static boolean delayedShutdown = false;

    @Inject(
            method = "runServer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/MinecraftServer;processPacketsAndTick(Z)V",
                    shift = At.Shift.AFTER
            )
    )
    private void testServerCrash(CallbackInfo ci) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        boolean readyForTest = server.isDedicatedServer()
                || server.isReady() && !server.getPlayerList().getPlayers().isEmpty();

        if (!crashed && readyForTest && NecTestMod.getTestMode().equals("server_crash")) {
            crashed = true;
            throw new NecTestCrash("Test server crash");
        }
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void delayServerShutdown(CallbackInfo ci) {
        if (!delayedShutdown && NecTestMod.getTestMode().equals("slow_server_shutdown")) {
            delayedShutdown = true;
            try {
                Thread.sleep(5_000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

}
