package com.example.ccicons;

import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IconsAPI implements ILuaAPI {
    private final IconLoader loader;

    public IconsAPI(IconLoader loader) {
        this.loader = loader;
    }

    @Override
    public String[] getNames() {
        return new String[] { "icons" };
    }

    private static Identifier item(String name) {
        if (name.length() > 256) return null;
        var id = Identifier.tryParse(name);
        return id != null && BuiltInRegistries.ITEM.containsKey(id) ? id : null;
    }

    private static Look look(Map<?, ?> icon) {
        var colour = icon.get("colour") instanceof Number n ? n.intValue() & 0xFFFFFF : null;
        var base = icon.get("base") instanceof String text && EntityIcons.DYES.contains(text) ? text : null;

        var patterns = new ArrayList<Look.Pattern>();
        if (icon.get("patterns") instanceof Map<?, ?> list) {
            for (var i = 1; i <= 16; i++) {
                if (!(list.get((double) i) instanceof Map<?, ?> layer)) break;
                if (!(layer.get("pattern") instanceof String asset && layer.get("colour") instanceof String dye)) continue;
                if (asset.length() > 256 || Identifier.tryParse(asset) == null) continue;
                if (EntityIcons.DYES.contains(dye)) patterns.add(new Look.Pattern(asset, dye));
            }
        }
        var wood = icon.get("wood") instanceof String text && text.matches("[a-z_]{1,32}") ? text : null;
        var main = icon.get("main") instanceof Number n ? n.intValue() & 0xFFFFFF : null;
        var accent = icon.get("accent") instanceof Number n ? n.intValue() & 0xFFFFFF : null;
        return new Look(colour, base, List.copyOf(patterns), null, wood, main, accent);
    }

    private static Map<Integer, Integer> colour(int c) {
        var alpha = IconRenderer.alpha(c);
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        return alpha == 255 ? Map.of(1, r, 2, g, 3, b) : Map.of(1, r, 2, g, 3, b, 4, alpha);
    }

    @LuaFunction
    public final Object[] get(IArguments args) throws LuaException {
        String name;
        String label = args.optString(1).orElse(null);
        var look = Look.PLAIN;

        if (args.get(0) instanceof Map<?, ?> detail) {
            if (!(detail.get("name") instanceof String text)) return new Object[] { null, "item details have no name" };
            name = text;
            if (label == null && detail.get("displayName") instanceof String shown) label = shown;
            if (detail.get("icon") instanceof Map<?, ?> icon) look = look(icon);
        } else {
            name = args.getString(0);
        }

        var id = item(name);
        if (id == null) return new Object[] { null, "unknown item" };

        if (loader.downloading()) return new Object[] { null, "textures are still downloading" };

        var texture = loader.get(id, label, look);
        if (texture.isEmpty()) return new Object[] { null, "no texture available on this server" };

        var image = texture.get();
        Map<Integer, Object> grid = new HashMap<>();
        for (var y = 0; y < image.height(); y++) {
            Map<Integer, Object> row = new HashMap<>();
            for (var x = 0; x < image.width(); x++) {
                var c = image.pixels()[y * image.width() + x];
                row.put(x + 1, c < 0 ? Boolean.FALSE : colour(c));
            }
            grid.put(y + 1, row);
        }
        return new Object[] { grid };
    }
}
