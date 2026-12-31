package com.example.ccicons;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class IconRenderer {
    public interface Assets {
        byte[] read(String namespace, String path) throws IOException;
    }

    public static final int SIZE = 32;

    private static final class Model {
        final Map<String, String> textures = new HashMap<>();
        JsonArray elements;
        List<FramedShapes.Triangle> triangles;
        JsonObject gui;
        String light;
        boolean builtin;
        boolean wholeTexture;
        JsonObject special;
        final List<Map.Entry<String, Integer>> overlays = new ArrayList<>();
        final Map<String, JsonObject> paint = new HashMap<>();
        String obj;
        boolean flipV;
        String groups;
        int[] tints;
        boolean backpack;
        String wood = "acacia";
        final Map<String, String> tier = new HashMap<>();
        String fluid;
        Integer tint;
        final List<Model> parts = new ArrayList<>();
    }

    private static final Map<String, List<String>> CODE_PARTS = Map.of(
            "create:wrench", List.of("create:item/wrench/gear"),
            "create:potato_cannon", List.of("create:item/potato_cannon/cog"),
            "create:handheld_worldshaper", List.of("create:item/handheld_worldshaper/core",
                    "create:item/handheld_worldshaper/core_glow", "create:item/handheld_worldshaper/accelerator"),
            "create:extendo_grip", List.of("create:item/extendo_grip/cog"),
            "pocket:compression_gun", List.of("pocket:item/compression_gun/cog"),
            "pocket:pearlescent_compression_gun", List.of("pocket:item/compression_gun/cog_pearlescent"),
            "pocket:creative_shrink_ray", List.of("pocket:item/creative_shrink_ray/core",
                    "pocket:item/creative_shrink_ray/core_glow", "pocket:item/creative_shrink_ray/accelerator"),
            "pocket:glue_gun", List.of("pocket:item/glue_gun/cog"));

    private record Fluid(String texture, int tint) {}

    private static final Map<String, Fluid> CODE_FLUIDS = codeFluids();

    private final Assets assets;

    public IconRenderer(Assets assets) {
        this.assets = assets;
    }

    private static Map<String, Fluid> codeFluids() {
        var fluids = new HashMap<String, Fluid>();
        var mekanism = "hydrogen=FFFFFF oxygen=6CE2FF chlorine=CFE800 sulfur_dioxide=A99D90 sulfur_trioxide=CE6C6C "
                + "sulfuric_acid=82802B hydrogen_chloride=A8F1E9 hydrofluoric_acid=C6C7BD uranium_oxide=E1F573 "
                + "uranium_hexafluoride=809960 ethene=EACCF9 sodium=E9FEF4 superheated_sodium=D19469 "
                + "brine=FEEF9C lithium=EBA400 nutritional_paste=EB6CA3";
        var generators = "bioethanol=CEEB3D deuterium=FF3232 fusion_fuel=7E007D tritium=64FF70";
        for (var mod : List.of(Map.entry("mekanism", mekanism), Map.entry("mekanismgenerators", generators))) {
            for (var pair : mod.getValue().split(" ")) {
                var part = pair.split("=");
                fluids.put(mod.getKey() + ":" + part[0],
                        new Fluid("mekanism:liquid/liquid", Integer.parseInt(part[1], 16)));
            }
        }
        fluids.put("mekanism:heavy_water", new Fluid("minecraft:block/water_still", 0x0D1455));
        fluids.put("mekanism:steam", new Fluid("mekanism:liquid/steam", 0xFFFFFF));
        fluids.put("immersiveengineering:phenolic_resin",
                new Fluid("immersiveengineering:block/fluid/resin_still", 0xFFFFFF));
        fluids.put("immersiveengineering:high_power_biodiesel",
                new Fluid("immersiveengineering:block/fluid/biodiesel_still", 0xFFFFFF));
        for (var fluid : ("nutrient_distillation dew_of_the_void vapor_of_levity hootch rocket_fuel fire_water "
                + "xp_juice liquid_sunshine liquid_darkness cloud_seed cloud_seed_concentrated").split(" ")) {
            fluids.put("enderio:fluid_" + fluid + "_still", new Fluid("enderio:block/" + fluid + "_still", 0xFFFFFF));
        }
        for (var fluid : ("latex meat sewage essence sludge pink_slime biofuel ether_gas raw_ore_meat "
                + "fermented_ore_meat").split(" ")) {
            var texture = fluid.equals("fermented_ore_meat") ? "ether_gas" : fluid;
            fluids.put("industrialforegoing:" + fluid,
                    new Fluid("industrialforegoing:block/fluids/" + texture + "_still", 0xFFFFFF));
        }
        return Map.copyOf(fluids);
    }

    private static final Pattern ENDERIO_GLASS = Pattern.compile("(?:clear_glass|fused_quartz)(?:_[a-z]+)??_"
            + "(white|orange|magenta|light_blue|yellow|lime|pink|gray|light_gray|cyan|purple|blue|brown|green|red|black)");

    private static final Map<String, Integer> MAP_COLOURS = Map.ofEntries(
            Map.entry("white", 0xFFFFFF), Map.entry("orange", 0xD87F33), Map.entry("magenta", 0xB24CD8),
            Map.entry("light_blue", 0x6699D8), Map.entry("yellow", 0xE5E533), Map.entry("lime", 0x7FCC19),
            Map.entry("pink", 0xF27FA5), Map.entry("gray", 0x4C4C4C), Map.entry("light_gray", 0x999999),
            Map.entry("cyan", 0x4C7F99), Map.entry("purple", 0x7F3FB2), Map.entry("blue", 0x334CB2),
            Map.entry("brown", 0x664C33), Map.entry("green", 0x667F33), Map.entry("red", 0x993333),
            Map.entry("black", 0x191919));

    private static String chestSkin(String namespace, String name) {
        if (!name.endsWith("_chest")) return null;
        var kind = name.substring(0, name.length() - 6);
        switch (namespace) {
            case "ironchest":
                return "ironchest:model/" + name;
            case "quark": {
                var trapped = kind.startsWith("trapped_");
                if (trapped) kind = kind.substring(8);
                var lootr = kind.startsWith("lootr_");
                if (lootr) kind = kind.substring(6);
                return "quark:quark_variant_chests/" + kind + "/" + (lootr ? "lootr_" : "") + (trapped ? "trap" : "normal");
            }
            case "twilightforest": {
                if (kind.equals("skull")) return "twilightforest:entity/casket/skull_chest";
                var trapped = kind.endsWith("_trapped");
                if (trapped) kind = kind.substring(0, kind.length() - 8);
                if (kind.equals("dark")) kind = "darkwood";
                if (kind.equals("twilight_oak")) kind = "twilight";
                return "twilightforest:entity/chest/" + kind + "/" + (trapped ? "trapped" : "single");
            }
            default:
                return null;
        }
    }

    private void backpack(Model model) throws IOException {
        for (var piece : List.of("base", "straps", "left_pouch", "right_pouch", "front_pouch")) {
            var part = load("sophisticatedbackpacks:block/backpack_" + piece);
            var clips = model.textures.get("clips");
            if (clips != null) part.textures.put("clips", clips);
            part.tints = new int[] { 0xCC613A, 0x622E1A };
            model.parts.add(part);
        }
    }

    private void flag(Model model, String colour) {
        var dye = EntityIcons.DYES.indexOf(colour);
        if (dye < 0) return;
        model.parts.add(box("supplementaries:block/flag_post", 0xFFFFFF, new double[] { -4.5, 0, 7 },
                new double[] { -2.5, 16, 9 }, Map.of("north", "0,0,2,16", "south", "0,0,2,16",
                        "east", "0,0,2,16", "west", "0,0,2,16", "up", "2,0,4,2")));
        model.parts.add(box("supplementaries:entity/banner/flags/base", EntityIcons.DYE_COLOURS[dye],
                new double[] { -2.5, 0, 7.5 }, new double[] { 21.5, 16, 8.5 },
                Map.of("south", "0,0,12,16", "north", "12,0,0,16", "east", "11.5,0,12,16", "up", "0,0,12,1")));
    }

    private static Model box(String texture, int tint, double[] from, double[] to, Map<String, String> faces) {
        var element = new JsonObject();
        for (var end : List.of(Map.entry("from", from), Map.entry("to", to))) {
            var values = new JsonArray();
            for (var value : end.getValue()) values.add(value);
            element.add(end.getKey(), values);
        }
        var sides = new JsonObject();
        for (var face : faces.entrySet()) {
            var uv = new JsonArray();
            for (var value : face.getValue().split(",")) uv.add(Double.parseDouble(value));
            var data = new JsonObject();
            data.addProperty("texture", "#side");
            data.add("uv", uv);
            sides.add(face.getKey(), data);
        }
        element.add("faces", sides);

        var part = new Model();
        part.textures.put("side", texture);
        part.tint = tint;
        part.elements = new JsonArray();
        part.elements.add(element);
        return part;
    }

    private static int paintColour(String name) {
        if (!name.endsWith("_paint_ball")) return -1;
        var colour = name.substring(0, name.length() - "_paint_ball".length());
        var lumen = colour.endsWith("_lumen");
        if (lumen) colour = colour.substring(0, colour.length() - "_lumen".length());
        var list = ("white=DBDBDB orange=FAAE44 magenta=B82AB8 light_blue=82ACE7 yellow=F8FF4A lime=BBFF51 pink=F8B5D7 "
                + "gray=A0A0A0 light_gray=CDCDCD cyan=51AAC6 purple=A453CE blue=514AFF brown=B7967F green=60E32E "
                + "red=FF003C black=565656").split(" ");
        for (var entry : list) {
            var part = entry.split("=");
            if (!part[0].equals(colour)) continue;
            var rgb = Integer.parseInt(part[1], 16);
            if (!lumen) return rgb;
            var out = 0;
            for (var shift = 16; shift >= 0; shift -= 8) out |= (int) (76 + (rgb >> shift & 255) * 0.7f) << shift;
            return out;
        }
        return -1;
    }

    public int[] render(String namespace, String name) throws IOException {
        return render(namespace, name, Look.PLAIN);
    }

    public int[] render(String namespace, String name, Look look) throws IOException {
        var model = item(namespace, name, look);
        if (namespace.equals("framedblocks")) model = framed(name, model);
        if (namespace.equals("twilightforest") && name.equals("keepsake_casket")) {
            model = load("minecraft:block/block");
            model.elements = EntityIcons.build("casket", model.textures);
            model.textures.put("skin", "twilightforest:entity/casket/keepsake_casket_0");
        }
        for (var id : CODE_PARTS.getOrDefault(namespace + ":" + name, List.of())) model.parts.add(load(id));
        if (model.backpack) backpack(model);
        var glass = ENDERIO_GLASS.matcher(name);
        if (namespace.equals("enderio") && glass.matches()) model.tints = new int[] { MAP_COLOURS.get(glass.group(1)) };
        if (namespace.equals("ae2")) {
            var paint = paintColour(name);
            if (paint >= 0) model.tints = new int[] { paint, paint, paint, paint };
            if (name.equals("memory_card")) {
                model.textures.put("layer0", "ae2:item/memory_card_pins");
                model.textures.put("layer1", "ae2:item/memory_card_base");
            }
        }
        if (namespace.equals("supplementaries")) {
            if (name.equals("altimeter")) model.textures.put("layer0", "supplementaries:item/altimeter/altimeter");
            if (name.equals("confetti_popper")) model.textures.put("layer0", "supplementaries:item/confetti_popper");
            if (name.equals("lunch_basket") || name.equals("blackboard") || name.equals("spring_launcher_head")) {
                model.parts.add(load(name.equals("blackboard") ? "supplementaries:special_models/block/blackboard_frame"
                        : "supplementaries:block/" + name));
            }
        }
        if (namespace.equals("easy_villagers") && name.equals("villager")) {
            model = load("minecraft:item/template_skull");
            model.elements = EntityIcons.build("villager", model.textures);
        }
        var pixels = new int[SIZE * SIZE];
        Arrays.fill(pixels, -1);
        String vanilla = null;
        if (model.builtin) {
            vanilla = namespace.equals("sophisticatedstorage") ? storage(model, name, look) : special(model);
            if (look.skin() != null) model.textures.put("skin", look.skin());
            var chest = chestSkin(namespace, name);
            if (chest != null && vanilla == null) {
                model.elements = EntityIcons.build("chest", model.textures);
                model.textures.put("skin", chest);
            }
            if (namespace.equals("supplementaries") && name.startsWith("flag_")) flag(model, name.substring(5));
            if (model.special != null && string(model.special, "type", "").equals("geckolib:geckolib")) {
                geckolib(model, namespace, name);
            }
            if (model.elements == null && model.triangles == null && model.parts.isEmpty()) {
                var block = load(namespace + ":block/" + name);
                if (block.elements != null) model.parts.add(block);
            }
            if (model.elements == null && model.triangles == null && model.parts.isEmpty()
                    && model.textures.containsKey("particle")) {
                model.textures.put("layer0", model.textures.get("particle"));
            }
        }
        if (model.fluid != null) {
            container(model, pixels);
        } else if (model.triangles == null && model.textures.containsKey("layer0")) {
            flat(model, pixels);
            for (var part : model.parts) {
                if (part.textures.containsKey("layer0")) flat(part, pixels);
            }
        } else {
            inherit(model);
            var depth = new double[SIZE * SIZE];
            Arrays.fill(depth, -Double.MAX_VALUE);
            solid(model, model, pixels, depth);
            if (vanilla != null && model.elements != null) patterns(model, vanilla, look, pixels, depth);
            for (var overlay : model.overlays) {
                var part = new Model();
                part.textures.put("skin", overlay.getKey());
                part.elements = model.elements;
                part.tint = overlay.getValue();
                solid(model, part, pixels, depth);
            }
        }
        return Arrays.stream(pixels).anyMatch(p -> p >= 0) ? pixels : null;
    }

    private static String string(JsonObject json, String key, String fallback) {
        var value = json.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : fallback;
    }

    private static String type(JsonObject json) {
        var type = string(json, "type", "");
        return type.startsWith("minecraft:") ? type.substring(10) : type;
    }

    private Model item(String namespace, String name, Look look) throws IOException {
        var found = new ArrayList<Model>();
        var bytes = assets.read(namespace, "items/" + name + ".json");
        if (bytes != null) {
            var definition = parse(bytes);
            if (definition.has("model")) select(definition.getAsJsonObject("model"), look, found, 0);
        }
        if (found.isEmpty()) return load(namespace + ":item/" + name);

        var root = found.get(0);
        for (var other : found.subList(1, found.size())) {
            if (root.special != null && other.special != null && type(root.special).equals(type(other.special))) continue;
            root.parts.add(other);
        }
        return root;
    }

    private void select(JsonObject node, Look look, List<Model> out, int depth) throws IOException {
        if (depth > 16 || out.size() >= 16) return;
        switch (type(node)) {
            case "model" -> {
                var model = load(node.get("model").getAsString(), look);
                model.tints = node.has("tints") ? tints(node.getAsJsonArray("tints"), look) : new int[0];
                out.add(model);
            }
            case "special" -> {
                var model = load(string(node, "base", "minecraft:item/generated"));
                model.builtin = true;
                model.special = node.getAsJsonObject("model");
                out.add(model);
            }
            case "composite" -> {
                for (var child : node.getAsJsonArray("models")) select(child.getAsJsonObject(), look, out, depth + 1);
            }
            case "condition" -> {
                var dyed = string(node, "property", "").endsWith("has_component")
                        && string(node, "component", "").endsWith("dyed_color") && look.colour() != null;
                select(node.getAsJsonObject(dyed ? "on_true" : "on_false"), look, out, depth + 1);
            }
            case "select" -> {
                var property = string(node, "property", "");
                var wanted = property.endsWith("display_context") ? "gui"
                        : property.endsWith("context_dimension") ? "minecraft:overworld" : null;
                JsonObject chosen = null;
                var cases = node.getAsJsonArray("cases");
                for (var entry : cases) {
                    var when = entry.getAsJsonObject().get("when");
                    var values = new JsonArray();
                    if (when.isJsonArray()) values = when.getAsJsonArray();
                    else values.add(when);
                    for (var value : values) {
                        if (wanted != null && value.isJsonPrimitive() && value.getAsString().equals(wanted)) {
                            chosen = entry.getAsJsonObject().getAsJsonObject("model");
                        }
                    }
                }
                if (chosen == null) chosen = node.getAsJsonObject("fallback");
                if (chosen == null && !cases.isEmpty()) chosen = cases.get(0).getAsJsonObject().getAsJsonObject("model");
                if (chosen != null) select(chosen, look, out, depth + 1);
            }
            case "range_dispatch" -> {
                JsonObject chosen = null;
                var best = -Double.MAX_VALUE;
                var entries = node.getAsJsonArray("entries");
                for (var entry : entries) {
                    var threshold = entry.getAsJsonObject().get("threshold").getAsDouble();
                    if (threshold <= 0 && threshold >= best) {
                        best = threshold;
                        chosen = entry.getAsJsonObject().getAsJsonObject("model");
                    }
                }
                if (chosen == null) chosen = node.getAsJsonObject("fallback");
                if (chosen == null && !entries.isEmpty()) chosen = entries.get(0).getAsJsonObject().getAsJsonObject("model");
                if (chosen != null) select(chosen, look, out, depth + 1);
            }
            case "neoforge:fluid_container" -> {
                var model = new Model();
                model.fluid = node.get("fluid").getAsString();
                textures(model, node);
                out.add(model);
            }
            default -> {
                var id = string(node, "model", string(node, "base_model", null));
                if (node.has("base_model") && node.get("base_model").isJsonObject()) {
                    select(node.getAsJsonObject("base_model"), look, out, depth + 1);
                } else if (id != null) {
                    var model = load(id, look);
                    model.tints = node.has("tints") ? tints(node.getAsJsonArray("tints"), look) : new int[0];
                    out.add(model);
                }
            }
        }
    }

    private static int[] tints(JsonArray sources, Look look) {
        var tints = new int[sources.size()];
        for (var i = 0; i < tints.length; i++) {
            var source = sources.get(i).getAsJsonObject();
            var kind = type(source);
            var key = kind.equals("constant") ? "value" : "default";
            var colour = source.has(key) && source.get(key).isJsonPrimitive() ? source.get(key).getAsInt() : 0xFFFFFF;
            if (kind.equals("grass")) colour = 0x7CBD6B;
            var dyed = kind.equals("dye") || kind.equals("potion") || kind.equals("firework");
            tints[i] = dyed && look.colour() != null ? look.colour() : colour & 0xFFFFFF;
        }
        return tints;
    }

    private String special(Model model) {
        if (model.special == null) return null;
        if (!string(model.special, "type", "").startsWith("minecraft:")) return null;
        var kind = type(model.special);
        var shape = switch (kind) {
            case "chest", "shulker_box", "shield", "conduit", "decorated_pot", "player_head",
                    "copper_golem_statue" -> kind;
            case "bed" -> "white_bed";
            case "banner" -> "white_banner";
            case "head" -> {
                var head = string(model.special, "kind", "skeleton");
                yield head + (head.endsWith("skeleton") ? "_skull" : "_head");
            }
            default -> null;
        };
        if (shape == null) return null;
        model.elements = EntityIcons.build(shape, model.textures);
        if (kind.equals("copper_golem_statue")) {
            model.gui = JsonParser.parseString(
                    "{\"rotation\":[30,45,0],\"translation\":[0,-2,0],\"scale\":[0.52,0.52,0.52]}").getAsJsonObject();
        }

        var texture = string(model.special, "texture", null);
        if (texture != null && kind.equals("copper_golem_statue")) {
            model.textures.put("skin", space(texture) + ":" + path(texture).replaceFirst("^textures/", "")
                    .replaceFirst("\\.png$", ""));
        } else if (texture != null) {
            var folder = kind.equals("shulker_box") ? "shulker" : kind;
            model.textures.put("skin", space(texture) + ":entity/" + folder + "/" + path(texture));
        }
        if (kind.equals("banner")) {
            var dye = EntityIcons.DYES.indexOf(string(model.special, "color", "white"));
            if (dye >= 0) model.tints = new int[] { EntityIcons.DYE_COLOURS[dye] };
        }
        return kind;
    }

    private void geckolib(Model model, String namespace, String name) throws IOException {
        byte[] geometry = null;
        for (var folder : List.of("item/", "block/", "block/models/", "item/models/", "")) {
            geometry = assets.read(namespace, "geckolib/models/" + folder + name + ".geo.json");
            if (geometry != null) break;
        }
        if (geometry == null) return;
        for (var folder : List.of("item/", "block/", "models/", "block/models/", "item/models/")) {
            if (assets.read(namespace, "textures/" + folder + name + ".png") == null) continue;
            model.textures.put("side", namespace + ":" + folder + name);
            model.wholeTexture = true;
            model.triangles = GeoModel.build(parse(geometry));
            return;
        }
    }

    private String storage(Model model, String name, Look look) {
        if (!name.endsWith("chest") && !name.endsWith("shulker_box")) return special(model);
        var chest = name.endsWith("chest");
        var tier = name.substring(0, name.length() - (chest ? "chest" : "shulker_box").length());
        var folder = "sophisticatedstorage:entity/" + (chest ? "chest/" : "shulker_box/");
        model.elements = EntityIcons.build(chest ? "chest" : "shulker_box", model.textures);
        model.textures.put("skin", folder + (!chest ? "no_tint" : look.wood() != null ? look.wood() : "acacia"));
        if (look.main() != null) model.overlays.add(Map.entry(folder + "tintable_main", look.main()));
        if (look.accent() != null) model.overlays.add(Map.entry(folder + "tintable_accent", look.accent()));
        model.overlays.add(Map.entry(folder + (tier.isEmpty() ? chest ? "wood_" : "base_" : tier) + "tier", 0xFFFFFF));
        return chest ? "chest" : "shulker_box";
    }

    private Model framed(String name, Model fallback) throws IOException {
        var kind = name.replaceFirst("^framed_", "");
        var triangles = FramedShapes.build(kind);
        if (triangles != null) {
            var model = load("minecraft:block/block");
            model.triangles = triangles;
            model.textures.put("side", "framedblocks:block/framed_block");
            return model;
        }
        if (kind.endsWith("rail_slope")) {
            var model = load("minecraft:block/block");
            model.triangles = FramedShapes.build("slope");
            model.textures.put("side", "framedblocks:block/framed_block");
            var rail = new Model();
            rail.triangles = FramedShapes.rail();
            var track = kind.replaceFirst("^fancy_", "").replaceFirst("_slope$", "");
            rail.textures.put("side", "minecraft:block/" + (track.equals("rail") ? "rail"
                    : track.replaceFirst("_rail$", "") + "_rail"));
            model.parts.add(rail);
            return model;
        }
        if (kind.equals("ladder")) {
            var model = load("minecraft:item/generated");
            model.textures.put("layer0", "minecraft:block/ladder");
            return model;
        }
        if (kind.equals("lightning_rod") || kind.equals("hopper")) {
            var model = load("minecraft:block/" + kind);
            for (var key : List.of("texture", "particle", "top", "side", "inside")) {
                model.textures.put(key, "framedblocks:block/framed_block");
            }
            if (model.gui == null) model.gui = load("minecraft:block/block").gui;
            return model;
        }
        if (kind.endsWith("_rail")) {
            var model = load("minecraft:item/generated");
            var vanilla = kind.replaceFirst("^fancy_", "");
            model.textures.put("layer0", "minecraft:block/" + vanilla);
            return model;
        }
        if (kind.equals("banner")) {
            fallback.elements = EntityIcons.build("white_banner", fallback.textures);
            for (var key : List.of("cloth", "wood")) fallback.textures.put(key, "framedblocks:block/framed_block");
            var uv = JsonParser.parseString("[0,0,16,16]");
            for (var element : fallback.elements) {
                for (var face : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    face.getValue().getAsJsonObject().add("uv", uv.deepCopy());
                }
            }
            return fallback;
        }
        if (kind.equals("framing_saw_pattern") && texture(fallback, "layer0") == null) {
            var model = load("minecraft:item/generated");
            model.textures.put("layer0", "minecraft:item/paper");
            return model;
        }
        if (kind.equals("shelf")) return load("minecraft:block/oak_shelf_inventory");
        var parent = switch (kind) {
            case "slab", "stairs", "fence_inventory", "wall_inventory" -> kind;
            case "divided_stairs" -> "stairs";
            case "fence" -> "fence_inventory";
            case "wall" -> "wall_inventory";
            case "fence_gate" -> "template_fence_gate";
            case "trapdoor", "iron_trapdoor" -> "template_orientable_trapdoor_bottom";
            case "pressure_plate", "stone_pressure_plate", "gold_pressure_plate", "iron_pressure_plate",
                    "obsidian_pressure_plate" -> "pressure_plate_up";
            case "button", "stone_button", "large_button", "large_stone_button" -> "button_inventory";
            case "lantern", "soul_lantern", "copper_lantern" -> "template_lantern";
            default -> null;
        };
        if (parent == null) return fallback;
        var model = load("minecraft:block/" + parent);
        for (var key : List.of("bottom", "top", "side", "texture", "wall", "lantern")) {
            model.textures.put(key, "framedblocks:block/framed_block");
        }
        return model.elements == null ? fallback : model;
    }

    private static void inherit(Model model) {
        for (var part : model.parts) {
            if (part.tints == null) part.tints = model.tints;
            inherit(part);
        }
    }

    private static JsonObject parse(byte[] bytes) {
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void textures(Model model, JsonObject json) {
        if (!json.has("textures")) return;
        for (var e : json.getAsJsonObject("textures").entrySet()) {
            var value = e.getValue();
            var name = value.isJsonObject() ? string(value.getAsJsonObject(), "sprite", null) : value.getAsString();
            if (name != null) model.textures.putIfAbsent(e.getKey(), name);
        }
    }

    private JsonObject json(String id) throws IOException {
        var bytes = assets.read(space(id), "models/" + path(id) + ".json");
        return bytes == null ? null : parse(bytes);
    }

    private Model load(String id) throws IOException {
        return load(id, Look.PLAIN);
    }

    private Model load(String id, Look look) throws IOException {
        var model = new Model();
        if (look.wood() != null) model.wood = look.wood();
        read(model, json(id), 0);
        if (!model.tier.isEmpty()) {
            var bands = new Model();
            bands.textures.putAll(model.tier);
            read(bands, json("minecraft:block/cube_bottom_top"), 0);
            model.parts.add(bands);
        }
        paint(model, "tintable_accent", look.accent());
        paint(model, "tintable_main", look.main());
        return model;
    }

    private void paint(Model model, String key, Integer colour) throws IOException {
        var entry = model.paint.get(key);
        if (colour == null || entry == null || !entry.has("model")) return;
        var part = new Model();
        textures(part, entry);
        read(part, json(entry.get("model").getAsString()), 0);
        part.tints = new int[] { colour, colour };
        model.parts.add(part);
    }

    private void read(Model model, JsonObject json, int depth) throws IOException {
        if (json == null || depth > 16) return;

        textures(model, json);
        if (model.elements == null && json.has("elements")) model.elements = json.getAsJsonArray("elements");
        if (model.gui == null && json.has("display")) model.gui = json.getAsJsonObject("display").getAsJsonObject("gui");
        if (model.light == null && json.has("gui_light")) model.light = json.get("gui_light").getAsString();

        var loader = json.has("loader") ? json.get("loader").getAsString() : "";
        if (loader.endsWith(":separate_transforms")) {
            var views = json.has("perspectives") ? json.getAsJsonObject("perspectives") : null;
            var view = views != null && views.has("gui") ? views.getAsJsonObject("gui") : json.getAsJsonObject("base");
            read(model, view, depth + 1);
        } else if (loader.endsWith(":composite") && json.has("children")) {
            for (var child : json.getAsJsonObject("children").entrySet()) {
                var part = new Model();
                read(part, child.getValue().getAsJsonObject(), depth + 1);
                model.parts.add(part);
            }
        }

        if (loader.equals("sophisticatedstorage:simple_material") && json.has("base") && json.has("overlay")) {
            for (var key : List.of("base", "overlay")) {
                var part = new Model();
                read(part, json.getAsJsonObject(key), depth + 1);
                model.parts.add(part);
            }
        }
        if (loader.startsWith("sophisticatedstorage:") && loader.endsWith("barrel") && json.has("wood_overrides")) {
            var woods = json.getAsJsonObject("wood_overrides");
            var chosen = woods.getAsJsonObject(woods.has(model.wood) ? model.wood : "oak");
            if (chosen != null && chosen.has("base")) {
                textures(model, chosen.getAsJsonObject("base"));
                read(model, json("minecraft:block/cube_bottom_top"), depth + 1);
            }
        }

        if (loader.startsWith("sophisticatedstorage:") && loader.endsWith("barrel") && json.has("model_parts")) {
            var bands = json.getAsJsonObject("model_parts").getAsJsonObject("tier");
            if (bands != null && bands.has("textures")) {
                for (var e : bands.getAsJsonObject("textures").entrySet()) {
                    model.tier.putIfAbsent(e.getKey(), e.getValue().getAsString());
                }
            }
        }

        if (loader.startsWith("sophisticatedstorage:") && loader.endsWith("barrel") && json.has("model_parts")) {
            for (var key : List.of("tintable_main", "tintable_accent")) {
                var part = json.getAsJsonObject("model_parts").getAsJsonObject(key);
                if (part != null) model.paint.putIfAbsent(key, part);
            }
        }

        if (loader.endsWith(":backpack")) model.backpack = true;
        if (loader.equals("mekanism:transmitter")) model.groups = "NONE";

        var mesh = json.has("model") && string(json, "model", "").endsWith(".obj");
        if ((mesh || loader.endsWith(":obj") || loader.equals("mekanism:transmitter")) && model.obj == null && json.has("model")) {
            model.obj = json.get("model").getAsString();
            model.flipV = json.has("flip_v") && json.get("flip_v").getAsBoolean();
        }

        if (loader.endsWith(":fluid_container") && model.fluid == null && json.has("fluid")) {
            model.fluid = json.get("fluid").getAsString();
        }

        var next = json.has("parent") ? json.get("parent").getAsString()
                : !loader.isEmpty() && !loader.endsWith(":obj") && json.has("model") ? json.get("model").getAsString() : null;
        if (next == null) next = refinedStorage(loader, json);
        if (next != null) read(model, json(next), depth + 1);
    }

    private static String refinedStorage(String loader, JsonObject json) {
        return switch (loader) {
            case "refinedstorage:disk_drive" -> "refinedstorage:block/disk_drive/base";
            case "refinedstorage:portable_grid" -> "refinedstorage:block/portable_grid/inactive";
            case "refinedstorage:disk_interface" -> json.has("color")
                    ? "refinedstorage:block/disk_interface/base_" + json.get("color").getAsString() : null;
            case "refinedstorage:pattern" -> "refinedstorage:item/pattern/empty";
            default -> null;
        };
    }

    private static String space(String id) {
        var colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    private BufferedImage texture(Model model, String key) throws IOException {
        var value = model.textures.get(key);
        for (var depth = 0; value != null && value.startsWith("#") && depth < 16; depth++) {
            value = model.textures.get(value.substring(1));
        }
        if (value == null || value.startsWith("#")) return null;

        var bytes = assets.read(space(value), "textures/" + path(value) + ".png");
        if (bytes == null) return null;
        try (var stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) return null;
            var reader = readers.next();
            try {
                reader.setInput(stream);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                var limit = model.wholeTexture ? 1024 : 256;
                if (width > limit || height > (model.wholeTexture ? limit : 256 * 64)) return null;
                var image = reader.read(0);
                return model.wholeTexture ? image : image.getSubimage(0, 0, width, Math.min(width, height));
            } finally {
                reader.dispose();
            }
        }
    }

    private static int multiply(int colour, int tint, double shade) {
        var r = (int) ((colour >> 16 & 255) * (tint >> 16 & 255) / 255 * shade);
        var g = (int) ((colour >> 8 & 255) * (tint >> 8 & 255) / 255 * shade);
        var b = (int) ((colour & 255) * (tint & 255) / 255 * shade);
        return r << 16 | g << 8 | b;
    }

    static int alpha(int pixel) {
        return 255 - 2 * (pixel >>> 24);
    }

    private static int over(int behind, int front, int alpha) {
        var under = behind < 0 ? 0 : alpha(behind) * (255 - alpha) / 255;
        var total = alpha + under;
        var mixed = 0;
        for (var shift = 0; shift <= 16; shift += 8) {
            mixed |= ((front >> shift & 255) * alpha + (behind >> shift & 255) * under) / total << shift;
        }
        return (255 - total) / 2 << 24 | mixed;
    }

    private void flat(Model model, int[] pixels) throws IOException {
        for (var layer = 0; layer < 8 && model.textures.containsKey("layer" + layer); layer++) {
            var tint = model.tints != null && layer < model.tints.length ? model.tints[layer] : 0xFFFFFF;
            layer(texture(model, "layer" + layer), null, tint, pixels);
        }
    }

    private void patterns(Model model, String kind, Look look, int[] pixels, double[] depth) throws IOException {
        var shield = kind.equals("shield");
        if (!shield && !kind.equals("banner")) return;
        if (look.base() == null && look.patterns().isEmpty()) return;

        var key = shield ? "skin" : "cloth";
        var folder = shield ? ":entity/shield/" : ":entity/banner/";
        if (shield) {
            var board = new Model();
            board.textures.put(key, "minecraft:entity/shield/shield_base");
            board.elements = first(model.elements);
            board.tint = 0xFFFFFF;
            solid(model, board, pixels, depth);
        }

        var layers = new ArrayList<Look.Pattern>();
        var base = shield ? look.base() == null ? "white" : look.base() : string(model.special, "color", "white");
        layers.add(new Look.Pattern("minecraft:base", base));
        layers.addAll(look.patterns());
        for (var layer : layers) {
            var dye = EntityIcons.DYES.indexOf(layer.colour());
            if (dye < 0) continue;
            var part = new Model();
            part.textures.put(key, space(layer.asset()) + folder + path(layer.asset()));
            part.elements = first(model.elements);
            part.tint = EntityIcons.DYE_COLOURS[dye];
            solid(model, part, pixels, depth);
        }
    }

    private static JsonArray first(JsonArray elements) {
        var array = new JsonArray();
        array.add(elements.get(0));
        return array;
    }

    private void container(Model model, int[] pixels) throws IOException {
        var liquid = new Model();
        var space = space(model.fluid);
        var name = path(model.fluid);
        BufferedImage fluid = null;
        var known = CODE_FLUIDS.get(model.fluid);
        if (known != null) {
            liquid.textures.put("fluid", known.texture());
            fluid = texture(liquid, "fluid");
        }
        for (var guess : List.of(name + "_still", name, "fluid/" + name + "_still")) {
            if (fluid != null) break;
            liquid.textures.put("fluid", space + ":block/" + guess);
            fluid = texture(liquid, "fluid");
            if (fluid != null) break;
        }
        var tint = known != null ? known.tint() : model.fluid.equals("minecraft:water") ? 0x3F76E4 : 0xFFFFFF;

        layer(texture(model, "base"), null, 0xFFFFFF, pixels);
        layer(fluid, texture(model, "fluid"), tint, pixels);
        layer(texture(model, "cover"), null, 0xFFFFFF, pixels);
    }

    private static void layer(BufferedImage image, BufferedImage mask, int tint, int[] pixels) {
        if (image == null) return;
        for (var y = 0; y < SIZE; y++) {
            for (var x = 0; x < SIZE; x++) {
                if (mask != null && mask.getRGB(x * mask.getWidth() / SIZE, y * mask.getHeight() / SIZE) >>> 24 < 26) continue;
                var c = image.getRGB(x * image.getWidth() / SIZE, y * image.getHeight() / SIZE);
                if (c >>> 24 >= 26) {
                    pixels[y * SIZE + x] = over(pixels[y * SIZE + x], multiply(c, tint, 1), c >>> 24);
                }
            }
        }
    }

    private static double[] vector(JsonObject json, String key, double x, double y, double z) {
        if (json == null || !json.has(key)) return new double[] { x, y, z };
        var a = json.getAsJsonArray(key);
        return new double[] { a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble() };
    }

    private static void turn(double[] p, int axis, double degrees) {
        var angle = Math.toRadians(degrees);
        int a = (axis + 1) % 3, b = (axis + 2) % 3;
        double u = p[a], v = p[b];
        p[a] = u * Math.cos(angle) - v * Math.sin(angle);
        p[b] = u * Math.sin(angle) + v * Math.cos(angle);
    }

    private void solid(Model root, Model model, int[] pixels, double[] depth) throws IOException {
        for (var part : model.parts) solid(root, part, pixels, depth);
        if (model.obj != null) {
            mesh(root, model, pixels, depth);
            return;
        }
        if (model.triangles != null) {
            var image = texture(model, "side");
            if (image == null) return;
            var placed = new ArrayList<double[][]>();
            for (var triangle : model.triangles) {
                var points = new double[3][];
                for (var i = 0; i < 3; i++) {
                    points[i] = triangle.points()[i].clone();
                    place(root, points[i]);
                }
                placed.add(points);
            }
            if (model.wholeTexture) fit(placed);
            for (var n = 0; n < placed.size(); n++) {
                var triangle = model.triangles.get(n);
                var points = placed.get(n);
                draw(root, points, triangle.uv(), true, false, image, 0xFFFFFF, pixels, depth);
            }
            return;
        }
        if (model.elements == null) return;
        var count = 0;

        for (JsonElement entry : model.elements) {
            if (++count > 512) break;
            var element = entry.getAsJsonObject();
            var from = vector(element, "from", 0, 0, 0);
            var to = vector(element, "to", 16, 16, 16);

            for (var face : element.getAsJsonObject("faces").entrySet()) {
                var data = face.getValue().getAsJsonObject();
                var key = data.get("texture").getAsString();
                var image = texture(model, key.startsWith("#") ? key.substring(1) : key);
                if (image == null) continue;

                var corners = corners(face.getKey(), from, to);
                if (corners == null) continue;
                var uv = data.has("uv") ? numbers(data.getAsJsonArray("uv")) : defaultUv(face.getKey(), from, to);
                var shift = data.has("rotation") ? Math.floorMod(data.get("rotation").getAsInt() / 90, 4) : 0;

                for (var p : corners) {
                    if (element.has("rotation")) tilt(p, element.getAsJsonObject("rotation"));
                    place(root, p);
                }

                double[][] points = { { uv[0], uv[1] }, { uv[0], uv[3] }, { uv[2], uv[3] }, { uv[2], uv[1] } };
                var tint = model.tint != null ? model.tint : 0xFFFFFF;
                if (model.tints != null && data.has("tintindex")) {
                    var index = data.get("tintindex").getAsInt();
                    if (index >= 0 && index < model.tints.length) tint = model.tints[index];
                }
                draw(root, new double[][] { corners[0], corners[3], corners[1] },
                        new double[][] { points[shift], points[(shift + 3) % 4], points[(shift + 1) % 4] },
                        false, model.tint != null, image, tint, pixels, depth);
            }
        }
    }

    private static void fit(List<double[][]> triangles) {
        double[] low = { 1e9, 1e9 }, high = { -1e9, -1e9 };
        for (var triangle : triangles) {
            for (var p : triangle) {
                for (var i = 0; i < 2; i++) {
                    low[i] = Math.min(low[i], p[i]);
                    high[i] = Math.max(high[i], p[i]);
                }
            }
        }
        if (low[0] >= -8.5 && low[1] >= -8.5 && high[0] <= 8.5 && high[1] <= 8.5) return;
        var scale = Math.min(1, 16 / Math.max(high[0] - low[0], high[1] - low[1]));
        for (var triangle : triangles) {
            for (var p : triangle) {
                for (var i = 0; i < 2; i++) p[i] = (p[i] - (low[i] + high[i]) / 2) * scale;
            }
        }
    }

    private String text(String id) throws IOException {
        var bytes = assets.read(space(id), path(id));
        return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
    }

    private void mesh(Model root, Model model, int[] pixels, double[] depth) throws IOException {
        var source = text(model.obj);
        if (source == null) return;

        var vertices = new ArrayList<double[]>();
        var coords = new ArrayList<double[]>();
        var materials = new HashMap<String, String>();
        var images = new HashMap<String, BufferedImage>();
        BufferedImage image = null;
        var count = 0;

        var lines = source.split("\\R");
        for (var line : lines) {
            var word = line.trim().split("\\s+");
            if (word[0].equals("v")) {
                vertices.add(new double[] { Double.parseDouble(word[1]) * 16,
                        Double.parseDouble(word[2]) * 16, Double.parseDouble(word[3]) * 16 });
            } else if (word[0].equals("vt")) {
                var v = Double.parseDouble(word[2]);
                coords.add(new double[] { Double.parseDouble(word[1]) * 16, (model.flipV ? 1 - v : v) * 16 });
            }
        }

        int seenVertices = 0, seenCoords = 0;
        var group = "";
        for (var line : lines) {
            var word = line.trim().split("\\s+");
            switch (word[0]) {
                case "mtllib" -> {
                    var file = word[1].contains(":") ? word[1]
                            : model.obj.substring(0, model.obj.lastIndexOf('/') + 1) + word[1];
                    var library = text(file);
                    if (library == null) continue;
                    var material = "";
                    for (var entry : library.split("\\R")) {
                        var part = entry.trim().split("\\s+");
                        if (part[0].equals("newmtl") && part.length > 1) material = part[1];
                        if (part[0].equals("map_Kd") && part.length > 1) materials.put(material, part[1]);
                    }
                }
                case "usemtl" -> {
                    var value = word.length > 1 ? materials.get(word[1]) : null;
                    if (value == null) {
                        image = null;
                        continue;
                    }
                    if (!images.containsKey(value)) {
                        if (value.startsWith("#")) {
                            images.put(value, texture(model, value.substring(1)));
                        } else {
                            var direct = new Model();
                            direct.textures.put("mtl", value);
                            images.put(value, texture(direct, "mtl"));
                        }
                    }
                    image = images.get(value);
                }
                case "o", "g" -> group = word.length > 1 ? word[1] : "";
                case "v" -> seenVertices++;
                case "vt" -> seenCoords++;
                case "f" -> {
                    if (image == null || word.length < 4) continue;
                    if (model.groups != null && !group.endsWith(model.groups)) continue;
                    if (++count > 50000) return;
                    var points = new double[word.length - 1][];
                    var uv = new double[word.length - 1][];
                    for (var i = 1; i < word.length; i++) {
                        var index = word[i].split("/");
                        var vertex = Integer.parseInt(index[0]);
                        points[i - 1] = vertices.get(vertex < 0 ? seenVertices + vertex : vertex - 1).clone();
                        place(root, points[i - 1]);
                        uv[i - 1] = new double[] { 0, 0 };
                        if (index.length > 1 && !index[1].isEmpty()) {
                            var coord = Integer.parseInt(index[1]);
                            uv[i - 1] = coords.get(coord < 0 ? seenCoords + coord : coord - 1);
                        }
                    }
                    for (var i = 1; i + 1 < points.length; i++) {
                        draw(root, new double[][] { points[0], points[i + 1], points[i] },
                                new double[][] { uv[0], uv[i + 1], uv[i] }, true, false, image, 0xFFFFFF, pixels, depth);
                    }
                }
                default -> {}
            }
        }
    }

    private static void place(Model root, double[] p) {
        var rotation = vector(root.gui, "rotation", 0, 0, 0);
        var translation = vector(root.gui, "translation", 0, 0, 0);
        var scale = vector(root.gui, "scale", 1, 1, 1);
        for (var i = 0; i < 3; i++) p[i] = (p[i] - 8) * scale[i];
        for (var axis = 2; axis >= 0; axis--) turn(p, axis, rotation[axis]);
        for (var i = 0; i < 3; i++) p[i] += translation[i];
    }

    private static void draw(Model root, double[][] corners, double[][] uv, boolean triangle,
                             boolean overlay, BufferedImage image, int tint, int[] pixels, double[] depth) {
        double[] o = corners[0], s = corners[1], t = corners[2];
        double sx = s[0] - o[0], sy = o[1] - s[1], tx = t[0] - o[0], ty = o[1] - t[1];
        var area = sx * ty - sy * tx;
        if (area <= 1e-6) return;

        var shade = 1.0;
        if (!"front".equals(root.light)) {
            var nx = (t[1] - o[1]) * (s[2] - o[2]) - (t[2] - o[2]) * (s[1] - o[1]);
            var ny = (t[2] - o[2]) * (s[0] - o[0]) - (t[0] - o[0]) * (s[2] - o[2]);
            var nz = (t[0] - o[0]) * (s[1] - o[1]) - (t[1] - o[1]) * (s[0] - o[0]);
            var length = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (ny / length < 0.5) shade = nx < 0 ? 0.8 : 0.6;
        }

        for (var y = 0; y < SIZE; y++) {
            for (var x = 0; x < SIZE; x++) {
                double dx = (x + 0.5) * 16 / SIZE - 8 - o[0];
                double dy = (y + 0.5) * 16 / SIZE - 8 + o[1];
                var a = (dx * ty - dy * tx) / area;
                var b = (sx * dy - sy * dx) / area;
                if (a < -1e-9 || b < -1e-9 || (triangle ? a + b > 1 + 1e-9 : a > 1 + 1e-9 || b > 1 + 1e-9)) continue;

                var z = o[2] + a * (s[2] - o[2]) + b * (t[2] - o[2]);
                if (overlay ? z < depth[y * SIZE + x] - 1e-6 : z <= depth[y * SIZE + x]) continue;

                var u = uv[0][0] + a * (uv[1][0] - uv[0][0]) + b * (uv[2][0] - uv[0][0]);
                var v = uv[0][1] + a * (uv[1][1] - uv[0][1]) + b * (uv[2][1] - uv[0][1]);
                var c = image.getRGB(Math.clamp((int) (u * image.getWidth() / 16), 0, image.getWidth() - 1),
                        Math.clamp((int) (v * image.getHeight() / 16), 0, image.getHeight() - 1));
                if ((c >>> 24) < 26) continue;
                depth[y * SIZE + x] = z;
                pixels[y * SIZE + x] = over(pixels[y * SIZE + x], multiply(c, tint, shade), c >>> 24);
            }
        }
    }

    private static void tilt(double[] p, JsonObject json) {
        var origin = vector(json, "origin", 8, 8, 8);
        for (var i = 0; i < 3; i++) p[i] -= origin[i];
        if (json.has("axis")) {
            var axis = "xyz".indexOf(json.get("axis").getAsString());
            var angle = json.get("angle").getAsDouble();
            if (json.has("rescale") && json.get("rescale").getAsBoolean()) {
                for (var i = 0; i < 3; i++) {
                    if (i != axis) p[i] /= Math.cos(Math.toRadians(angle));
                }
            }
            turn(p, axis, angle);
        } else {
            for (var axis = 0; axis < 3; axis++) {
                var key = String.valueOf("xyz".charAt(axis));
                if (json.has(key)) turn(p, axis, json.get(key).getAsDouble());
            }
        }
        for (var i = 0; i < 3; i++) p[i] += origin[i];
    }

    private static double[] numbers(JsonArray a) {
        return new double[] { a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble() };
    }

    static double[][] corners(String face, double[] f, double[] t) {
        double x = f[0], y = f[1], z = f[2], X = t[0], Y = t[1], Z = t[2];
        return switch (face) {
            case "down" -> new double[][] { { x, y, Z }, { x, y, z }, { X, y, z }, { X, y, Z } };
            case "up" -> new double[][] { { x, Y, z }, { x, Y, Z }, { X, Y, Z }, { X, Y, z } };
            case "north" -> new double[][] { { X, Y, z }, { X, y, z }, { x, y, z }, { x, Y, z } };
            case "south" -> new double[][] { { x, Y, Z }, { x, y, Z }, { X, y, Z }, { X, Y, Z } };
            case "west" -> new double[][] { { x, Y, z }, { x, y, z }, { x, y, Z }, { x, Y, Z } };
            case "east" -> new double[][] { { X, Y, Z }, { X, y, Z }, { X, y, z }, { X, Y, z } };
            default -> null;
        };
    }

    private static double[] defaultUv(String face, double[] f, double[] t) {
        return switch (face) {
            case "down" -> new double[] { f[0], 16 - t[2], t[0], 16 - f[2] };
            case "up" -> new double[] { f[0], f[2], t[0], t[2] };
            case "north" -> new double[] { 16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1] };
            case "south" -> new double[] { f[0], 16 - t[1], t[0], 16 - f[1] };
            case "west" -> new double[] { f[2], 16 - t[1], t[2], 16 - f[1] };
            default -> new double[] { 16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1] };
        };
    }
}
