# CC: Icons

Get any item's inventory icon in **CC: Tweaked**.

## Why use it?

- Icons look like they do in your inventory: flat items, blocks, chests, beds, heads and more
- Works with many modded items, with no setup
- Works on dedicated servers
- One function to learn

## Supported

- Flat items and 3D blocks
- Chests, beds, heads, shulker boxes, banners, shields
- Dye colours, potion colours, banner and shield patterns
- Detailed modded models, like Create's water wheels
- Modded fluid buckets

## Functions

```lua
icons.get(item)          -- icon for an item ID
icons.get(detail)        -- icon for a real stack, with its colours and patterns
```

To get an item's details from an inventory:

```lua
local barrel = peripheral.wrap("minecraft:barrel_1")
local grid = icons.get(barrel.getItemDetail(1))
```

Returns a 32×32 grid where `grid[y][x]` is `{r, g, b}`, or `false` if see-through.
If it can't draw the item, it returns `nil` and a reason.

## Example: Computer terminal

No extra mods needed. Run it on an advanced computer; it shrinks the icon to 16×16 to fit the screen.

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

## Example: DirectGPU

Draw an icon with [DirectGPU](https://modrinth.com/mod/ccdirectgpu):

```lua
local gpu = peripheral.find("directgpu")
local display = gpu.autoDetectAndCreateDisplay()
local grid = assert(icons.get("minecraft:diamond_sword"))
local scale = 4

gpu.clear(display, 0, 0, 0)
for y, row in ipairs(grid) do
    for x, c in ipairs(row) do
        if c then
            gpu.fillRect(display, (x - 1) * scale, (y - 1) * scale, scale, scale, c[1], c[2], c[3])
        end
    end
end
gpu.updateDisplay(display)
```

## Dedicated servers

On first start the server downloads the 1.21.1 client jar from Mojang for the vanilla textures.
No internet? Copy the jar to `config/ccicons/client.jar`.

## Limits

- No enchant glint, durability bars or armour trims
- Resource packs are ignored
- Some mods draw items in their own code, so those may look incomplete

## Requirements

- Minecraft 1.21.1
- NeoForge
- CC: Tweaked

## License

[Source-Available License v1.0](https://github.com/tiktop101/license/blob/main/LICENSE.md), by Tom.
