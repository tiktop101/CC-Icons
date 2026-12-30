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
import java.util.function.IntUnaryOperator;
import java.util.regex.Pattern;

public class IconRenderer {
    public interface Assets {
        byte[] read(String namespace, String path) throws IOException;
    }

    public static final int SIZE = 32;

    private static final class Model {
        final Map<String, String> textures = new HashMap<>();
        JsonArray elements;
        JsonObject gui;
        String light;
        boolean builtin;
        String obj;
        boolean flipV;
        String fluid;
        Integer tint;
        String groups;
        int[] tints;
        boolean backpack;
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
        var tints = "hydrogen=FFFFFF oxygen=6CE2FF chlorine=CFE800 sulfur_dioxide=A99D90 sulfur_trioxide=CE6C6C "
                + "sulfuric_acid=82802B hydrogen_chloride=A8F1E9 hydrofluoric_acid=C6C7BD uranium_oxide=E1F573 "
                + "uranium_hexafluoride=809960 ethene=EACCF9 sodium=E9FEF4 superheated_sodium=D19469 "
                + "brine=FEEF9C lithium=EBA400 nutritional_paste=EB6CA3";
        var generators = "bioethanol=CEEB3D deuterium=FF3232 fusion_fuel=7E007D tritium=64FF70";
        for (var mod : List.of(Map.entry("mekanism", tints), Map.entry("mekanismgenerators", generators))) {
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
                + "xp_juice liquid_sunshine cloud_seed cloud_seed_concentrated").split(" ")) {
            fluids.put("enderio:" + fluid, new Fluid("enderio:block/fluid_" + fluid + "_still", 0xFFFFFF));
        }
        for (var fluid : ("latex meat sewage essence sludge pink_slime biofuel ether_gas raw_ore_meat "
                + "fermented_ore_meat").split(" ")) {
            // fermented ore meat borrows the ether gas texture
            var texture = fluid.equals("fermented_ore_meat") ? "ether_gas" : fluid;
            fluids.put("industrialforegoing:" + fluid,
                    new Fluid("industrialforegoing:block/fluids/" + texture + "_still", 0xFFFFFF));
        }
        return Map.copyOf(fluids);
    }

    private Fluid fluidTexture(String id) throws IOException {
        var bytes = assets.read(space(id), "mantle/fluid_texture/" + path(id) + ".json");
        if (bytes == null) return CODE_FLUIDS.get(id);
        var json = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
        if (!json.has("still")) return null;
        var tint = json.has("color") ? (int) Long.parseLong(json.get("color").getAsString(), 16) & 0xFFFFFF : 0xFFFFFF;
        return new Fluid(json.get("still").getAsString(), tint);
    }

    // Ender IO tints its coloured glass with the dye's map colour, set in its own code
    private static final Pattern ENDERIO_GLASS = Pattern.compile("(?:clear_glass|fused_quartz)(?:_[a-z]+)??_"
            + "(white|orange|magenta|light_blue|yellow|lime|pink|gray|light_gray|cyan|purple|blue|brown|green|red|black)");

    private static final Map<String, Integer> MAP_COLOURS = Map.ofEntries(
            Map.entry("white", 0xFFFFFF), Map.entry("orange", 0xD87F33), Map.entry("magenta", 0xB24CD8),
            Map.entry("light_blue", 0x6699D8), Map.entry("yellow", 0xE5E533), Map.entry("lime", 0x7FCC19),
            Map.entry("pink", 0xF27FA5), Map.entry("gray", 0x4C4C4C), Map.entry("light_gray", 0x999999),
            Map.entry("cyan", 0x4C7F99), Map.entry("purple", 0x7F3FB2), Map.entry("blue", 0x334CB2),
            Map.entry("brown", 0x664C33), Map.entry("green", 0x667F33), Map.entry("red", 0x993333),
            Map.entry("black", 0x191919));

    // chests from these mods are vanilla-shaped, with textures picked in the mod's own code
    private static String chestSkin(String namespace, String name) {
        if (!name.endsWith("_chest")) return null;
        var kind = name.substring(0, name.length() - 6);
        switch (namespace) {
            case "ironchest":
                return "ironchest:model/" + name;
            case "quark": {
                var trapped = kind.endsWith("_trapped") || kind.startsWith("trapped_") || kind.contains("_trapped_");
                kind = kind.replace("_trapped", "").replace("trapped_", "");
                var lootr = kind.startsWith("lootr_");
                if (lootr) kind = kind.substring(6);
                return "quark:quark_variant_chests/" + kind + "/" + (lootr ? "lootr_" : "") + (trapped ? "trap" : "normal");
            }
            case "twilightforest": {
                if (kind.equals("dark")) kind = "darkwood";
                if (kind.equals("twilight_oak")) kind = "twilight";
                if (kind.equals("sorting")) kind = "sort";
                if (kind.equals("transformation")) kind = "trans";
                return "twilightforest:model/chest/" + kind + "/" + kind;
            }
            default:
                return null;
        }
    }

    // Sophisticated Backpacks assembles the item from part models in its own code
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

    // the colours AE2 gives its paint balls in code; lumen ones are paler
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
        return render(namespace, name, layer -> -1);
    }

    public int[] render(String namespace, String name, IntUnaryOperator colours) throws IOException {
        return render(namespace, name, colours, Look.PLAIN);
    }

    public int[] render(String namespace, String name, IntUnaryOperator colours, Look look) throws IOException {
        var model = load(variant(namespace + ":item/" + name));
        for (var id : CODE_PARTS.getOrDefault(namespace + ":" + name, List.of())) model.parts.add(load(id));
        if (model.backpack) backpack(model);
        var glass = ENDERIO_GLASS.matcher(name);
        if (namespace.equals("enderio") && glass.matches()) model.tints = new int[] { MAP_COLOURS.get(glass.group(1)) };
        // a creative portable grid never runs out of power, so its screen is on
        if (namespace.equals("refinedstorage") && name.equals("creative_portable_grid")) {
            model.textures.put("texture1", "refinedstorage:block/portable_grid_2");
        }
        if (namespace.equals("ae2")) {
            var paint = paintColour(name);
            if (paint >= 0) colours = layer -> paint;
            // the memory card is assembled by AE2's own code
            if (name.equals("memory_card")) {
                model.textures.put("layer0", "ae2:item/memory_card_pins");
                model.textures.put("layer1", "ae2:item/memory_card_base");
            }
        }
        // Supplementaries draws these in its own code, so use the pieces it draws them from
        if (namespace.equals("supplementaries")) {
            if (name.equals("altimeter")) model.textures.put("layer0", "supplementaries:item/altimeter/altimeter");
            if (name.equals("confetti_popper")) model.textures.put("layer0", "supplementaries:item/confetti_popper");
            if (name.equals("lunch_basket") || name.equals("blackboard") || name.equals("spring_launcher_head")) {
                model.parts.add(load(name.equals("blackboard") ? "supplementaries:block/blackboard_frame"
                        : "supplementaries:block/" + name));
            }
        }
        var pixels = new int[SIZE * SIZE];
        Arrays.fill(pixels, -1);
        if (model.builtin) {
            if (namespace.equals("minecraft")) model.elements = EntityIcons.build(name, model.textures);
            if (look.skin() != null) model.textures.put("skin", look.skin());
            var chest = chestSkin(namespace, name);
            if (chest != null) {
                model.elements = EntityIcons.build("chest", model.textures);
                model.textures.put("skin", chest);
            }
            if (namespace.equals("supplementaries") && name.startsWith("flag_")) flag(model, name.substring(5));
            if (model.elements == null && model.parts.isEmpty() && model.textures.containsKey("particle")) {
                model.textures.put("layer0", model.textures.get("particle"));
            }
        }
        if (model.fluid != null) {
            container(model, pixels);
        } else if (model.textures.containsKey("layer0")) {
            flat(model, name, colours, look.colour(), pixels);
        } else {
            var depth = new double[SIZE * SIZE];
            Arrays.fill(depth, -Double.MAX_VALUE);
            solid(model, model, name, pixels, depth);
            if (model.builtin && model.elements != null && namespace.equals("minecraft")) {
                patterns(model, name, look, pixels, depth);
            }
        }
        return Arrays.stream(pixels).anyMatch(p -> p >= 0) ? pixels : null;
    }

    private JsonObject json(String id) throws IOException {
        var bytes = assets.read(space(id), "models/" + path(id) + ".json");
        return bytes == null ? null : JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private String variant(String id) throws IOException {
        var json = json(id);
        if (json == null || !json.has("overrides")) return id;

        var chosen = id;
        for (var entry : json.getAsJsonArray("overrides")) {
            var override = entry.getAsJsonObject();
            var matches = override.getAsJsonObject("predicate").entrySet().stream()
                    .allMatch(e -> e.getValue().getAsDouble() <= 0);
            if (matches) chosen = override.get("model").getAsString();
        }
        return chosen;
    }

    private Model load(String id) throws IOException {
        var model = new Model();
        read(model, json(id), id, 0);
        return model;
    }

    private void read(Model model, JsonObject json, String id, int depth) throws IOException {
        if (id != null && path(id).equals("builtin/entity")) model.builtin = true;
        if (json == null || depth > 16) return;

        if (json.has("textures")) {
            for (var e : json.getAsJsonObject("textures").entrySet()) {
                model.textures.putIfAbsent(e.getKey(), e.getValue().getAsString());
            }
        }
        if (model.elements == null && json.has("elements")) model.elements = json.getAsJsonArray("elements");
        if (model.gui == null && json.has("display")) model.gui = json.getAsJsonObject("display").getAsJsonObject("gui");
        if (model.light == null && json.has("gui_light")) model.light = json.get("gui_light").getAsString();

        if (json.has("porting_lib:loader") && !json.has("loader")) json.add("loader", json.get("porting_lib:loader"));
        var loader = json.has("loader") ? json.get("loader").getAsString() : "";
        if (loader.endsWith(":separate_transforms")) {
            var views = json.has("perspectives") ? json.getAsJsonObject("perspectives") : null;
            var view = views != null && views.has("gui") ? views.getAsJsonObject("gui") : json.getAsJsonObject("base");
            read(model, view, null, depth + 1);
        } else if (loader.endsWith(":composite") && json.has("children")) {
            for (var child : json.getAsJsonObject("children").entrySet()) {
                var part = new Model();
                read(part, child.getValue().getAsJsonObject(), null, depth + 1);
                model.parts.add(part);
            }
        }

        if (loader.endsWith(":backpack")) model.backpack = true;
        // a transmitter item with nothing connected shows only the closed (NONE) faces of its mesh
        if (loader.equals("mekanism:transmitter")) model.groups = "NONE";

        if ((loader.endsWith(":obj") || loader.equals("mekanism:transmitter")) && model.obj == null && json.has("model")) {
            model.obj = json.get("model").getAsString();
            model.flipV = json.has("flip_v") && json.get("flip_v").getAsBoolean();
        }

        if (loader.endsWith(":fluid_container") && model.fluid == null && json.has("fluid")) {
            model.fluid = json.get("fluid").getAsString();
        }

        var next = json.has("parent") ? json.get("parent").getAsString()
                : !loader.isEmpty() && !loader.endsWith(":obj") && json.has("model") ? json.get("model").getAsString() : null;
        if (next == null) next = refinedStorage(loader);
        if (next != null) read(model, json(next), next, depth + 1);
    }

    // Refined Storage picks these base models in its own code, with no disks in the item
    private static String refinedStorage(String loader) {
        return switch (loader) {
            case "refinedstorage:disk_drive" -> "refinedstorage:block/disk_drive_base";
            case "refinedstorage:portable_grid" -> "refinedstorage:block/portable_grid_disconnected";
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
                if (width > 256 || height > 256 * 64) return null;
                var image = reader.read(0);
                return image.getSubimage(0, 0, width, Math.min(width, height));
            } finally {
                reader.dispose();
            }
        }
    }

    private static int tint(String name) {
        if (name.endsWith("_banner")) {
            var dye = EntityIcons.DYES.indexOf(name.substring(0, name.length() - 7));
            return dye < 0 ? 0xFFFFFF : EntityIcons.DYE_COLOURS[dye];
        }
        if (name.endsWith("potion") || name.equals("tipped_arrow")) return 0x385DC6;
        if (name.startsWith("leather_")) return 0xA06540;
        if (name.equals("spruce_leaves")) return 0x619961;
        if (name.equals("birch_leaves")) return 0x80A755;
        if (name.equals("mangrove_leaves")) return 0x92C648;
        if (name.equals("lily_pad")) return 0x208030;
        if (name.endsWith("_leaves") || name.equals("vine")) return 0x48B518;
        if (name.contains("grass") || name.contains("fern") || name.equals("sugar_cane")) return 0x7CBD6B;
        return 0xFFFFFF;
    }

    // cherry and azalea leaves are already coloured, so only the grey vanilla textures are listed
    private static final List<String> TINTED_LEAVES = List.of("oak", "spruce", "birch", "jungle", "acacia",
                    "dark_oak", "mangrove").stream()
            .flatMap(wood -> java.util.stream.Stream.of("minecraft:block/" + wood + "_leaves", "block/" + wood + "_leaves"))
            .toList();

    // mods that reuse vanilla leaf textures need the leaf colour, whatever the item is called
    private static int faceTint(Model model, String key, String name) {
        var colour = tint(name);
        if (colour != 0xFFFFFF) return colour;

        var value = key;
        for (var depth = 0; value.startsWith("#") && depth < 16; depth++) {
            var next = model.textures.get(value.substring(1));
            if (next == null) return colour;
            value = next;
        }
        return TINTED_LEAVES.contains(value) ? tint(value.substring(value.lastIndexOf('/') + 1)) : colour;
    }

    private static int multiply(int colour, int tint, double shade) {
        var r = (int) ((colour >> 16 & 255) * (tint >> 16 & 255) / 255 * shade);
        var g = (int) ((colour >> 8 & 255) * (tint >> 8 & 255) / 255 * shade);
        var b = (int) ((colour & 255) * (tint & 255) / 255 * shade);
        return r << 16 | g << 8 | b;
    }

    private static int blend(int behind, int front, int alpha) {
        var mixed = 0;
        for (var shift = 0; shift <= 16; shift += 8) {
            mixed |= ((front >> shift & 255) * alpha + (behind >> shift & 255) * (255 - alpha)) / 255 << shift;
        }
        return mixed;
    }

    private void flat(Model model, String name, IntUnaryOperator colours, Integer dye, int[] pixels) throws IOException {
        for (var layer = 0; layer < 8 && model.textures.containsKey("layer" + layer); layer++) {
            var image = texture(model, "layer" + layer);
            if (image == null) continue;
            var given = colours.applyAsInt(layer);
            var dyed = name.equals("wolf_armor") || name.equals("firework_star") ? 1 : 0;
            if (name.equals("wolf_armor") && layer == 1 && dye == null) continue;
            if (name.equals("firework_star") && layer == 1) given = 0x8A8A8A;
            if (dye != null && layer == dyed) given = dye;
            var tint = given >= 0 ? given : layer == 0 ? tint(name) : 0xFFFFFF;
            for (var y = 0; y < SIZE; y++) {
                for (var x = 0; x < SIZE; x++) {
                    var c = image.getRGB(x * image.getWidth() / SIZE, y * image.getHeight() / SIZE);
                    if ((c >>> 24) >= 26) pixels[y * SIZE + x] = multiply(c, tint, 1);
                }
            }
        }
    }

    private void patterns(Model model, String name, Look look, int[] pixels, double[] depth) throws IOException {
        var shield = name.equals("shield");
        if (!shield && !name.endsWith("_banner")) return;
        if (look.base() == null && look.patterns().isEmpty()) return;

        var key = shield ? "skin" : "cloth";
        var folder = shield ? ":entity/shield/" : ":entity/banner/";
        if (shield) {
            var board = new Model();
            board.textures.put(key, "minecraft:entity/shield_base");
            board.elements = first(model.elements);
            board.tint = 0xFFFFFF;
            solid(model, board, name, pixels, depth);
        }

        var layers = new ArrayList<Look.Pattern>();
        var base = shield ? look.base() == null ? "white" : look.base() : name.substring(0, name.length() - 7);
        layers.add(new Look.Pattern("minecraft:base", base));
        layers.addAll(look.patterns());
        for (var layer : layers) {
            var dye = EntityIcons.DYES.indexOf(layer.colour());
            if (dye < 0) continue;
            var part = new Model();
            part.textures.put(key, space(layer.asset()) + folder + path(layer.asset()));
            part.elements = first(model.elements);
            part.tint = EntityIcons.DYE_COLOURS[dye];
            solid(model, part, name, pixels, depth);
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
        var known = fluidTexture(model.fluid);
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
                if (c >>> 24 >= 26) pixels[y * SIZE + x] = multiply(c, tint, 1);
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

    private void solid(Model root, Model model, String name, int[] pixels, double[] depth) throws IOException {
        for (var part : model.parts) solid(root, part, name, pixels, depth);
        if (model.obj != null) {
            mesh(root, model, name, pixels, depth);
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
                var tint = model.tint != null ? model.tint : data.has("tintindex") ? faceTint(model, key, name) : 0xFFFFFF;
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

    private String text(String id) throws IOException {
        var bytes = assets.read(space(id), path(id));
        return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
    }

    private void mesh(Model root, Model model, String name, int[] pixels, double[] depth) throws IOException {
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
                var c = image.getRGB(Math.max(0, Math.min((int) (u * image.getWidth() / 16), image.getWidth() - 1)),
                        Math.max(0, Math.min((int) (v * image.getHeight() / 16), image.getHeight() - 1)));
                if ((c >>> 24) < 26) continue;
                depth[y * SIZE + x] = z;
                var behind = pixels[y * SIZE + x];
                var colour = multiply(c, tint, shade);
                pixels[y * SIZE + x] = behind < 0 ? colour : blend(behind, colour, c >>> 24);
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

    private static double[][] corners(String face, double[] f, double[] t) {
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
