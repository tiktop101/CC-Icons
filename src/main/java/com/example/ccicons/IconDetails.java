package com.example.ccicons;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class IconDetails {
    public static void add(Map<? super String, Object> out, ItemStack stack) {
        var icon = new HashMap<String, Object>();

        var dyed = stack.get(DataComponents.DYED_COLOR);
        if (dyed != null) icon.put("colour", dyed.rgb() & 0xFFFFFF);

        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null) icon.put("colour", potion.getColor() & 0xFFFFFF);

        var firework = stack.get(DataComponents.FIREWORK_EXPLOSION);
        if (firework != null && stack.is(Items.FIREWORK_STAR) && !firework.colors().isEmpty()) {
            int r = 0, g = 0, b = 0, count = firework.colors().size();
            for (var i = 0; i < count; i++) {
                var c = firework.colors().getInt(i);
                r += c >> 16 & 255;
                g += c >> 8 & 255;
                b += c & 255;
            }
            icon.put("colour", r / count << 16 | g / count << 8 | b / count);
        }

        var base = stack.get(DataComponents.BASE_COLOR);
        if (base != null) icon.put("base", base.getName());

        var banner = stack.get(DataComponents.BANNER_PATTERNS);
        if (banner != null && !banner.layers().isEmpty()) {
            var patterns = new ArrayList<Map<String, String>>();
            for (var layer : banner.layers()) {
                if (patterns.size() >= 16) break;
                patterns.add(Map.of("pattern", layer.pattern().value().assetId().toString(),
                        "colour", layer.color().getName()));
            }
            icon.put("patterns", patterns);
        }

        if (!icon.isEmpty()) out.put("icon", icon);
    }
}
