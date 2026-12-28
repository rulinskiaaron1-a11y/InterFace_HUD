package dev.interfacehud.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.interfacehud.BindingStore;
import dev.interfacehud.Multibind;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Inject(method = "set", at = @At("HEAD"))
    private static void interfacehud$beforeSet(InputConstants.Key key, boolean down, CallbackInfo ci) {
        Multibind.beforeSet(key);
    }

    @Inject(method = "set", at = @At("TAIL"))
    private static void interfacehud$afterSet(InputConstants.Key key, boolean down, CallbackInfo ci) {
        Multibind.afterSet(key, down);
    }

    @Inject(method = "click", at = @At("HEAD"))
    private static void interfacehud$beforeClick(InputConstants.Key key, CallbackInfo ci) {
        Multibind.beforeClick(key);
    }

    @Inject(method = "click", at = @At("TAIL"))
    private static void interfacehud$afterClick(InputConstants.Key key, CallbackInfo ci) {
        Multibind.afterClick(key);
    }

    @Inject(method = "releaseAll", at = @At("TAIL"))
    private static void interfacehud$releaseAll(CallbackInfo ci) {
        Multibind.releaseAll();
    }

    @Inject(method = "setAll", at = @At("TAIL"))
    private static void interfacehud$setAll(CallbackInfo ci) {
        Multibind.resync();
    }

    // Screens (inventory hotbar swap, close, drop, screenshot...) ask matches() directly.
    @Inject(method = "matches", at = @At("RETURN"), cancellable = true)
    private void interfacehud$matches(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && BindingStore.extras(((KeyMapping) (Object) this).getName())
                .contains(InputConstants.getKey(event))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "matchesMouse", at = @At("RETURN"), cancellable = true)
    private void interfacehud$matchesMouse(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && BindingStore.extras(((KeyMapping) (Object) this).getName())
                .contains(InputConstants.Type.MOUSE.getOrCreate(event.button()))) {
            cir.setReturnValue(true);
        }
    }
}
