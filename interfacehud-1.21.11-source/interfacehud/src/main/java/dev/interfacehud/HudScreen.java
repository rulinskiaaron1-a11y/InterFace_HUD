package dev.interfacehud;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.util.*;

public class HudScreen extends Screen {
    private static final String[] TABS = {"All", "Movement", "Combat", "Inventory",
            "Hotbar 1-9", "Mouse", "Other", "Modded"};
    private static final int ACCENT = 0xFF4FD1C5;

    private record Hit(int x, int y, int w, int h, boolean inList, Runnable action) { }

    private final List<Hit> hits = new ArrayList<>();
    private Set<KeyMapping> vanilla;
    private EditBox search;
    private String query = "";
    private int tab;
    private int scroll;
    private int maxScroll;
    private KeyMapping capturing;
    private boolean confirmReset;

    public HudScreen() {
        super(Component.literal("InterFace HUD"));
    }

    @Override
    protected void init() {
        vanilla = findVanilla(minecraft.options);
        search = new EditBox(font, 100, 24, Math.max(80, width - 108), 18, Component.literal("Search"));
        search.setHint(Component.literal("Search name or key..."));
        search.setValue(query);
        search.setResponder(s -> {
            query = s;
            scroll = 0;
        });
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal("Reset all"), b -> {
            if (confirmReset) BindingStore.resetAll();
            confirmReset = !confirmReset;
            b.setMessage(Component.literal(confirmReset ? "Click to confirm" : "Reset all"));
        }).bounds(width / 2 - 124, height - 26, 120, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 + 4, height - 26, 120, 20).build());
    }

    /** Vanilla bindings are the ones held in Options' own fields; the rest come from mods. */
    private static Set<KeyMapping> findVanilla(Options options) {
        Set<KeyMapping> out = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Field field : Options.class.getDeclaredFields()) {
            try {
                field.setAccessible(true);
                if (KeyMapping.class.isAssignableFrom(field.getType())) {
                    out.add((KeyMapping) field.get(options));
                } else if (field.getType() == KeyMapping[].class) {
                    KeyMapping[] array = (KeyMapping[]) field.get(options);
                    if (array != options.keyMappings) Collections.addAll(out, array);
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Static or inaccessible field: nothing to collect.
            }
        }
        return out;
    }

    private boolean inTab(KeyMapping m) {
        Options o = minecraft.options;
        boolean hotbar = Arrays.asList(o.keyHotbarSlots).contains(m);
        boolean movement = vanilla.contains(m) && m.getCategory() == KeyMapping.Category.MOVEMENT;
        boolean combat = m == o.keyAttack || m == o.keyUse || m == o.keySwapOffhand;
        boolean inventory = vanilla.contains(m) && m.getCategory() == KeyMapping.Category.INVENTORY;
        boolean mouse = m == o.keyAttack || m == o.keyUse || m == o.keyPickItem;
        return switch (tab) {
            case 1 -> movement;
            case 2 -> combat;
            case 3 -> inventory && !hotbar;
            case 4 -> hotbar;
            case 5 -> mouse;
            case 6 -> vanilla.contains(m) && !hotbar && !movement && !combat && !inventory && !mouse;
            case 7 -> !vanilla.contains(m);
            default -> true;
        };
    }

    private boolean matchesQuery(KeyMapping m) {
        StringBuilder text = new StringBuilder(I18n.get(m.getName()))
                .append(' ').append(m.getCategory().label().getString())
                .append(' ').append(m.getTranslatedKeyMessage().getString());
        for (InputConstants.Key k : BindingStore.extras(m.getName())) {
            text.append(' ').append(k.getDisplayName().getString());
        }
        return text.toString().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT).trim());
    }

    private void box(GuiGraphics g, int x, int y, int w, String label, int color,
                     boolean inList, Runnable action) {
        g.fill(x, y, x + w, y + 14, color);
        g.drawString(font, label, x + 4, y + 3, 0xFFFFFFFF, false);
        if (action != null) hits.add(new Hit(x, y, w, 14, inList, action));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        g.fill(0, 0, width, 20, 0xC0101418);
        g.fill(0, 19, width, 20, ACCENT);
        g.drawCenteredString(font, title, width / 2, 6, 0xFFFFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            box(g, 8, 24 + i * 17, 84, TABS[i], i == tab ? 0xFF267A73 : 0xC0242A30, false, () -> {
                tab = index;
                scroll = 0;
                capturing = null;
            });
        }

        int left = 100, right = width - 8, top = 46, bottom = height - 32;
        g.fill(left, top, right, bottom, 0x90000000);
        g.enableScissor(left, top, right, bottom);
        int y = top + 4 - scroll;
        for (KeyMapping m : minecraft.options.keyMappings) {
            if (inTab(m) && matchesQuery(m)) y = row(g, m, left + 4, y, right - 4);
        }
        g.disableScissor();
        maxScroll = Math.max(0, y + scroll - bottom);
        scroll = Math.min(scroll, maxScroll);

        if (capturing != null) {
            g.drawCenteredString(font, "Press a key or mouse button (Esc cancels)",
                    width / 2, height - 38, ACCENT);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    /** Draws one binding; chips wrap, so any number of inputs fits. */
    private int row(GuiGraphics g, KeyMapping m, int left, int y, int right) {
        g.drawString(font, I18n.get(m.getName()), left, y + 2, 0xFFFFFFFF, false);
        box(g, right - 42, y, 42, "Reset", 0xFF5A4630, true, () -> BindingStore.reset(m.getName()));
        int x = left;
        int line = y + 16;
        String original = m.getTranslatedKeyMessage().getString();
        int w = font.width(original) + 8;
        box(g, x, line, w, original, 0xFF3A4048, true, null);
        x += w + 3;
        for (InputConstants.Key key : BindingStore.extras(m.getName())) {
            String label = key.getDisplayName().getString() + "  x";
            w = font.width(label) + 8;
            if (x + w > right) {
                x = left;
                line += 16;
            }
            box(g, x, line, w, label, 0xFF23635E, true, () -> BindingStore.remove(m.getName(), key));
            x += w + 3;
        }
        String add = capturing == m ? "> ? <" : "+";
        w = font.width(add) + 8;
        if (x + w > right) {
            x = left;
            line += 16;
        }
        box(g, x, line, w, add, 0xFF2E7D32, true, () -> {
            capturing = m;
            setFocused(null);
        });
        g.fill(left, line + 17, right, line + 18, 0x40FFFFFF);
        return line + 22;
    }

    private void capture(InputConstants.Key key) {
        KeyMapping target = capturing;
        capturing = null;
        // The vanilla key already triggers the action; do not list it twice.
        if (!key.equals(InputConstants.UNKNOWN) && !key.getDisplayName().getString()
                .equals(target.getTranslatedKeyMessage().getString())) {
            BindingStore.add(target.getName(), key);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (capturing != null) {
            capture(InputConstants.Type.MOUSE.getOrCreate(event.button()));
            return true;
        }
        if (event.button() == 0) {
            for (Hit hit : hits) {
                boolean visible = !hit.inList() || (event.y() >= 46 && event.y() < height - 32);
                if (visible && event.x() >= hit.x() && event.x() < hit.x() + hit.w()
                        && event.y() >= hit.y() && event.y() < hit.y() + hit.h()) {
                    setFocused(null);
                    hit.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (capturing != null) {
            if (event.key() == 256) capturing = null; // Escape
            else capture(InputConstants.getKey(event));
            return true;
        }
        if (!search.isFocused() && InterfaceHud.menuKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (vertical * 24)));
        return true;
    }
}
