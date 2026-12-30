package com.example.ccicons;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipFile;

public class IconLoader {
    public record Image(int width, int height, int[] pixels) {}

    private static final Logger LOG = LoggerFactory.getLogger(IconLoader.class);
    private static final int MAX_BYTES = 1 << 23;
    private static final int MAX_CACHED = 4096;

    private final Map<String, Optional<Image>> cache = new ConcurrentHashMap<>();
    private final IconRenderer renderer = new IconRenderer(this::read);
    private final ClientJar clientJar;

    public IconLoader(ClientJar clientJar) {
        this.clientJar = clientJar;
    }

    public boolean downloading() {
        return clientJar.downloading();
    }

    public Optional<Image> get(ResourceLocation item, String label, Look look) {
        var full = new Look(look.colour(), look.base(), look.patterns(), headSkin(item, label));
        if (cache.size() >= MAX_CACHED) cache.clear();
        return cache.computeIfAbsent(item + " " + full, key -> load(item, full));
    }

    private String headSkin(ResourceLocation item, String label) {
        if (label == null || !item.toString().equals("minecraft:player_head")) return null;
        var name = label.toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9_]{1,32}")) return null;

        var path = "models/entity/" + name;
        try {
            return read("createthrusters", "textures/" + path + ".png") == null ? null : "createthrusters:" + path;
        } catch (IOException e) {
            LOG.warn("Cannot read head skin {}", name, e);
            return null;
        }
    }

    private Optional<Image> load(ResourceLocation item, Look look) {
        try {
            var type = BuiltInRegistries.ITEM.get(item);
            var pixels = renderer.render(item.getNamespace(), item.getPath(),
                    layer -> type instanceof SpawnEggItem egg ? egg.getColor(layer) & 0xFFFFFF : -1, look);
            return Optional.ofNullable(pixels).map(p -> new Image(IconRenderer.SIZE, IconRenderer.SIZE, p));
        } catch (IOException | RuntimeException e) {
            LOG.warn("Cannot draw icon for {}", item, e);
            return Optional.empty();
        }
    }

    private byte[] read(String namespace, String path) throws IOException {
        var full = "assets/" + namespace + "/" + path;
        for (var part : full.split("/")) {
            if (part.equals("..")) return null;
        }

        var mod = ModList.get().getModFileById(namespace);
        if (mod != null) {
            var file = mod.getFile().findResource(full.split("/"));
            if (Files.isRegularFile(file)) {
                try (var in = Files.newInputStream(file)) {
                    return limited(in);
                }
            }
        }

        try (var in = ResourceLocation.class.getResourceAsStream("/" + full)) {
            if (in != null) return limited(in);
        }

        var jar = clientJar.file();
        if (!Files.isRegularFile(jar)) return null;
        try (var zip = new ZipFile(jar.toFile())) {
            var entry = zip.getEntry(full);
            if (entry == null) return null;
            try (var in = zip.getInputStream(entry)) {
                return limited(in);
            }
        }
    }

    private static byte[] limited(InputStream in) throws IOException {
        var bytes = in.readNBytes(MAX_BYTES + 1);
        return bytes.length > MAX_BYTES ? null : bytes;
    }
}
