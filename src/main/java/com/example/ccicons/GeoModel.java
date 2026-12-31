package com.example.ccicons;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class GeoModel {
    private static final int MAX_CUBES = 1024;
    private static final String[] FACES = { "up", "down", "north", "south", "west", "east" };

    static List<FramedShapes.Triangle> build(JsonObject file) {
        var geometry = file.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        var description = geometry.getAsJsonObject("description");
        var width = description.get("texture_width").getAsDouble();
        var height = description.get("texture_height").getAsDouble();

        var bones = new HashMap<String, JsonObject>();
        for (var bone : geometry.getAsJsonArray("bones")) {
            bones.put(bone.getAsJsonObject().get("name").getAsString(), bone.getAsJsonObject());
        }

        var out = new ArrayList<FramedShapes.Triangle>();
        var count = 0;
        for (var entry : geometry.getAsJsonArray("bones")) {
            var bone = entry.getAsJsonObject();
            if (!bone.has("cubes")) continue;
            for (var item : bone.getAsJsonArray("cubes")) {
                if (++count > MAX_CUBES) return out;
                cube(item.getAsJsonObject(), bone, bones, width, height, out);
            }
        }
        return out;
    }

    private static double[] vector(JsonObject json, String key) {
        if (!json.has(key)) return new double[3];
        var a = json.getAsJsonArray(key);
        return new double[] { a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble() };
    }

    private static void rotate(double[] p, JsonObject json) {
        if (!json.has("rotation")) return;
        var angle = vector(json, "rotation");
        var pivot = vector(json, "pivot");
        pivot = new double[] { 8 - pivot[0], pivot[1], 8 + pivot[2] };
        angle = new double[] { -angle[0], -angle[1], angle[2] };
        for (var i = 0; i < 3; i++) p[i] -= pivot[i];
        for (var axis = 0; axis < 3; axis++) {
            var radians = Math.toRadians(angle[axis]);
            int a = (axis + 1) % 3, b = (axis + 2) % 3;
            double u = p[a], v = p[b];
            p[a] = u * Math.cos(radians) - v * Math.sin(radians);
            p[b] = u * Math.sin(radians) + v * Math.cos(radians);
        }
        for (var i = 0; i < 3; i++) p[i] += pivot[i];
    }

    private static void cube(JsonObject cube, JsonObject bone, Map<String, JsonObject> bones,
                             double width, double height, List<FramedShapes.Triangle> out) {
        var origin = vector(cube, "origin");
        var size = vector(cube, "size");
        var grow = cube.has("inflate") ? cube.get("inflate").getAsDouble() : 0;
        var from = new double[] { 8 - origin[0] - size[0] - grow, origin[1] - grow, 8 + origin[2] - grow };
        var to = new double[] { 8 - origin[0] + grow, origin[1] + size[1] + grow, 8 + origin[2] + size[2] + grow };

        for (var face : FACES) {
            var uv = uv(cube, face, size);
            if (uv == null) continue;
            var corners = IconRenderer.corners(face, from, to);
            for (var p : corners) {
                rotate(p, cube);
                var parent = bone;
                for (var depth = 0; parent != null && depth < 32; depth++) {
                    rotate(p, parent);
                    parent = parent.has("parent") ? bones.get(parent.get("parent").getAsString()) : null;
                }
            }
            double u = uv[0] * 16 / width, v = uv[1] * 16 / height, U = uv[2] * 16 / width, V = uv[3] * 16 / height;
            double[][] points = { { u, v }, { u, V }, { U, V }, { U, v } };
            for (var half : new int[][] { { 0, 3, 1 }, { 2, 1, 3 } }) {
                out.add(new FramedShapes.Triangle(
                        new double[][] { corners[half[0]], corners[half[1]], corners[half[2]] },
                        new double[][] { points[half[0]], points[half[1]], points[half[2]] }));
            }
        }
    }

    private static double[] uv(JsonObject cube, String face, double[] size) {
        var uv = cube.get("uv");
        if (uv == null) return null;
        if (uv instanceof JsonArray box) {
            double u = box.get(0).getAsDouble(), v = box.get(1).getAsDouble();
            double w = Math.floor(size[0]), h = Math.floor(size[1]), d = Math.floor(size[2]);
            return switch (face) {
                case "up" -> new double[] { u + d, v, u + d + w, v + d };
                case "down" -> new double[] { u + d + w, v + d, u + d + 2 * w, v };
                case "west" -> new double[] { u, v + d, u + d, v + d + h };
                case "north" -> new double[] { u + d, v + d, u + d + w, v + d + h };
                case "east" -> new double[] { u + d + w, v + d, u + 2 * d + w, v + d + h };
                default -> new double[] { u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h };
            };
        }
        var key = face.equals("east") ? "west" : face.equals("west") ? "east" : face;
        var data = uv.getAsJsonObject().getAsJsonObject(key);
        if (data == null) return null;
        var at = data.getAsJsonArray("uv");
        var span = data.getAsJsonArray("uv_size");
        if (span == null) return null;
        double u = at.get(0).getAsDouble(), v = at.get(1).getAsDouble();
        return new double[] { u, v, u + span.get(0).getAsDouble(), v + span.get(1).getAsDouble() };
    }
}
