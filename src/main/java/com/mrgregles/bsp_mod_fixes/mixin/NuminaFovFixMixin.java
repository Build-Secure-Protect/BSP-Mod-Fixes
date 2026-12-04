package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.SuitFov;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F-77: the two values Numina's FOV fix sets on Forge's field-of-view event follow the player's "FOV Effects" setting: the
 * first (the modifier divided by the speed's part) is worked out on the unscaled modifier ({@link SuitFov#speedRemoved}),
 * the second (0.15 more while sprinting) is scaled ({@link SuitFov#sprintAdded}). Numina's own conditions (its config, its
 * toggle key) are untouched. A client-only Numina class ({@code remap = false}; gated by {@code ClientGate}); Forge's event
 * methods are never remapped.
 */
@Mixin(targets = "lehjr.numina.client.event.FOVUpdateEventHandler", remap = false)
public abstract class NuminaFovFixMixin {
    @Redirect(method = "onFOVUpdate",
              at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraftforge/client/event/ComputeFovModifierEvent;setNewFovModifier(F)V"))
    private void bsp_mod_fixes$divideBeforeTheSetting(ComputeFovModifierEvent event, float numinasValue) {
        SuitFov.ran(event);
        if (!SuitFov.enabled()) {
            event.setNewFovModifier(numinasValue);
            return;
        }
        Player player = event.getPlayer();
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            event.setNewFovModifier(numinasValue);
            return;
        }
        event.setNewFovModifier(SuitFov.speedRemoved(event.getFovModifier(), event.getNewFovModifier(), numinasValue, Minecraft.getInstance().options.fovEffectScale().get(),
                SuitFov.speedFactor(speed.getValue(), player.getAbilities().getWalkingSpeed())));
    }

    @Redirect(method = "onFOVUpdate",
              at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraftforge/client/event/ComputeFovModifierEvent;setNewFovModifier(F)V"))
    private void bsp_mod_fixes$scaleTheSprintBonus(ComputeFovModifierEvent event, float numinasValue) {
        event.setNewFovModifier(SuitFov.enabled()
                ? SuitFov.sprintAdded(event.getNewFovModifier(), numinasValue, Minecraft.getInstance().options.fovEffectScale().get())
                : numinasValue);
    }
}
