package com.example.ccicons;

import java.util.List;

public record Look(Integer colour, String base, List<Pattern> patterns, String skin) {
    public record Pattern(String asset, String colour) {}

    public static final Look PLAIN = new Look(null, null, List.of(), null);
}
