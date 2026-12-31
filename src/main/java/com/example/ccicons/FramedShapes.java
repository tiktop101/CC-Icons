package com.example.ccicons;

import java.util.ArrayList;
import java.util.List;

final class FramedShapes {
    record Triangle(double[][] points, double[][] uv) {}

    static List<Triangle> build(String kind) {
        var solids = solids(kind);
        if (solids == null) solids = variant(kind);
        if (solids == null) return null;
        var out = new ArrayList<Triangle>();
        for (var solid : solids) hull(solid, out);
        return out;
    }

    private static List<double[][]> solids(String kind) {
        return switch (kind) {
            case "tank" -> of(box(0, 0, 0, 16, 16, 16));
            case "slope" -> of(side(0, 16, 0, 0, 16, 0, 16, 16));
            case "half_slope" -> of(side(8, 16, 0, 0, 16, 0, 16, 16));
            case "slope_slab" -> of(side(0, 16, 0, 0, 16, 0, 16, 8));
            case "elevated_slope_slab", "stacked_slope_slab" -> of(side(0, 16, 0, 0, 16, 0, 16, 16, 0, 8));
            case "slope_panel" -> of(side(0, 16, 8, 0, 16, 0, 16, 16));
            case "extended_slope_panel", "stacked_slope_panel" -> of(side(0, 16, 0, 0, 16, 0, 16, 16, 8, 16));
            case "slope_edge" -> of(side(0, 16, 8, 0, 16, 0, 16, 8));
            case "elevated_slope_edge", "stacked_slope_edge" -> of(side(0, 16, 0, 0, 16, 0, 16, 16, 8, 16, 0, 8));
            case "slope_edge_slab" -> of(side(0, 16, 4, 0, 16, 0, 16, 8, 12, 8));
            case "slope_edge_panel" -> of(side(0, 16, 8, 0, 16, 0, 16, 16, 12, 16));
            case "corner_slope" -> of(pyramid(16, 16, 16));
            case "inner_corner_slope" -> of(side(0, 16, 0, 0, 16, 0, 16, 16),
                    new double[][] { { 0, 0, 0 }, { 16, 0, 0 }, { 0, 0, 16 }, { 16, 0, 16 }, { 0, 16, 0 }, { 0, 16, 16 } });
            case "corner_slope_edge" -> of(new double[][] { { 8, 0, 8 }, { 16, 0, 8 }, { 8, 0, 16 }, { 16, 0, 16 },
                    { 16, 8, 16 } });
            case "threeway_corner_slope_edge" ->
                    of(new double[][] { { 8, 0, 16 }, { 16, 0, 8 }, { 16, 0, 16 }, { 16, 8, 16 } });
            case "inner_corner_slope_edge", "inner_threeway_corner_slope_edge" -> of(
                    side(0, 16, 8, 0, 16, 0, 16, 8),
                    new double[][] { { 8, 0, 0 }, { 16, 0, 0 }, { 8, 0, 16 }, { 16, 0, 16 }, { 16, 8, 0 }, { 16, 8, 16 } });
            case "flat_slope_slab_corner" -> of(pyramid(16, 8, 16));
            case "flat_inner_slope_slab_corner" -> of(side(0, 16, 0, 0, 16, 0, 16, 8),
                    new double[][] { { 0, 0, 0 }, { 16, 0, 0 }, { 0, 0, 16 }, { 16, 0, 16 }, { 16, 8, 0 }, { 16, 8, 16 } });
            case "flat_slope_panel_corner" -> of(new double[][] { { 0, 0, 16 }, { 16, 0, 16 }, { 0, 16, 16 },
                    { 16, 16, 16 }, { 16, 16, 8 } });
            case "flat_inner_slope_panel_corner" -> of(
                    new double[][] { { 0, 0, 16 }, { 16, 0, 16 }, { 0, 16, 16 }, { 16, 16, 16 }, { 0, 16, 8 },
                            { 16, 16, 8 } },
                    new double[][] { { 0, 0, 16 }, { 16, 0, 16 }, { 0, 16, 16 }, { 16, 16, 16 }, { 16, 0, 8 },
                            { 16, 16, 8 } });
            case "small_corner_slope_panel", "small_prism_corner_slope_panel" -> of(new double[][] { { 8, 0, 8 },
                    { 16, 0, 8 }, { 8, 0, 16 }, { 16, 0, 16 }, { 16, 16, 16 } });
            case "pyramid" -> of(pyramid(8, 16, 8));
            case "pyramid_slab" -> of(pyramid(8, 8, 8));
            case "prism" -> of(side(0, 16, 0, 0, 16, 0, 8, 8));
            case "sloped_prism" -> of(side(0, 16, 0, 0, 16, 0, 16, 16),
                    new double[][] { { 0, 0, 0 }, { 16, 0, 0 }, { 8, 8, 8 }, { 8, 0, 0 } });
            case "board", "divided_board" -> of(box(0, 0, 0, 16, 1, 16));
            case "half_board" -> of(box(0, 0, 8, 16, 1, 16));
            case "corner_board" -> of(box(0, 0, 0, 16, 1, 16), box(0, 0, 15, 16, 16, 16));
            case "inner_corner_board", "double_corner_board" ->
                    of(box(0, 0, 0, 16, 1, 16), box(0, 0, 15, 16, 16, 16), box(0, 0, 0, 1, 16, 16));
            case "corner_strip" -> of(box(0, 0, 15, 16, 1, 16));
            case "pillar" -> of(box(4, 0, 4, 12, 16, 12));
            case "half_pillar" -> of(box(4, 0, 4, 12, 8, 12));
            case "post" -> of(box(6, 0, 6, 10, 16, 10));
            case "mini_cube", "slab_corner" -> of(box(4, 0, 4, 12, 8, 12));
            case "layered_cube" -> of(box(0, 0, 0, 16, 8, 16));
            case "vertical_half_stairs" -> of(box(8, 0, 8, 16, 16, 16), box(8, 0, 0, 16, 8, 8));
            default -> null;
        };
    }

    private static List<double[][]> variant(String kind) {
        var slabHigh = box(0, 0, 0, 16, 8, 16);
        var back = box(0, 0, 8, 16, 16, 16);
        return switch (kind) {
            case "checkered_slab", "double_slope_slab", "flat_double_slope_slab_corner",
                    "flat_inv_double_slope_slab_corner" -> of(slabHigh);
            case "centered_slab" -> of(box(0, 4, 0, 16, 12, 16));
            case "panel", "checkered_panel", "double_slope_panel", "flat_double_slope_panel_corner",
                    "flat_inv_double_slope_panel_corner" -> of(back);
            case "centered_panel" -> of(box(0, 0, 4, 16, 16, 12));
            case "slab_edge" -> of(box(0, 0, 8, 16, 8, 16));
            case "corner_pillar" -> of(box(8, 0, 8, 16, 16, 16));
            case "threeway_corner_pillar" -> of(new double[][] { { 8, 0, 8 }, { 16, 0, 8 }, { 8, 0, 16 }, { 16, 0, 16 },
                    { 16, 16, 16 }, { 16, 8, 8 }, { 8, 8, 16 } });
            case "masonry_corner" -> of(box(0, 0, 8, 16, 8, 16), box(8, 0, 0, 16, 8, 8), box(0, 8, 0, 8, 16, 16),
                    box(8, 8, 0, 16, 16, 8));
            case "chest" -> of(box(1, 0, 1, 15, 14, 15), box(7, 7, 0, 9, 11, 1));
            case "path" -> of(box(0, 0, 0, 16, 15, 16));
            case "horizontal_pane" -> of(box(0, 7, 0, 16, 9, 16));
            case "gate", "iron_gate" -> of(box(0, 0, 7, 16, 16, 10));
            case "tube" -> of(box(0, 0, 0, 2, 16, 16), box(14, 0, 0, 16, 16, 16), box(2, 0, 0, 14, 16, 2),
                    box(2, 0, 14, 14, 16, 16));
            case "corner_tube" -> of(box(0, 0, 0, 16, 2, 16), box(0, 2, 14, 16, 16, 16), box(0, 2, 0, 2, 16, 14),
                    box(14, 2, 0, 16, 16, 14));
            case "lattice_block" -> of(box(6, 0, 6, 10, 16, 10), box(0, 6, 6, 16, 10, 10), box(6, 6, 0, 10, 10, 16));
            case "thick_lattice" -> of(box(4, 0, 4, 12, 16, 12), box(0, 4, 4, 16, 12, 12), box(4, 4, 0, 12, 12, 16));
            case "pillar_socket" -> of(back, box(4, 4, 0, 12, 12, 8));
            case "split_pillar_socket" -> of(box(0, 0, 8, 16, 8, 16), box(4, 0, 0, 12, 4, 8));

            case "half_stairs" -> of(box(8, 0, 0, 16, 8, 16), box(8, 8, 8, 16, 16, 16));
            case "vertical_stairs" -> of(back, box(8, 0, 0, 16, 16, 8));
            case "double_half_slope", "double_half_stairs" -> of(box(8, 0, 0, 16, 16, 16));
            case "vertical_double_half_stairs", "divided_slab" -> of(slabHigh);
            case "divided_panel_horizontal", "divided_panel_vertical" -> of(back);
            case "divided_slope" -> of(side(0, 16, 0, 0, 16, 0, 16, 16));
            case "vertical_divided_stairs" -> of(back, box(8, 0, 0, 16, 16, 8));
            case "sliced_stairs_slab" -> of(slabHigh);
            case "sliced_stairs_panel", "vertical_sliced_stairs" -> of(back, box(8, 0, 0, 16, 8, 8));
            case "sloped_stairs" -> of(new double[][] { { 0, 0, 16 }, { 16, 0, 16 }, { 16, 0, 0 }, { 0, 8, 16 },
                    { 16, 8, 16 }, { 16, 8, 0 } }, box(0, 8, 8, 16, 16, 16));
            case "vertical_sloped_stairs" -> of(back, side(8, 16, 0, 8, 8, 0, 8, 8));
            case "sliced_sloped_stairs_slab" -> of(new double[][] { { 0, 0, 16 }, { 16, 0, 16 }, { 16, 0, 0 },
                    { 0, 8, 16 }, { 16, 8, 16 }, { 16, 8, 0 } });
            case "sliced_sloped_stairs_slope", "vertical_sliced_sloped_stairs_slope" ->
                    of(side(0, 16, 0, 8, 16, 8, 16, 16));
            case "vertical_sliced_sloped_stairs_panel" -> of(new double[][] { { 0, 0, 8 }, { 16, 0, 8 }, { 0, 0, 16 },
                    { 16, 0, 16 }, { 16, 16, 8 }, { 16, 16, 16 } });

            case "elevated_corner_slope_edge", "stacked_corner_slope_edge" -> of(slabHigh, new double[][] { { 0, 8, 0 },
                    { 16, 8, 0 }, { 0, 8, 16 }, { 16, 8, 16 }, { 8, 16, 8 }, { 16, 16, 8 }, { 8, 16, 16 },
                    { 16, 16, 16 } });
            case "elevated_inner_corner_slope_edge", "stacked_inner_corner_slope_edge" -> of(slabHigh,
                    side(0, 16, 0, 8, 16, 8, 16, 16, 8, 16), box(8, 8, 0, 16, 16, 16));
            case "elevated_pyramid_slab", "stacked_pyramid_slab" -> of(slabHigh, lift(pyramid(8, 8, 8), 8));
            case "elevated_inner_prism", "elevated_inner_sloped_prism" -> of(slabHigh,
                    side(0, 16, 0, 8, 8, 8, 0, 16), side(0, 16, 8, 8, 16, 8, 16, 16));
            case "compound_slope_slab" -> of(side(0, 16, 0, 0, 16, 0, 16, 8), side(0, 16, 0, 8, 16, 8, 0, 16));
            case "compound_slope_panel" -> of(side(0, 16, 8, 0, 16, 0, 16, 16), side(0, 16, 0, 0, 8, 0, 0, 16));
            case "inv_double_slope_slab" -> of(side(0, 16, 0, 0, 16, 0, 16, 8), side(0, 16, 0, 8, 16, 8, 16, 16));
            case "inv_double_slope_panel" -> of(side(0, 16, 8, 0, 16, 0, 16, 16),
                    side(0, 16, 0, 0, 8, 0, 8, 16));

            case "flat_elev_slope_slab_corner", "flat_stacked_slope_slab_corner" ->
                    of(slabHigh, lift(pyramid(16, 8, 16), 8));
            case "flat_elev_inner_slope_slab_corner", "flat_stacked_inner_slope_slab_corner" -> of(slabHigh,
                    side(0, 16, 0, 8, 16, 8, 16, 16), new double[][] { { 0, 8, 0 }, { 16, 8, 0 }, { 0, 8, 16 },
                            { 16, 8, 16 }, { 16, 16, 0 }, { 16, 16, 16 } });
            case "flat_ext_slope_panel_corner", "flat_stacked_slope_panel_corner" -> of(back, new double[][] {
                    { 0, 0, 8 }, { 16, 0, 8 }, { 0, 16, 8 }, { 16, 16, 8 }, { 16, 16, 0 } });
            case "flat_ext_inner_slope_panel_corner", "flat_stacked_inner_slope_panel_corner" -> of(back,
                    new double[][] { { 0, 0, 8 }, { 16, 0, 8 }, { 0, 16, 8 }, { 16, 16, 8 }, { 0, 16, 0 },
                            { 16, 16, 0 } },
                    new double[][] { { 0, 0, 8 }, { 16, 0, 8 }, { 0, 16, 8 }, { 16, 16, 8 }, { 16, 0, 0 },
                            { 16, 16, 0 } });

            case "large_corner_slope_panel", "large_prism_corner_slope_panel", "stacked_corner_slope_panel",
                    "ext_corner_slope_panel" -> of(new double[][] { { 0, 0, 0 }, { 16, 0, 0 }, { 0, 0, 16 },
                            { 16, 0, 16 }, { 8, 16, 8 }, { 16, 16, 8 }, { 8, 16, 16 }, { 16, 16, 16 } });
            case "small_inner_corner_slope_panel", "small_inner_prism_corner_slope_panel" -> of(
                    side(0, 16, 8, 0, 16, 0, 16, 16), new double[][] { { 8, 0, 0 }, { 16, 0, 0 }, { 8, 0, 16 },
                            { 16, 0, 16 }, { 16, 16, 0 }, { 16, 16, 16 } });
            case "large_inner_corner_slope_panel", "large_inner_prism_corner_slope_panel",
                    "stacked_inner_corner_slope_panel", "ext_inner_corner_slope_panel" -> of(
                            side(0, 16, 0, 0, 16, 0, 16, 16, 8, 16), new double[][] { { 0, 0, 0 }, { 16, 0, 0 },
                                    { 0, 0, 16 }, { 16, 0, 16 }, { 8, 16, 0 }, { 16, 16, 0 }, { 8, 16, 16 },
                                    { 16, 16, 16 } });

            case "threeway_corner", "prism_corner" ->
                    of(new double[][] { { 0, 0, 16 }, { 16, 0, 16 }, { 16, 0, 0 }, { 16, 16, 16 } });
            case "inner_threeway_corner", "inner_prism_corner" -> of(new double[][] { { 0, 0, 0 }, { 16, 0, 0 },
                    { 0, 0, 16 }, { 16, 0, 16 }, { 0, 16, 16 }, { 16, 16, 16 }, { 16, 16, 0 } });
            default -> null;
        };
    }

    private static double[][] lift(double[][] points, double dy) {
        for (var p : points) p[1] += dy;
        return points;
    }

    static List<Triangle> rail() {
        double[][] p = { { 0, 0.3, 0 }, { 16, 0.3, 0 }, { 16, 16.3, 16 }, { 0, 16.3, 16 } };
        double[][] uv = { { 0, 16 }, { 16, 16 }, { 16, 0 }, { 0, 0 } };
        return List.of(new Triangle(new double[][] { p[0], p[1], p[2] }, new double[][] { uv[0], uv[1], uv[2] }),
                new Triangle(new double[][] { p[0], p[2], p[3] }, new double[][] { uv[0], uv[2], uv[3] }));
    }

    private static List<double[][]> of(double[][]... solids) {
        return java.util.Arrays.asList(solids);
    }

    private static double[][] box(double x, double y, double z, double X, double Y, double Z) {
        return new double[][] { { x, y, z }, { X, y, z }, { x, Y, z }, { X, Y, z },
                { x, y, Z }, { X, y, Z }, { x, Y, Z }, { X, Y, Z } };
    }

    private static double[][] side(double x, double X, double... zy) {
        var points = new double[zy.length][];
        for (var i = 0; i < zy.length / 2; i++) {
            points[2 * i] = new double[] { x, zy[2 * i + 1], zy[2 * i] };
            points[2 * i + 1] = new double[] { X, zy[2 * i + 1], zy[2 * i] };
        }
        return points;
    }

    private static double[][] pyramid(double x, double y, double z) {
        return new double[][] { { 0, 0, 0 }, { 16, 0, 0 }, { 0, 0, 16 }, { 16, 0, 16 }, { x, y, z } };
    }

    private static void hull(double[][] p, List<Triangle> out) {
        for (var i = 0; i < p.length; i++) {
            for (var j = i + 1; j < p.length; j++) {
                for (var k = j + 1; k < p.length; k++) {
                    var normal = cross(p[i], p[j], p[k]);
                    if (Math.abs(normal[0]) + Math.abs(normal[1]) + Math.abs(normal[2]) < 1e-6) continue;
                    double low = 0, high = 0;
                    for (var other : p) {
                        var d = 0.0;
                        for (var n = 0; n < 3; n++) d += normal[n] * (other[n] - p[i][n]);
                        low = Math.min(low, d);
                        high = Math.max(high, d);
                    }
                    if (low < -1e-6 && high > 1e-6) continue;
                    var inward = high > 1e-6;
                    var points = new double[][] { p[i], inward ? p[j] : p[k], inward ? p[k] : p[j] };
                    var axis = 0;
                    for (var n = 1; n < 3; n++) if (Math.abs(normal[n]) > Math.abs(normal[axis])) axis = n;
                    var uv = new double[3][];
                    for (var v = 0; v < 3; v++) {
                        uv[v] = axis == 1 ? new double[] { points[v][0], points[v][2] }
                                : new double[] { points[v][axis == 0 ? 2 : 0], 16 - points[v][1] };
                    }
                    out.add(new Triangle(points, uv));
                }
            }
        }
    }

    private static double[] cross(double[] o, double[] a, double[] b) {
        double ax = a[0] - o[0], ay = a[1] - o[1], az = a[2] - o[2];
        double bx = b[0] - o[0], by = b[1] - o[1], bz = b[2] - o[2];
        return new double[] { ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx };
    }
}
