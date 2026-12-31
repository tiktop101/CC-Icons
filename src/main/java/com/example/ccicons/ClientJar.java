package com.example.ccicons;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;

public class ClientJar {
    private static final Logger LOG = LoggerFactory.getLogger(ClientJar.class);
    private static final String MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    private static final String VERSION = "26.1.2";
    private static final int MAX_BYTES = 64 << 20;

    private final Path file;
    private volatile boolean downloading;

    public ClientJar(Path file) {
        this.file = file;
    }

    public Path file() {
        return file;
    }

    public boolean downloading() {
        return downloading;
    }

    public void fetch() {
        if (Files.isRegularFile(file)) return;
        downloading = true;
        var thread = new Thread(this::download, "ccicons-download");
        thread.setDaemon(true);
        thread.start();
    }

    private void download() {
        try {
            var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
            String versionUrl = null;
            for (var entry : json(get(client, MANIFEST)).getAsJsonArray("versions")) {
                var version = entry.getAsJsonObject();
                if (version.get("id").getAsString().equals(VERSION)) versionUrl = version.get("url").getAsString();
            }
            if (versionUrl == null) throw new IOException("version not listed");

            var info = json(get(client, versionUrl)).getAsJsonObject("downloads").getAsJsonObject("client");
            var bytes = get(client, info.get("url").getAsString());
            var hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes));
            if (!hash.equals(info.get("sha1").getAsString())) throw new IOException("checksum mismatch");

            Files.createDirectories(file.getParent());
            var part = file.resolveSibling("client-26.1.2.jar.part");
            Files.write(part, bytes);
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
            LOG.info("Downloaded Minecraft {} textures", VERSION);
        } catch (IOException | NoSuchAlgorithmException | RuntimeException e) {
            LOG.warn("Cannot download the client jar, copy it to {} by hand", file, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            downloading = false;
        }
    }

    private static byte[] get(HttpClient client, String url) throws IOException, InterruptedException {
        var uri = URI.create(url);
        if (!"https".equals(uri.getScheme()) || uri.getHost() == null || !uri.getHost().endsWith(".mojang.com")) {
            throw new IOException("untrusted address " + url);
        }
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofMinutes(5)).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (var in = response.body()) {
            if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
            var bytes = in.readNBytes(MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) throw new IOException("file too large");
            return bytes;
        }
    }

    private static JsonObject json(byte[] bytes) {
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
