---
name: map-dev
description: Guidelines and design specifications for creating detailed, intricate maps in AZ Survivor with advanced pathing, visual aesthetics, and sliding physics.
---

# Map Development & Design Guidelines (Master Mapper Skill)

Welcome, Master Mapper! This document defines the layout rules, architectural patterns, design details, and material guidelines for creating epic, detailed, and atmospheric maps in **AZ Survivor**. Follow these principles to ensure all areas feel alive, immersive, and strategically interesting.

---

## 🗺 General Map Design Principles

1. **Avoid Plain, Open Planes**
   * Never create a large, empty area of a single floor tile type. It feels unfinished and unengaging.
   * Break up large surfaces by mixing textures, adding erosion details, foliage, or debris.

2. **The Flow of Movement: Pathways, Crossroads, and Choke Points**
   * **Main Roads**: Use distinct cobblestone or brick paved road structures for primary travel highways. These should act as the main arteries of the map.
   * **Side Lanes & Winding Trails**: Branch off main roads using dirt or sand pathways that weave through structures and natural obstacles.
   * **Crossroads & Intersections**: Create clear hubs where multiple pathways meet. These should be decorated with visual landmarks (e.g. wells, statues, streetlamps, banners).
   * **Strategic Choke Points**: Design gates, narrow arches, and narrow bridges to restrict direct lines of movement. This forces players to make tactical navigation choices rather than traveling diagonally.

3. **Spatial Partitioning: Walls, Fences, and Waterways**
   * Map quadrants or districts must be partitioned using physical boundaries.
   * Use **thick masonry stone brick walls** to outline core defensive sectors or grand boundaries (e.g., holy sites, industrial forges, guild fortresses).
   * Use **wooden palisades or fences** for organic/residential sectors (e.g., cottage gardens, agricultural fields, wilderness pens).
   * Use **water canals or rivers** as natural barriers, requiring the player to locate bridges to cross, creating natural crossroads.

4. **Atmospheric Prop Dressing**
   * Scatter trees, rocks, tall grass, braziers, and statues along borders and corners.
   * Prop layout must feel natural and match the surrounding floor zone (e.g., volcanic rocks in charred zones, frozen trees in sacred ice zones).

---

## 🎨 Visual Themes & Thematic Coherence

> [!IMPORTANT]
> **Rule of Thematic Harmony (No Mashup Abominations)**
> Avoid mixing radically contrasting biomes (e.g., volcanic lava, frozen tundra ice, and desert sand) in close, unstructured proximity inside a single map. It destroys immersion and visual cohesion.
> Instead, design maps using a **unified theme** with logical, municipal, or natural material zones.

### 1. Municipal Town Setting (e.g., Malasugue Town)
A municipal layout must represent actual town zones rather than a chaotic blend of biomes:
* **`road`**: Cobblestone streets for primary roads, highways, and heavy traffic routes.
* **`flagstone`**: Clean, light grey stone tiles for formal or sacred zones (e.g., Guild Hall plazas, altars).
* **`dark_brick`**: Heavy, fire-resistant dark basalt brick paving for industrial zones (e.g., Blacksmith cold forge, training arenas).
* **`gravel`**: Sandy gravel paving for busy public marketplaces (e.g., central squares, trade stalls).
* **`dirt`**: Worn soil paths for residential back alleys, side lanes, and stables.
* **`grass`**: Lush green lawns and gardens for parks and healer cottages.
* **`wall_brick`**: Masonry stone walls for outer town boundaries or security partitions.
* **`wall_wood`**: Wooden palisades or fences for residential yard borders.

#### 🏛️ Malasugue Town Architectural Design Specification
For the master town layout, adhere strictly to the following layout pattern:
1. **Cross Highways**: Vertical and horizontal cobblestone roads meeting at the center of the map. They form the primary avenues.
2. **Circular Central Plaza**: A large circular plaza of radius `280f` centered at the intersection, drawn using a smooth mask. The interior is tiled with orange-veined marble (`town_plaza_marble.png`) and trimmed with a `20f`-wide concentric ring of gold star tiles (`town_plaza_gold.png`), outlined in fine gold border strokes.
3. **Active Battle Portal**: The Celestial Portal is located at the center of the circular plaza, displaying an active pulsing radial crimson-red gradient swirling core with a spinning dash sparkle ring.
4. **Fenced Quadrants**: Four grass lawn quadrants partitioned by castle boundary walls contain all key structures (Sanctuary Guild Hall, Blacksmith, Apothecary, Altar, Cottage, etc.) and their resident NPCs. No buildings should be placed on or block the roads.
5. **Strategic Lamplights**: Strategic street lamps are placed along the road borderlines at regular intervals (e.g., at offsets of `+/- 400f`) to illuminate the roads with pulsing yellow light cones. Do not label street lamps to avoid text clutter.
6. **No Building Underlay Highlighters**: Keep buildings clean. Do not draw small decorative circular rings/highlighters underneath buildings.
7. **Borders**: Enclose the entire map with brick boundary walls, leaving teleporters (portals) open only at the outer endpoints of the cross roads (North, South, East, West gates).

### 2. Battle Mode Themes (e.g., Whispering Forest Wilderness)
Wilderness maps must maintain natural forest characteristics while avoiding boring flat planes:
* **Structured Corridors**: Instead of scattering trees and rocks completely at random over an open plain, divide the map into quadrants using boundary walls (e.g., horizontal/vertical lines of trees or ancient crumbling stone walls).
* **Highways & Crossroads**: Leave wide corridors (e.g., `600f` wide crossroads centered around spawn) free of walls and obstacle clutter. These act as natural forest pathways/clearings where the player can fight and kite enemies.
* **Forest Groves**: Cluster trees (`tree`) and rocks (`rocks`) inside the quadrants, forming dense, impassable thickets that block line-of-sight and movement, creating a labyrinthine forest feel.
* **Theme-Appropriate Materials**: Ensure the floor matches the theme (e.g., lush grass for forests, basalt and obsidian for volcanic, ice for tundras) and keep the asset rendering distinct.

---

## ⚙ Collision Physics & Sliding Traversals

1. **Independent Axis Sliding Collision**
   * Do not simple-push players back to their starting position upon collision, as it creates sticky, frustrating movement.
   * Check X and Y movements independently against solid boundary tiles. If X is blocked, allow sliding along Y, and vice versa.
   
2. **Pre-Cached Collision Bounds**
   * Map coordinates dynamically to grid tiles (e.g., `col = (x / tileWidth).toInt()`).
   * Perform early-break checks to optimize performance when running 60 FPS physics loops.
