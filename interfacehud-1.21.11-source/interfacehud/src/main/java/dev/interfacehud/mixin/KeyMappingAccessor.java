package dev.interfacehud.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    @Accessor("ALL")
    static Map<String, KeyMapping> interfacehud$all() {
        throw new AssertionError();
    }

    @Accessor("key")
    InputConstants.Key interfacehud$key();

    @Accessor("clickCount")
    int interfacehud$clickCount();

    @Accessor("clickCount")
    void interfacehud$setClickCount(int count);
}
