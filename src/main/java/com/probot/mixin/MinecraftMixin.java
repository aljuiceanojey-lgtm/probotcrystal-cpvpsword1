package com.probot.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.probot.CombatBot;
import com.probot.TargetMenu;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    private boolean menuKeyWasDown = false;

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        if (client.player == null || client.level == null) {
            menuKeyWasDown = false;
            return;
        }

        long window = client.getWindow().handle();
        boolean cDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_C);
        boolean rShiftDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
        boolean keyDown = cDown || rShiftDown;

        if (keyDown && !menuKeyWasDown && client.screen == null) {
            client.setScreen(new TargetMenu());
        }
        menuKeyWasDown = keyDown;

        if (client.screen == null) {
            CombatBot.tick(client);
        }
    }
}
