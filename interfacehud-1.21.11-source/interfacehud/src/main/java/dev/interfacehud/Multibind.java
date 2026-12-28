package dev.interfacehud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.interfacehud.mixin.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ToggleKeyMapping;

import java.util.*;

/**
 * Merges several physical inputs into one KeyMapping. A mapping goes down with its
 * first held input and comes up only when its last held input is released.
 */
public final class Multibind {
    private static final Set<InputConstants.Key> HELD = new HashSet<>();
    private static final List<KeyMapping> WAS_DOWN = new ArrayList<>();
    private static final Map<KeyMapping, Integer> CLICKS = new IdentityHashMap<>();
    private static boolean repeat;

    private static KeyMapping find(String name) {
        return KeyMappingAccessor.interfacehud$all().get(name);
    }

    private static InputConstants.Key original(KeyMapping mapping) {
        return ((KeyMappingAccessor) mapping).interfacehud$key();
    }

    private static boolean heldByOther(KeyMapping mapping, InputConstants.Key key) {
        InputConstants.Key own = original(mapping);
        if (!own.equals(key) && HELD.contains(own)) return true;
        for (InputConstants.Key extra : BindingStore.extras(mapping.getName())) {
            if (!extra.equals(key) && HELD.contains(extra)) return true;
        }
        return false;
    }

    /** Mappings with extras whose vanilla key is this one. */
    private static List<KeyMapping> originalsWithExtras(InputConstants.Key key) {
        List<KeyMapping> out = new ArrayList<>();
        for (KeyMapping m : KeyMappingAccessor.interfacehud$all().values()) {
            if (!BindingStore.extras(m.getName()).isEmpty() && original(m).equals(key)) out.add(m);
        }
        return out;
    }

    public static void beforeSet(InputConstants.Key key) {
        WAS_DOWN.clear();
        for (KeyMapping m : originalsWithExtras(key)) {
            if (m.isDown() && heldByOther(m, key)) WAS_DOWN.add(m);
        }
    }

    public static void afterSet(InputConstants.Key key, boolean down) {
        if (key.equals(InputConstants.UNKNOWN)) return;
        if (down) repeat = !HELD.add(key);
        else HELD.remove(key);

        // Vanilla may have released (or re-toggled) an action another input still holds.
        for (KeyMapping m : WAS_DOWN) {
            if (!m.isDown()) m.setDown(true);
        }
        WAS_DOWN.clear();

        for (String name : BindingStore.namesFor(key)) {
            KeyMapping m = find(name);
            if (m == null || original(m).equals(key) || heldByOther(m, key)) continue;
            if (!down) m.setDown(false);
            else if (!repeat) m.setDown(true);
        }
    }

    public static void beforeClick(InputConstants.Key key) {
        CLICKS.clear();
        for (KeyMapping m : originalsWithExtras(key)) {
            if (repeat && heldByOther(m, key)) CLICKS.put(m, ((KeyMappingAccessor) m).interfacehud$clickCount());
        }
    }

    public static void afterClick(InputConstants.Key key) {
        CLICKS.forEach((m, count) -> ((KeyMappingAccessor) m).interfacehud$setClickCount(count));
        CLICKS.clear();
        for (String name : BindingStore.namesFor(key)) {
            KeyMapping m = find(name);
            // Every new press counts, even if another input for this action is still down.
            if (m == null || original(m).equals(key) || (repeat && heldByOther(m, key))) continue;
            // A held keyboard key must not re-attack or re-use like OS key repeat would.
            if (repeat && key.getType() == InputConstants.Type.KEYSYM && isMouseAction(m)) continue;
            KeyMappingAccessor a = (KeyMappingAccessor) m;
            a.interfacehud$setClickCount(a.interfacehud$clickCount() + 1);
        }
    }

    private static boolean isMouseAction(KeyMapping m) {
        Options o = Minecraft.getInstance().options;
        return m == o.keyAttack || m == o.keyUse || m == o.keyPickItem;
    }

    public static void releaseAll() {
        HELD.clear();
        repeat = false;
    }

    /** Vanilla re-reads held keyboard keys after a screen closes; do the same for extras. */
    public static void resync() {
        for (KeyMapping m : KeyMappingAccessor.interfacehud$all().values()) {
            if (m instanceof ToggleKeyMapping) continue;
            for (InputConstants.Key key : BindingStore.extras(m.getName())) {
                if (key.getType() == InputConstants.Type.KEYSYM
                        && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key.getValue())) {
                    HELD.add(key);
                    m.setDown(true);
                }
            }
        }
    }
}
