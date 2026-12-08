package net.saluf.lumatime.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.phys.Vec3;
import net.saluf.lumatime.LumaTime;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeSystem.class)
public class WorldEnvironmentAttributeAccessMixin {
	@Unique
	private boolean lumatime$isClientAttributes() {
		Minecraft client = Minecraft.getInstance();
		if (client == null) {
			return false;
		}
		ClientLevel level = client.level;
		return level != null && level.environmentAttributes() == (Object) this;
	}

	@SuppressWarnings("unchecked")
	@Inject(at = @At("HEAD"), method = "getDimensionValue(Lnet/minecraft/world/attribute/EnvironmentAttribute;)Ljava/lang/Object;", cancellable = true)
	private <Value> void getAttributeValue(EnvironmentAttribute<Value> attribute, CallbackInfoReturnable<Value> ci) {
		if (attribute == EnvironmentAttributes.MOON_PHASE && LumaTime.moonPhaseEnabled && lumatime$isClientAttributes()) {
			ci.setReturnValue((Value) LumaTime.getMoonPhase());
		}
	}

	@SuppressWarnings("unchecked")
	@Inject(at = @At("HEAD"), method = "getValue(Lnet/minecraft/world/attribute/EnvironmentAttribute;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/attribute/SpatialAttributeInterpolator;)Ljava/lang/Object;", cancellable = true)
	private <Value> void getAttributeValueAtPos(EnvironmentAttribute<Value> attribute, Vec3 pos, @Nullable SpatialAttributeInterpolator pool, CallbackInfoReturnable<Value> ci) {
		if (attribute == EnvironmentAttributes.MOON_PHASE && LumaTime.moonPhaseEnabled && lumatime$isClientAttributes()) {
			ci.setReturnValue((Value) LumaTime.getMoonPhase());
		}
	}
}
