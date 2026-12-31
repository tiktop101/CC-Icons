package com.example.ccicons;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Map;

public class EntityIcons {
    static final List<String> DYES = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
    static final int[] DYE_COLOURS = { 0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
            0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21 };

    private final JsonArray elements = new JsonArray();
    private final Map<String, String> textures;
    private int width = 64;
    private int height = 64;

    private EntityIcons(Map<String, String> textures) {
        this.textures = textures;
    }

    static JsonArray build(String name, Map<String, String> textures) {
        var icon = new EntityIcons(textures);
        if (name.endsWith("chest")) icon.chest(name);
        else if (name.endsWith("shulker_box")) icon.shulker(name);
        else if (name.endsWith("_bed")) icon.bed(name.substring(0, name.length() - 4));
        else if (name.endsWith("_banner")) icon.banner();
        else if (name.equals("dragon_head")) icon.dragon();
        else if (name.equals("piglin_head")) icon.piglin();
        else if (name.endsWith("_head") || name.endsWith("_skull")) icon.head(name);
        else if (name.equals("shield")) icon.shield();
        else if (name.equals("copper_golem_statue")) icon.golem();
        else if (name.equals("villager")) icon.villager();
        else if (name.equals("casket")) icon.casket();
        else if (name.equals("conduit")) icon.conduit();
        else if (name.equals("decorated_pot")) icon.pot();
        else return null;
        return icon.elements;
    }

    private void skin(String key, String path, int w, int h) {
        textures.put(key, "minecraft:entity/" + path);
        width = w;
        height = h;
    }

    private static JsonArray array(double... values) {
        var array = new JsonArray();
        for (var value : values) array.add(value);
        return array;
    }

    private static JsonObject element(double x, double y, double z, double X, double Y, double Z) {
        var element = new JsonObject();
        element.add("from", array(x, y, z));
        element.add("to", array(X, Y, Z));
        element.add("faces", new JsonObject());
        return element;
    }

    private JsonObject face(JsonObject element, String side, String key, double u, double v, double U, double V) {
        var face = new JsonObject();
        face.addProperty("texture", "#" + key);
        face.add("uv", array(u * 16 / width, v * 16 / height, U * 16 / width, V * 16 / height));
        element.getAsJsonObject("faces").add(side, face);
        return face;
    }

    private JsonObject box(String key, double[] at, int u, int v, int w, int h, int d) {
        var e = element(at[0], at[1], at[2], at[3], at[4], at[5]);
        face(e, "up", key, u + d, v, u + d + w, v + d);
        face(e, "down", key, u + d + w, v, u + d + 2 * w, v + d);
        face(e, "west", key, u, v + d, u + d, v + d + h);
        face(e, "south", key, u + d, v + d, u + d + w, v + d + h);
        face(e, "east", key, u + d + w, v + d, u + 2 * d + w, v + d + h);
        face(e, "north", key, u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h);
        elements.add(e);
        return e;
    }

    private void flipped(double[] at, int u, int v, int w, int h, int d) {
        var e = element(at[0], at[1], at[2], at[3], at[4], at[5]);
        face(e, "up", "skin", u + d + w, v, u + d + 2 * w, v + d);
        face(e, "down", "skin", u + d, v, u + d + w, v + d);
        face(e, "west", "skin", u, v + d + h, u + d, v + d);
        face(e, "north", "skin", u + d, v + d + h, u + d + w, v + d);
        face(e, "east", "skin", u + d + w, v + d + h, u + 2 * d + w, v + d);
        face(e, "south", "skin", u + 2 * d + w, v + d + h, u + 2 * d + 2 * w, v + d);
        elements.add(e);
    }

    private static double[] at(double... values) {
        return values;
    }

    private void chest(String name) {
        var kind = name.startsWith("ender") ? "ender" : name.startsWith("trapped") ? "trapped" : "normal";
        skin("skin", "chest/" + kind, 64, 64);
        flipped(at(1, 0, 1, 15, 10, 15), 0, 19, 14, 10, 14);
        flipped(at(1, 9, 1, 15, 14, 15), 0, 0, 14, 5, 14);
        flipped(at(7, 7, 15, 9, 11, 16), 0, 0, 2, 4, 1);
    }

    private void shulker(String name) {
        var colour = name.equals("shulker_box") ? "" : "_" + name.substring(0, name.length() - 12);
        skin("skin", "shulker/shulker" + colour, 64, 64);
        box("skin", at(0, 4, 0, 16, 16, 16), 0, 0, 16, 12, 16);
        box("skin", at(0, 0, 0, 16, 8, 16), 0, 28, 16, 8, 16);
    }

    private void bed(String colour) {
        skin("skin", "bed/" + colour, 64, 64);
        for (var half = 0; half < 2; half++) {
            var z = -16 * half;
            var v = 22 * half;
            var e = element(0, 3, z, 16, 9, z + 16);
            face(e, "up", "skin", 22, v + 22, 6, v + 6);
            face(e, "west", "skin", 6, v + 6, 0, v + 22).addProperty("rotation", 90);
            face(e, "east", "skin", 22, v + 22, 28, v + 6).addProperty("rotation", 90);
            if (half == 0) face(e, "south", "skin", 6, 6, 22, 0);
            else face(e, "north", "skin", 22, 22, 38, 28);
            elements.add(e);
        }
        for (var x = 0; x <= 13; x += 13) {
            box("skin", at(x, 0, -16, x + 3, 3, -13), 50, 0, 3, 3, 3);
            box("skin", at(x, 0, 13, x + 3, 3, 16), 50, 0, 3, 3, 3);
        }
    }

    private void head(String name) {
        switch (name) {
            case "skeleton_skull" -> skin("skin", "skeleton/skeleton", 64, 32);
            case "wither_skeleton_skull" -> skin("skin", "skeleton/wither_skeleton", 64, 32);
            case "creeper_head" -> skin("skin", "creeper/creeper", 64, 32);
            case "zombie_head" -> skin("skin", "zombie/zombie", 64, 64);
            default -> skin("skin", "player/wide/steve", 64, 64);
        }
        box("skin", at(4, 0, 4, 12, 8, 12), 0, 0, 8, 8, 8);
        if (height == 64) box("skin", at(3.75, -0.25, 3.75, 12.25, 8.25, 12.25), 32, 0, 8, 8, 8);
    }

    private void piglin() {
        skin("skin", "piglin/piglin", 64, 64);
        box("skin", at(3, 0, 4, 13, 8, 12), 0, 0, 10, 8, 8);
        box("skin", at(6, 0, 12, 10, 4, 13), 31, 1, 4, 4, 1);
        box("skin", at(5, 0, 12, 6, 2, 13), 2, 4, 1, 2, 1);
        box("skin", at(10, 0, 12, 11, 2, 13), 2, 0, 1, 2, 1);
        ear(box("skin", at(13, 2, 6, 14, 7, 10), 51, 6, 1, 5, 4), 13, 22.5);
        ear(box("skin", at(2, 2, 6, 3, 7, 10), 39, 6, 1, 5, 4), 3, -22.5);
    }

    private static void ear(JsonObject element, double x, double angle) {
        var rotation = new JsonObject();
        rotation.add("origin", array(x, 7, 8));
        rotation.addProperty("axis", "z");
        rotation.addProperty("angle", angle);
        element.add("rotation", rotation);
    }

    private void dragon() {
        skin("skin", "enderdragon/dragon", 256, 256);
        part(-6, -1, -24, 176, 44, 12, 5, 16);
        part(-8, -8, -10, 112, 30, 16, 16, 16);
        part(-6, 4, -24, 176, 65, 12, 4, 16);
        for (var x = -5; x <= 3; x += 8) {
            part(x, -12, -4, 0, 0, 2, 4, 6);
            part(x, -3, -22, 112, 0, 2, 2, 4);
        }
    }

    private void part(int x, int y, int z, int u, int v, int w, int h, int d) {
        var s = 0.75;
        box("skin", at(8 + x * s, 6 - (y + h) * s, 8 - (z + d) * s, 8 + (x + w) * s, 6 - y * s, 8 - z * s), u, v, w, h, d);
    }

    private void banner() {
        skin("cloth", "banner/base", 64, 64);
        var s = 2.0 / 3;
        var flag = box("cloth", at(8 - 10 * s, 8 - 8 * s, 8 + s, 8 + 10 * s, 8 + 32 * s, 8 + 2 * s), 0, 0, 20, 40, 1);
        for (var face : flag.getAsJsonObject("faces").entrySet()) face.getValue().getAsJsonObject().addProperty("tintindex", 0);
        skin("wood", "banner/banner_base", 64, 64);
        box("wood", at(8 - s, 8 - 12 * s, 8 - s, 8 + s, 8 + 30 * s, 8 + s), 44, 0, 2, 42, 2);
        box("wood", at(8 - 10 * s, 8 + 30 * s, 8 - s, 8 + 10 * s, 8 + 32 * s, 8 + s), 0, 42, 20, 2, 2);
    }

    private void shield() {
        skin("skin", "shield/shield_base_nopattern", 64, 64);
        box("skin", at(-6, -11, 1, 6, 11, 2), 0, 0, 12, 22, 1);
        box("skin", at(-1, -3, -5, 1, 3, 1), 26, 0, 2, 6, 6);
    }

    private void golem() {
        skin("skin", "copper_golem/copper_golem", 64, 64);
        box("skin", at(4, 0, 6, 8, 5, 10), 0, 27, 4, 5, 4);
        box("skin", at(8, 0, 6, 12, 5, 10), 16, 27, 4, 5, 4);
        box("skin", at(4, 5, 5, 12, 11, 11), 0, 15, 8, 6, 6);
        box("skin", at(1, 1, 6, 4, 11, 10), 36, 16, 3, 10, 4);
        box("skin", at(12, 1, 6, 15, 11, 10), 50, 16, 3, 10, 4);
        box("skin", at(4, 11, 3, 12, 16, 13), 0, 0, 8, 5, 10);
        box("skin", at(7, 10, 13, 9, 13, 15), 56, 0, 2, 3, 2);
        box("skin", at(7, 16, 7, 9, 20, 9), 37, 8, 2, 4, 2);
        box("skin", at(6, 20, 6, 10, 24, 10), 37, 0, 4, 4, 4);
    }

    private void villager() {
        skin("skin", "villager/villager", 64, 64);
        box("skin", at(4, 0, 4, 12, 10, 12), 0, 0, 8, 10, 8);
        box("skin", at(7, -1, 12, 9, 3, 14), 24, 0, 2, 4, 2);
    }

    private void casket() {
        width = 64;
        height = 64;
        box("skin", at(0, 4, 1, 16, 14, 15), 0, 0, 16, 10, 14);
        box("skin", at(1, 0, 6, 15, 10, 14), 1, 28, 14, 10, 8);
        box("skin", at(1, 4, 2, 2, 10, 6), 0, 26, 1, 6, 4);
        box("skin", at(14, 4, 2, 15, 10, 6), 40, 26, 1, 6, 4);
        box("skin", at(1, 0, 2, 15, 4, 6), 0, 56, 14, 4, 4);
    }

    private void conduit() {
        skin("skin", "conduit/base", 32, 16);
        box("skin", at(5, 5, 5, 11, 11, 11), 0, 0, 6, 6, 6);
    }

    private void pot() {
        skin("side", "decorated_pot/decorated_pot_side", 16, 16);
        var body = element(1, 0, 1, 15, 16, 15);
        for (var side : new String[] { "north", "south", "east", "west" }) face(body, side, "side", 1, 0, 15, 16);
        skin("skin", "decorated_pot/decorated_pot_base", 32, 32);
        face(body, "up", "skin", 0, 13, 14, 27);
        elements.add(body);
        box("skin", at(5, 16, 5, 11, 17, 11), 0, 5, 6, 1, 6);
        box("skin", at(4, 17, 4, 12, 20, 12), 0, 0, 8, 3, 8);
    }
}
