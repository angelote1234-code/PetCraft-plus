package com.minepets.mixin.client;
import com.minepets.client.CompanionsClient;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same ordinary rider input path used when pressing W, never teleports the mount. */
@Mixin(KeyboardInput.class)
public abstract class RoadInputMixin extends ClientInput {
    @Inject(method="tick",at=@At("RETURN"))
    private void mc$road(CallbackInfo ci){if(CompanionsClient.autoStep(keyPresses)){keyPresses=new Input(CompanionsClient.roadForward()>.01f,false,false,false,false,false,false);moveVector=new Vec2(0,CompanionsClient.roadForward());}}
}
