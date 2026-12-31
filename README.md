# CC: Icons (Fabric 26.1.2)

## Build

With JDK 25 installed, run `gradlew.bat build` on Windows or `./gradlew build` on Linux and macOS.
The jar is build/libs/cc-icons-fabric-26.1.2-1.0.0.jar. It needs Fabric Loader 0.19.3 or newer and CC: Tweaked (Fabric) 1.120.0 or newer. Put it in mods/ next to CC: Tweaked and its dependencies, including Fabric API.

## Dedicated servers

On first start the server downloads the 26.1.2 client jar from Mojang into config/ccicons/client-26.1.2.jar.
If the server has no internet access, copy the jar there by hand.

## Lua

```lua
local grid = assert(icons.get("minecraft:diamond_sword"))
local hex = "0123456789abcde"
local palette = {}

local function nearest(c)
    local best, dist
    for i, p in ipairs(palette) do
        local d = (c[1] - p[1]) ^ 2 + (c[2] - p[2]) ^ 2 + (c[3] - p[3]) ^ 2
        if not dist or d < dist then best, dist = i, d end
    end
    return best, dist
end

term.setBackgroundColour(colours.black)
term.clear()

for y = 1, 16 do
    local line = ""
    for x = 1, 16 do
        local c = grid[y * 2 - 1][x * 2 - 1]
        local colour = "f"
        if c then
            local i, d = nearest(c)
            if #palette < 15 and (not d or d > 400) then
                table.insert(palette, c)
                i = #palette
                term.setPaletteColour(2 ^ (i - 1), c[1] / 255, c[2] / 255, c[3] / 255)
            end
            colour = hex:sub(i, i)
        end
        line = line .. colour .. colour
    end
    term.setCursorPos(1, y)
    term.blit((" "):rep(32), line, line)
end

os.pullEvent("key")
for i = 0, 15 do
    term.setPaletteColour(2 ^ i, term.nativePaletteColour(2 ^ i))
end
term.clear()
term.setCursorPos(1, 1)
```

Returns a 32×32 grid where `grid[y][x]` is `{r, g, b}`, or `{r, g, b, a}` if see-through, or `false` if clear.
If it can't draw the item, it returns `nil` and a reason.

## Limits

- Each pixel is false (clear), {r, g, b} or, if see-through, {r, g, b, a}.
- Icons are 32x32, so size your drawing from #grid.
- Some items Minecraft draws with code (such as copper golem statues) only show a flat placeholder texture.
- Resource packs are ignored.

## Requirements

- Minecraft 26.1.2
- JDK 25
- Fabric Loader 0.19.3 or newer
- CC: Tweaked (Fabric) 1.120.0 or newer

## License

[Source Available License v1.0](https://github.com/tiktop101/license/blob/main/LICENSE.md), by Tom.
