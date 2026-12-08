package net.saluf.lumatime.mixin;

import net.minecraft.world.level.Level;
import net.saluf.lumatime.LumaTime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public class WorldMixin {
	@Inject(at = @At("HEAD"), method = "isRaining", cancellable = true)
	private void isRaining(CallbackInfoReturnable<Boolean> ci) {
		if (LumaTime.weatherEnabled && ((Level) (Object) this).isClientSide()) {
			ci.setReturnValue(LumaTime.rain || LumaTime.snow);
		}
	}

	@Inject(at = @At("HEAD"), method = "isThundering", cancellable = true)
	private void isThundering(CallbackInfoReturnable<Boolean> ci) {
		if (LumaTime.weatherEnabled && ((Level) (Object) this).isClientSide()) {
			ci.setReturnValue(LumaTime.thunder);
		}
	}

	@Inject(at = @At("HEAD"), method = "getRainLevel", cancellable = true)
	private void getRainGradient(float progress, CallbackInfoReturnable<Float> ci) {
		if (LumaTime.weatherEnabled && ((Level) (Object) this).isClientSide()) {
			ci.setReturnValue(LumaTime.rain || LumaTime.snow ? 1.0f : 0.0f);
		}
	}

	@Inject(at = @At("HEAD"), method = "getThunderLevel", cancellable = true)
	private void getThunderGradient(float progress, CallbackInfoReturnable<Float> ci) {
		if (LumaTime.weatherEnabled && ((Level) (Object) this).isClientSide()) {
			ci.setReturnValue(LumaTime.thunder ? 1.0f : 0.0f);
		}
	}
}
