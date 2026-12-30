package com.example.ccicons;

import net.minecraft.nbt.Tag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TippedArrowItem;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.block.entity.BannerPattern;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class IconDetails {
    public static void add(Map<? super String, Object> out, ItemStack stack) {
        var icon = new HashMap<String, Object>();

        if (stack.getItem() instanceof DyeableLeatherItem leather && leather.hasCustomColor(stack)) {
            icon.put("colour", leather.getColor(stack) & 0xFFFFFF);
        }

        if (stack.getItem() instanceof PotionItem || stack.getItem() instanceof TippedArrowItem) {
            icon.put("colour", PotionUtils.getColor(stack) & 0xFFFFFF);
        }

        var explosion = stack.getTagElement("Explosion");
        if (explosion != null && stack.is(Items.FIREWORK_STAR)) {
            var colours = explosion.getIntArray("Colors");
            if (colours.length > 0) {
                long r = 0, g = 0, b = 0;
                for (var c : colours) {
                    r += c >> 16 & 255;
                    g += c >> 8 & 255;
                    b += c & 255;
                }
                icon.put("colour", (int) (r / colours.length << 16 | g / colours.length << 8 | b / colours.length));
            }
        }

        var block = stack.getTagElement("BlockEntityTag");
        if (block != null) {
            if (block.contains("Base", Tag.TAG_ANY_NUMERIC)) {
                icon.put("base", DyeColor.byId(block.getInt("Base")).getName());
            }

            var list = block.getList("Patterns", Tag.TAG_COMPOUND);
            var patterns = new ArrayList<Map<String, String>>();
            for (var i = 0; i < list.size() && patterns.size() < 16; i++) {
                var entry = list.getCompound(i);
                var holder = BannerPattern.byHash(entry.getString("Pattern"));
                if (holder == null) continue;
                var colour = DyeColor.byId(entry.getInt("Color")).getName();
                holder.unwrapKey().ifPresent(key ->
                        patterns.add(Map.of("pattern", key.location().toString(), "colour", colour)));
            }
            if (!patterns.isEmpty()) icon.put("patterns", patterns);
        }

        if (!icon.isEmpty()) out.put("icon", icon);
    }
}
