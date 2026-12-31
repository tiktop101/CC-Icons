package com.example.ccicons;

import java.util.List;

public record Look(Integer colour, String base, List<Pattern> patterns, String skin, String wood, Integer main, Integer accent) {
    public record Pattern(String asset, String colour) {}

    public static final Look PLAIN = new Look(null, null, List.of(), null, null, null, null);
}
