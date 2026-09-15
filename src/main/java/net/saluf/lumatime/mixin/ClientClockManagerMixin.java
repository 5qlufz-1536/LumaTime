package net.saluf.lumatime.mixin;

import net.minecraft.client.ClientClockManager;
import net.saluf.lumatime.LumaTime;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientClockManager.ClientClockInstance.class)
public class ClientClockManagerMixin {
	@Inject(at = @At("HEAD"), method = "totalTicks", cancellable = true)
	private void getTotalTicks(CallbackInfoReturnable<Long> ci) {
		if (LumaTime.timeEnabled) {
			ci.setReturnValue(LumaTime.time);
		}
	}
}
