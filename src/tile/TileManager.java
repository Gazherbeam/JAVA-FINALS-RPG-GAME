package tile;

import main.GamePanel;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;

// Loads tilesets, reads the map from a text file, draws the visible part of the map,
// and answers "is this area solid?" for collision (used by the player, enemies, projectiles).
public class TileManager {

    GamePanel gp;
    int[][] map;                       // map[row][col] = palette number from the map file
    public int worldCols, worldRows;   // map size in tiles, detected from the map file
    public String currentMapPath = "/maps/TheSwamp.txt";

    // Nickname -> list of tiles from that PNG.
    java.util.Map<String, java.util.List<BufferedImage>> tilesets = new java.util.HashMap<>();

    // Position in this array = number written in the map file.
    public Tile[] palette;

    // Burning barrels (Landfill map)
    BufferedImage[] barrelFrames = new BufferedImage[4];
    java.util.List<int[]> barrels = new java.util.ArrayList<>();
    boolean barrelsAreSolid = true;
    final String BARREL_MAP = "/maps/Landfill.txt";

    // Props (trees, bushes, reeds, trash/junkyard props, and houses)
    static class Prop {
        BufferedImage img;
        int col, row;               // top-left corner, in map tiles
        int cellPx = 16;            // pixel size of one grid cell in img
        boolean[][] solidCells;     // [row][col] in cellPx pieces of the picture
        boolean townOnly;
        boolean forestOnly;         // "forestOnly" props are the ones drawn on TheSwamp.txt
    }
    java.util.List<Prop> props = new java.util.ArrayList<>();
    final String TOWN_MAP = "/maps/RuinedTown.txt";
    final String FOREST_MAP = "/maps/TheSwamp.txt";
    BufferedImage ruinedSheet;

    public TileManager(GamePanel gp) {
        this.gp = gp;

        // ===== 16x16 TILESET NICKNAMES =====
        String folder = "/PostApocalypse AssetPack/Tiles/";
        add("BG green",        folder + "Background_Green_TileSet.png");
        add("BG dark green",   folder + "Background_Dark-Green_TileSet.png");
        add("BG yellow",       folder + "Background_Bleak-Yellow_TileSet.png");
        add("brick wall",      folder + "Brick-Wall_TileSet.png");
        add("garbage",         folder + "Garbage_TileSet.png");
        add("wire fence",      folder + "Wire-Fence/Wire-Fence_TileSet.png");
        add("iron fence",      folder + "Iron-Fence_TileSet.png");
        add("props",           folder + "props.png");
        add("roof",            folder + "Roof_TileSet.png");
        add("grass on top",    folder + "Grass_On-Top_TileSet.png");
        add("buildings beige", folder + "Buildings_beige_TileSet.png");
        add("buildings dark",  folder + "Buildings_dark_TileSet.png");
        add("sidewalk",        folder + "sidewalk.png");
        add("nature",          folder + "nature.png");
        add("swamp",           folder + "swamp.png");

        // ===== 32x32 TILESET NICKNAMES =====
        add32("junkyard",      folder + "Junkyard_1.png");
        add32("tree 1",        folder + "spr_tree_1.png");
        add32("tree 2",        folder + "spr_tree_2.png");
        add32("tree 3",        folder + "spr_tree_3.png");
        add32("tree 4",        folder + "spr_tree_4.png");
        add32("waters",        folder + "waters.png");          // swamp bushes
        add32("swamp props",   folder + "PropsTileset.png");    // reeds etc.

        // ===== PALETTE =====
        palette = new Tile[] {
                tile("BG yellow", 52),       // 0: smooth brown dirt ground
                tile("BG yellow", 3),        // 1: cracked brown dirt
                tile("BG yellow", 27),       // 2: textured brown dirt
                solid("brick wall", 1),      // 3: broken wall top
                solid("brick wall", 2),      // 4: broken wall top
                solid("brick wall", 3),      // 5: broken wall top
                solid("brick wall", 4),      // 6: mossy wall top
                solid("brick wall", 9),      // 7: wall body (second row)
                solid("brick wall", 6),      // 8: left side wall
                solid("brick wall", 11),     // 9: right side wall
                solid("brick wall", 16),     // 10: bottom wall
                solid("wire fence", 6),      // 11: fence (plain)
                solid("wire fence", 14),     // 12: fence with post
                solid("wire fence", 13),     // 13: fence with trash stuck in it
                solid("wire fence", 0),      // 14: fence with a bag stuck in it

                // ----- BIG PILE pieces -----
                tile("garbage", 0),          // 15
                tile("garbage", 1),          // 16
                tile("garbage", 2),          // 17
                tile("garbage", 3),          // 18
                tile("garbage", 4),          // 19
                tile("garbage", 16),         // 20
                tile("garbage", 8),          // 21
                tile("garbage", 20),         // 22
                tile("garbage", 12),         // 23
                tile("garbage", 24),         // 24
                tile("garbage", 25),         // 25
                tile("garbage", 26),         // 26
                tile("garbage", 27),         // 27
                tile("garbage", 28),         // 28
                tile("garbage", 9),          // 29
                tile("garbage", 11),         // 30
                tile("garbage", 17),         // 31
                tile("garbage", 18),         // 32
                tile("garbage", 10),         // 33
                tile("garbage", 19),         // 34

                // ----- SMALL PILE pieces -----
                tile("garbage", 5),          // 35
                tile("garbage", 6),          // 36
                tile("garbage", 7),          // 37
                tile("garbage", 13),         // 38
                tile("garbage", 14),         // 39
                tile("garbage", 15),         // 40
                tile("garbage", 21),         // 41
                tile("garbage", 22),         // 42
                tile("garbage", 23)          // 43
        };

        BufferedImage ground = palette[0].image;
        for (int i = 11; i < palette.length; i++) {
            palette[i] = new Tile(onTop(palette[i].image, ground), palette[i].collision);
        }
        Color SKY = new Color(196, 178, 60);
        BufferedImage skyTile = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = skyTile.createGraphics();
        sg.setColor(SKY);
        sg.fillRect(0, 0, 16, 16);
        sg.dispose();
        for (int i = 3; i <= 6; i++) {
            palette[i] = new Tile(onTop(palette[i].image, skyTile), palette[i].collision);
        }

        ruinedSheet = findImage("ruined1.png");
        palette = java.util.Arrays.copyOf(palette, 1384);  // 86-89 swamp grass, 104+ = auto-shore swamp tiles

        // 44-47: walkable dirt trail tiles from ruined1.png (rows 6-7, cols 4-5)
        BufferedImage[] smoothDirt = new BufferedImage[4];
        if (ruinedSheet != null && ruinedSheet.getWidth() >= 256 && ruinedSheet.getHeight() >= 256) {
            smoothDirt[0] = ruinedSheet.getSubimage(4 * 32, 6 * 32, 16, 16);
            smoothDirt[1] = ruinedSheet.getSubimage(4 * 32 + 16, 6 * 32, 16, 16);
            smoothDirt[2] = ruinedSheet.getSubimage(5 * 32, 6 * 32, 16, 16);
            smoothDirt[3] = ruinedSheet.getSubimage(4 * 32, 7 * 32, 16, 16);
        } else {
            smoothDirt[0] = palette[0].image;
            smoothDirt[1] = palette[1].image;
            smoothDirt[2] = palette[2].image;
            smoothDirt[3] = palette[0].image;
        }
        palette[44] = new Tile(smoothDirt[0], false);
        palette[45] = new Tile(smoothDirt[1], false);
        palette[46] = new Tile(smoothDirt[2], false);
        palette[47] = new Tile(smoothDirt[3], false);

        // 48-51: warm dirt variants
        palette[48] = tile("BG yellow", 52);
        palette[49] = tile("BG yellow", 3);
        palette[50] = tile("BG yellow", 27);
        palette[51] = tile("BG yellow", 52);

        // 52-59: extra walkable dirt trail aliases
        for (int i = 0; i < 8; i++) {
            palette[52 + i] = new Tile(palette[44 + (i % 4)].image, false);
        }

        // 60-63: fresh forest floor from Background_Green_TileSet.png (tiles 12, 13, 36, 37)
        palette[60] = new Tile(image("BG green", 12), false);
        palette[61] = new Tile(image("BG green", 13), false);
        palette[62] = new Tile(image("BG green", 36), false);
        palette[63] = new Tile(image("BG green", 37), false);

        // 64-67: solid forest border using mossy brick/ground blend
        palette[64] = new Tile(onTop(image("brick wall", 4), image("BG green", 12)), true);
        palette[65] = new Tile(onTop(image("brick wall", 4), image("BG green", 13)), true);
        palette[66] = new Tile(onTop(image("brick wall", 1), image("BG green", 36)), true);
        palette[67] = new Tile(onTop(image("brick wall", 2), image("BG green", 37)), true);

        // 68-75: walkable forest grass with scattered trash & weeds
        palette[68] = new Tile(onTop(image("garbage", 9), image("BG green", 12)), false);
        palette[69] = new Tile(onTop(image("garbage", 10), image("BG green", 13)), false);
        palette[70] = new Tile(onTop(image("garbage", 11), image("BG green", 36)), false);
        palette[71] = new Tile(onTop(image("garbage", 17), image("BG green", 37)), false);
        palette[72] = new Tile(onTop(image("garbage", 18), image("BG green", 12)), false);
        palette[73] = new Tile(onTop(image("garbage", 19), image("BG green", 13)), false);
        palette[74] = new Tile(onTop(image("garbage", 25), image("BG green", 36)), false);
        palette[75] = new Tile(onTop(image("garbage", 27), image("BG green", 37)), false);

        // 76-79: walkable wooden plank/boardwalk tiles (ruined1.png row 3, cols 3-4)
        BufferedImage plankA = (ruinedSheet != null && ruinedSheet.getWidth() >= 192 && ruinedSheet.getHeight() >= 128)
                ? ruinedSheet.getSubimage(3 * 32, 3 * 32, 16, 16) : palette[44].image;
        BufferedImage plankB = (ruinedSheet != null && ruinedSheet.getWidth() >= 192 && ruinedSheet.getHeight() >= 128)
                ? ruinedSheet.getSubimage(3 * 32 + 16, 3 * 32, 16, 16) : palette[45].image;
        palette[76] = new Tile(plankA, false);
        palette[77] = new Tile(plankB, false);
        palette[78] = new Tile(plankA, false);
        palette[79] = new Tile(plankB, false);

        // 80-85: solid trash piles on green forest grass
        palette[80] = new Tile(onTop(image("garbage", 4), image("BG green", 12)), true);
        palette[81] = new Tile(onTop(image("garbage", 24), image("BG green", 13)), true);
        palette[82] = new Tile(onTop(image("garbage", 26), image("BG green", 36)), true);
        palette[83] = new Tile(onTop(image("garbage", 28), image("BG green", 37)), true);
        palette[84] = new Tile(onTop(image("garbage", 16), image("BG green", 12)), true);
        palette[85] = new Tile(onTop(image("garbage", 20), image("BG green", 13)), true);

        // ===== THE SWAMP TILES =====
        // 86-91: swamp ground = brown soil (swamp.png 28-33)
        for (int i = 0; i < 6; i++) {
            palette[86 + i] = new Tile(image("swamp", 28 + i), false);
        }
        BufferedImage swampGrass = image("swamp", 28);   // ground under every shoreline

        // 104+: smooth terrain patches. Each terrain has 256 versions (one per "which neighbours
        // are different" combination) so shores and edges are rounded automatically.
        //   terrain 0 = toxic water (SOLID)        -> number 104 + mask
        //   terrain 1 = dark moss patch            -> number 360 + mask
        //   terrain 2 = dirt path                  -> number 616 + mask
        //   terrain 3 = light green thicket (SOLID)-> number 872 + mask
        //   terrain 4 = trash heap                 -> number 1128 + mask
        BufferedImage thicketFill = multiply(image("swamp", 76), 0.84f, 0.92f, 0.78f);
        BufferedImage[] swampFill = {
                toxic(image("swamp", 82)), image("swamp", 57), image("swamp", 4),
                thicketFill, image("garbage", 2) };
        Color[] swampRim = { new Color(214, 236, 120), null, null, null, null };
        int[] swampShadow = { 95, 70, 55, 110, 70 };
        boolean[] swampSolid = { true, false, false, true, false };
        for (int t = 0; t < 5; t++) {
            for (int mask = 0; mask < 256; mask++) {
                palette[104 + 256 * t + mask] = new Tile(
                        shoreTile(swampGrass, swampFill[t], mask, swampRim[t], swampShadow[t]), swampSolid[t]);
            }
        }
        // bridge over the river uses palette 76/77 (wooden planks, already walkable)

        // Change this to FOREST_MAP to start on the swamp.
        loadMap(FOREST_MAP);

        // ===== BURNING BARRELS (only active on BARREL_MAP) =====
        java.util.List<BufferedImage> barrelTiles = tilesets.get("props");
        if (barrelTiles != null && barrelTiles.size() > 19) {
            for (int i = 0; i < 4; i++) {
                barrelFrames[i] = stack(barrelTiles.get(i), barrelTiles.get(16 + i));
            }
            addBarrel(13, 12);
            addBarrel(18, 12);
            addBarrel(6, 3);
            addBarrel(20, 10);
            addBarrel(9, 17);
            addBarrel(21, 22);
        }

        // ===== RUINED TOWN HOUSES (townOnly) =====
        addHouse("spr_old_building_1.png", 3, 2);
        addHouse("spr_old_building_2.png", 14, 2);
        addHouse("spr_old_building_3.png", 29, 2);

        addHouse("spr_old_building_4.png", 3, 15);
        addHouse("spr_old_building_5.png", 15, 15);
        addHouse("spr_old_building_6.png", 28, 15);

        addHouse("spr_old_building_7.png", 3, 29);
        addHouse("spr_old_building_1.png", 15, 29);
        addHouse("spr_old_building_2.png", 28, 29);

        // Solid props cut from ruined1.png (32x32 cell grid) - RuinedTown
        addPiece(16, 5, 2, 2, 36, 3, true, true, false);
        addPiece(18, 5, 2, 2, 1, 22, true, true, false);
        addPiece(16, 5, 2, 2, 36, 22, true, true, false);

        addPiece(16, 8, 3, 5, 9, 14, true, true, false);
        addPiece(16, 8, 3, 5, 23, 14, true, true, false);
        addPiece(16, 8, 3, 5, 9, 28, true, true, false);
        addPiece(16, 8, 3, 5, 23, 28, true, true, false);

        addPiece(13, 6, 1, 2, 23, 7, true, true, false);
        addPiece(13, 8, 1, 1, 8, 21, true, true, false);
        addPiece(13, 8, 1, 1, 22, 21, true, true, false);
        addPiece(13, 9, 1, 2, 37, 19, true, true, false);
        addPiece(10, 10, 2, 1, 18, 23, true, true, false);

        addPiece(12, 8, 1, 1, 7, 22, false, true, false);
        int[][] weeds = {
                {22, 1}, {35, 1}, {1, 10}, {15, 10}, {28, 10},
                {1, 23}, {14, 23}, {27, 23}, {37, 23}, {15, 37}
        };
        int[][] weedCells = {{12, 10}, {13, 12}, {12, 12}, {14, 11}};
        for (int i = 0; i < weeds.length; i++) {
            int[] wc = weedCells[i % weedCells.length];
            addPiece(wc[0], wc[1], 1, 1, weeds[i][0], weeds[i][1], false, true, false);
        }

        // ===== THE SWAMP: trees, plants and trash (forestOnly = only drawn on TheSwamp.txt) =====
        // green trees (on land only)
        addSwampTree("tree 1", 36, 34);
        addSwampTree("tree 2", 6, 20);
        addSwampTree("tree 3", 53, 24);
        addSwampTree("tree 4", 48, 17);

        // dead twisted trees
        addDeadTree(54, 19);
        addDeadTree(9, 15);
        addDeadTree(29, 25);
        addDeadTree(38, 40);
        addDeadTree(26, 16);
        addDeadTree(53, 39);
        addDeadTree(44, 33);

        // reeds by the water
        addSheetProp("swamp props", 19, 13, 1, 1, 46, 20, false);
        addSheetProp("swamp props", 19, 50, 1, 1, 40, 12, false);
        addSheetProp("swamp props", 19, 13, 1, 1, 10, 42, false);
        addSheetProp("swamp props", 19, 50, 1, 1, 47, 5, false);
        addSheetProp("swamp props", 19, 13, 1, 1, 40, 33, false);
        addSheetProp("swamp props", 19, 50, 1, 1, 37, 21, false);
        addSheetProp("swamp props", 19, 13, 1, 1, 5, 33, false);
        addSheetProp("swamp props", 19, 50, 1, 1, 49, 5, false);
        addSheetProp("swamp props", 19, 13, 1, 1, 57, 4, false);
        addSheetProp("swamp props", 19, 50, 1, 1, 42, 32, false);
        addSheetProp("swamp props", 19, 13, 1, 1, 18, 35, false);
        addSheetProp("swamp props", 19, 50, 1, 1, 8, 38, false);

        // junk piles
        addJunkSmall(24, 2, 2, 34, 39, true);
        addJunkSmall(30, 2, 2, 24, 26, true);
        addJunkSmall(75, 2, 2, 32, 34, true);
        addJunkSmall(80, 2, 2, 18, 38, true);
        addJunkSmall(144, 2, 2, 32, 13, true);
        addJunkSmall(150, 2, 2, 22, 17, true);
        addJunkSmall(24, 2, 2, 48, 13, true);
        addJunkSmall(30, 2, 2, 36, 5, true);

        // barrels and crates
        addJunkSmall(131, 1, 1, 36, 14, true);
        addJunkSmall(227, 1, 1, 18, 32, true);
        addJunkSmall(245, 1, 1, 11, 20, true);
        addJunkSmall(251, 1, 1, 38, 18, true);
        addJunkSmall(275, 1, 1, 15, 10, true);
        addJunkSmall(131, 1, 1, 13, 5, true);
        addJunkSmall(227, 1, 1, 29, 29, true);
        addJunkSmall(245, 1, 1, 32, 6, true);
        addJunkSmall(251, 1, 1, 53, 6, true);
        addJunkSmall(275, 1, 1, 59, 14, true);

        props.sort((a, b) -> Integer.compare(a.row * 16 + a.img.getHeight(), b.row * 16 + b.img.getHeight()));
    }

    // Flips a 16x16 tile horizontally and/or vertically.
    private BufferedImage flip(BufferedImage src, boolean h, boolean v) {
        int w = src.getWidth(), hh = src.getHeight();
        BufferedImage out = new BufferedImage(w, hh, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < hh; y++)
            for (int x = 0; x < w; x++)
                out.setRGB(x, y, src.getRGB(h ? w - 1 - x : x, v ? hh - 1 - y : y));
        return out;
    }

    // Builds one smooth-edged terrain tile on top of the land tile.
    // mask bits (set = that neighbour is a different terrain): N=1 E=2 S=4 W=8 NE=16 SE=32 SW=64 NW=128
    private BufferedImage shoreTile(BufferedImage land, BufferedImage fill, int mask, Color rim, int shadowAlpha) {
        final int R = 3;    // how far the edge is pulled in from a tile side
        final int RR = 3;   // roundness of outer corners
        boolean N = (mask & 1) != 0, E = (mask & 2) != 0, S = (mask & 4) != 0, W = (mask & 8) != 0;
        boolean NE = (mask & 16) != 0, SE = (mask & 32) != 0, SW = (mask & 64) != 0, NW = (mask & 128) != 0;
        boolean[][] in = new boolean[16][16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean ok = true;
                if (N && y < R) ok = false;
                if (S && y > 15 - R) ok = false;
                if (W && x < R) ok = false;
                if (E && x > 15 - R) ok = false;
                // rounded outer corners
                if (ok && N && W && !roundOk(x, y, R, RR)) ok = false;
                if (ok && N && E && !roundOk(15 - x, y, R, RR)) ok = false;
                if (ok && S && W && !roundOk(x, 15 - y, R, RR)) ok = false;
                if (ok && S && E && !roundOk(15 - x, 15 - y, R, RR)) ok = false;
                // rounded inner corners
                if (ok && NW && !N && !W && Math.hypot(x + 0.5, y + 0.5) < R + 0.5) ok = false;
                if (ok && NE && !N && !E && Math.hypot(15.5 - x, y + 0.5) < R + 0.5) ok = false;
                if (ok && SW && !S && !W && Math.hypot(x + 0.5, 15.5 - y) < R + 0.5) ok = false;
                if (ok && SE && !S && !E && Math.hypot(15.5 - x, 15.5 - y) < R + 0.5) ok = false;
                in[y][x] = ok;
            }
        }
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int[][] d4 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean edgeIn = false, edgeOut = false;
                for (int[] d : d4) {
                    int nx = x + d[0], ny = y + d[1];
                    boolean nIn = (nx < 0 || ny < 0 || nx > 15 || ny > 15) ? true : in[ny][nx];
                    if (in[y][x] && !nIn) edgeIn = true;
                    if (!in[y][x] && nIn) edgeOut = true;
                }
                int argb;
                if (in[y][x]) {
                    argb = fill.getRGB(x, y);
                    if (edgeIn && rim != null) argb = rim.getRGB();
                } else {
                    argb = land.getRGB(x, y);
                    if (edgeOut && shadowAlpha > 0) {
                        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
                        int k = 255 - shadowAlpha;
                        argb = (255 << 24) | ((r * k / 255) << 16) | ((g * k / 255) << 8) | (b * k / 255);
                    }
                }
                out.setRGB(x, y, argb);
            }
        }
        return out;
    }

    // True if (x, y) is inside the rounded outer corner (corner is at the top-left).
    private boolean roundOk(int x, int y, int r, int rr) {
        if (x >= r + rr || y >= r + rr) return true;
        double cx = r + rr, cy = r + rr;
        return Math.hypot(x - cx, y - cy) <= rr + 0.5;
    }

    // Green tree: 64x64 picture over 4x4 tiles. Only the trunk (bottom middle) blocks the player.
    private void addSwampTree(String treeSheet, int col, int row) {
        BufferedImage img = stitch2x2(treeSheet);
        if (img == null) return;
        makeCustomProp(img, col, row, 16, true, false, true);
        Prop p = props.get(props.size() - 1);
        trunkOnly(p);
    }

    // Twisted dead tree from ruined1.png, shrunk to 3x3 tiles. Only the trunk blocks the player.
    private void addDeadTree(int col, int row) {
        BufferedImage img = stitchGrid(ruinedSheet, 32, 156, 3, 3);
        if (img == null) return;
        makeCustomProp(halve(img), col, row, 16, true, false, true);
        trunkOnly(props.get(props.size() - 1));
    }

    // Weed/tall plant from ruined1.png (cell cx, cy), drawn at 1.5 tiles, walk-through.
    private void addWeed(int cx, int cy, int col, int row) {
        if (ruinedSheet == null) return;
        int x = cx * 32, y = cy * 32;
        if (x + 32 > ruinedSheet.getWidth() || y + 32 > ruinedSheet.getHeight()) return;
        makeCustomProp(scaleNearest(ruinedSheet.getSubimage(x, y, 32, 32), 0.75), col, row, 16, false, false, true);
    }

    // Trash from Junkyard_1.png (32px cells, 24 per row), drawn at 3/4 size (1 cell = 1.5 tiles). Solid.
    private void addJunkSmall(int startIdx, int cols, int rows, int col, int row, boolean solid) {
        java.util.List<BufferedImage> list = tilesets.get("junkyard");
        if (list == null || list.isEmpty()) return;
        BufferedImage sheet = new BufferedImage(24 * 32, ((list.size() + 23) / 24) * 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        for (int i = 0; i < list.size(); i++) {
            g.drawImage(list.get(i), (i % 24) * 32, (i / 24) * 32, null);
        }
        g.dispose();
        BufferedImage img = stitchGrid(sheet, 32, startIdx, cols, rows);
        if (img != null) makeCustomProp(scaleNearest(img, 0.75), col, row, 16, solid, false, true);
    }

    // Resizes a picture with hard pixel edges (no blur).
    private BufferedImage scaleNearest(BufferedImage src, double f) {
        int w = Math.max(1, (int) Math.round(src.getWidth() * f));
        int h = Math.max(1, (int) Math.round(src.getHeight() * f));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                out.setRGB(x, y, src.getRGB(Math.min(src.getWidth() - 1, (int) (x / f)),
                        Math.min(src.getHeight() - 1, (int) (y / f))));
        return out;
    }

    // Keeps only the bottom row's middle cells solid (the trunk), so you can walk next to a tree.
    private void trunkOnly(Prop p) {
        int rows = p.solidCells.length, cols = p.solidCells[0].length;
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                p.solidCells[r][c] = (r == rows - 1) && (c >= (cols - 1) / 2 && c <= cols / 2);
    }

    // Shrinks a picture to half size (32px art -> 16px), keeping the more solid pixel.
    private BufferedImage halve(BufferedImage src) {
        int w = Math.max(1, src.getWidth() / 2), h = Math.max(1, src.getHeight() / 2);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int best = 0;
                int bestA = -1;
                for (int dy = 0; dy < 2; dy++) {
                    for (int dx = 0; dx < 2; dx++) {
                        int p = src.getRGB(Math.min(src.getWidth() - 1, x * 2 + dx), Math.min(src.getHeight() - 1, y * 2 + dy));
                        int a = (p >>> 24) & 0xFF;
                        if (a > bestA) { bestA = a; best = p; }
                    }
                }
                out.setRGB(x, y, best);
            }
        }
        return out;
    }

    // Multiplies each colour channel (used to make the grass a bit muddier).
    private BufferedImage multiply(BufferedImage src, float rm, float gm, float bm) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int p = src.getRGB(x, y);
                int a = (p >>> 24) & 0xFF;
                int r = Math.min(255, (int) (((p >> 16) & 0xFF) * rm));
                int g = Math.min(255, (int) (((p >> 8) & 0xFF) * gm));
                int b = Math.min(255, (int) ((p & 0xFF) * bm));
                out.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return out;
    }

    // Turns blue water into sickly toxic green water.
    private BufferedImage toxic(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int p = src.getRGB(x, y);
                int a = (p >>> 24) & 0xFF;
                float l = 0.3f * ((p >> 16) & 0xFF) + 0.59f * ((p >> 8) & 0xFF) + 0.11f * (p & 0xFF);
                int r = Math.min(255, (int) (l * 0.80f));
                int g = Math.min(255, (int) (l * 1.05f));
                int b = Math.min(255, (int) (l * 0.30f));
                out.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return out;
    }

    // Cuts a cols x rows piece out of a 32px tileset (sheetCols = tiles per row in the PNG)
    // and draws it over 2 map tiles per 32px cell. Used for waters.png and PropsTileset.png.
    private void addSheetProp(String nick, int sheetCols, int startIdx, int cols, int rows,
                              int mapCol, int mapRow, boolean solid) {
        java.util.List<BufferedImage> list = tilesets.get(nick);
        if (list == null || list.isEmpty()) return;
        int sheetRows = (list.size() + sheetCols - 1) / sheetCols;
        BufferedImage sheet = new BufferedImage(sheetCols * 32, sheetRows * 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        for (int i = 0; i < list.size(); i++) {
            g.drawImage(list.get(i), (i % sheetCols) * 32, (i / sheetCols) * 32, null);
        }
        g.dispose();
        BufferedImage img = stitchGrid(sheet, 32, startIdx, cols, rows);
        if (img != null) makeCustomProp(img, mapCol, mapRow, 16, solid, false, true);
    }

    private void addTree2x2(String treeSheet, int col, int row, boolean solid) {
        BufferedImage img = stitch2x2(treeSheet);
        if (img != null) makeCustomProp(img, col, row, 32, solid, false, true);
    }

    private void addRuined32Prop(int startIdx, int cols, int rows, int mapCol, int mapRow, boolean solid) {
        BufferedImage img = stitchGrid(ruinedSheet, 32, startIdx, cols, rows);
        if (img != null) makeCustomProp(img, mapCol, mapRow, 32, solid, false, true);
    }

    private void addJunk32Prop(int startIdx, int cols, int rows, int mapCol, int mapRow, boolean solid) {
        java.util.List<BufferedImage> list = tilesets.get("junkyard");
        if (list == null || list.isEmpty()) return;
        BufferedImage sheet = new BufferedImage(24 * 32, 24 * 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        for (int i = 0; i < list.size(); i++) {
            g.drawImage(list.get(i), (i % 24) * 32, (i / 24) * 32, null);
        }
        g.dispose();
        BufferedImage img = stitchGrid(sheet, 32, startIdx, cols, rows);
        if (img != null) makeCustomProp(img, mapCol, mapRow, 32, solid, false, true);
    }

    private BufferedImage stitch2x2(String sheetName) {
        java.util.List<BufferedImage> list = tilesets.get(sheetName);
        if (list == null || list.size() < 4) return null;
        BufferedImage out = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(list.get(0), 0, 0, null);
        g.drawImage(list.get(1), 32, 0, null);
        g.drawImage(list.get(2), 0, 32, null);
        g.drawImage(list.get(3), 32, 32, null);
        g.dispose();
        return out;
    }

    private BufferedImage stitchGrid(BufferedImage sheet, int cellPx, int startIdx, int cols, int rows) {
        if (sheet == null) return null;
        int sheetCols = Math.max(1, sheet.getWidth() / cellPx);
        BufferedImage out = new BufferedImage(cols * cellPx, rows * cellPx, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int idx = startIdx + r * sheetCols + c;
                int sx = (idx % sheetCols) * cellPx;
                int sy = (idx / sheetCols) * cellPx;
                if (sx + cellPx <= sheet.getWidth() && sy + cellPx <= sheet.getHeight()) {
                    g.drawImage(sheet.getSubimage(sx, sy, cellPx, cellPx), c * cellPx, r * cellPx, null);
                }
            }
        }
        g.dispose();
        return out;
    }

    private void makeCustomProp(BufferedImage img, int col, int row, int cellPx, boolean solid, boolean townOnly, boolean forestOnly) {
        Prop p = new Prop();
        p.img = img;
        p.col = col;
        p.row = row;
        p.cellPx = cellPx;
        p.townOnly = townOnly;
        p.forestOnly = forestOnly;
        int cw = (img.getWidth() + cellPx - 1) / cellPx;
        int ch = (img.getHeight() + cellPx - 1) / cellPx;
        p.solidCells = new boolean[ch][cw];
        if (solid) {
            for (int r = 0; r < ch; r++) {
                for (int c = 0; c < cw; c++) {
                    int opaque = 0;
                    for (int y = r * cellPx; y < Math.min(img.getHeight(), r * cellPx + cellPx); y++)
                        for (int x = c * cellPx; x < Math.min(img.getWidth(), c * cellPx + cellPx); x++)
                            if (((img.getRGB(x, y) >>> 24) & 0xFF) > 40) opaque++;
                    p.solidCells[r][c] = opaque > (cellPx * cellPx) / 4;
                }
            }
        }
        props.add(p);
    }

    private BufferedImage stack(BufferedImage top, BufferedImage bottom) {
        BufferedImage out = new BufferedImage(16, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(top, 0, 0, null);
        g.drawImage(bottom, 0, 16, null);
        g.dispose();
        return out;
    }

    private void addBarrel(int col, int row) {
        if (!isGround(col, row) || !isGround(col, row + 1)) {
            return;
        }
        barrels.add(new int[]{col, row, barrels.size()});
    }

    private boolean isGround(int col, int row) {
        if (map == null || col < 0 || row < 0 || col >= worldCols || row >= worldRows) return false;
        int n = map[row][col];
        return n >= 0 && n <= 2;
    }

    private boolean barrelsOn() {
        return currentMapPath != null && currentMapPath.equals(BARREL_MAP);
    }

    private java.util.Map<String, java.nio.file.Path> pngIndex;

    private BufferedImage findImage(String fileName) {
        String[] folders = {
                "/PostApocalypse AssetPack/Tiles/",
                "/PostApocalypse AssetPack/Tiles/Buildings/",
                "/PostApocalypse AssetPack/"
        };
        for (String dir : folders) {
            try {
                InputStream in = getClass().getResourceAsStream(dir + fileName);
                if (in != null) {
                    BufferedImage img = ImageIO.read(in);
                    in.close();
                    System.out.println("Found " + fileName + " in " + dir);
                    return img;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        try {
            if (pngIndex == null) {
                pngIndex = new java.util.HashMap<>();
                java.net.URL root = getClass().getResource("/");
                if (root != null && "file".equals(root.getProtocol())) {
                    java.nio.file.Path start = java.nio.file.Paths.get(root.toURI());
                    try (java.util.stream.Stream<java.nio.file.Path> walk = java.nio.file.Files.walk(start)) {
                        walk.filter(p -> p.toString().toLowerCase().endsWith(".png"))
                                .forEach(p -> pngIndex.putIfAbsent(p.getFileName().toString().toLowerCase(), p));
                    }
                }
            }
            java.nio.file.Path hit = pngIndex.get(fileName.toLowerCase());
            if (hit != null) {
                System.out.println("Found " + fileName + " at " + hit);
                return ImageIO.read(hit.toFile());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println("COULD NOT FIND " + fileName + " in the project's resources.");
        return null;
    }

    private void addHouse(String fileName, int col, int row) {
        BufferedImage img = findImage(fileName);
        if (img == null) {
            img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
            Graphics2D pg = img.createGraphics();
            pg.setColor(new Color(90, 90, 90));
            pg.fillRect(8, 8, 112, 112);
            pg.setColor(Color.RED);
            pg.drawRect(8, 8, 111, 111);
            pg.setColor(Color.WHITE);
            pg.setFont(new Font("Arial", Font.PLAIN, 9));
            pg.drawString("MISSING:", 14, 50);
            pg.drawString(fileName.replace("spr_old_", ""), 14, 64);
            pg.dispose();
        }
        makeCustomProp(img, col, row, 16, true, true, false);
    }

    private void addPiece(int cx, int cy, int cw, int ch, int col, int row, boolean solid, boolean townOnly, boolean forestOnly) {
        if (ruinedSheet == null) return;
        int x = cx * 32, y = cy * 32;
        int w = Math.min(cw * 32, ruinedSheet.getWidth() - x);
        int h = Math.min(ch * 32, ruinedSheet.getHeight() - y);
        if (w <= 0 || h <= 0) return;
        makeCustomProp(ruinedSheet.getSubimage(x, y, w, h), col, row, 16, solid, townOnly, forestOnly);
    }

    private boolean isPropActive(Prop p) {
        if (currentMapPath == null) return false;
        if (p.townOnly) return currentMapPath.endsWith("RuinedTown.txt");
        if (p.forestOnly) return currentMapPath.endsWith("TheSwamp.txt");
        return false;
    }

    private boolean anyPropsActive() {
        return currentMapPath != null &&
                (currentMapPath.endsWith("RuinedTown.txt") || currentMapPath.endsWith("TheSwamp.txt"));
    }

    private BufferedImage onTop(BufferedImage top, BufferedImage under) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int p = top.getRGB(x, y);
                int u = under.getRGB(x, y);
                int a = (p >>> 24) & 0xFF;
                int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;

                boolean nearBlack = (a == 255 && r + g + b <= 15);
                boolean nearWhite = (a == 255 && r >= 242 && g >= 242 && b >= 242);

                if (a == 0 || nearBlack || nearWhite) {
                    out.setRGB(x, y, u);
                } else if (a < 255) {
                    int ur = (u >> 16) & 0xFF, ug = (u >> 8) & 0xFF, ub = u & 0xFF;
                    int nr = (r * a + ur * (255 - a)) / 255;
                    int ng = (g * a + ug * (255 - a)) / 255;
                    int nb = (b * a + ub * (255 - a)) / 255;
                    out.setRGB(x, y, (255 << 24) | (nr << 16) | (ng << 8) | nb);
                } else {
                    out.setRGB(x, y, p);
                }
            }
        }
        return out;
    }

    // ===== LOADING =====

    private void add(String nickname, String path) {
        addSlice(nickname, path, 16);
    }

    private void add32(String nickname, String path) {
        addSlice(nickname, path, 32);
    }

    private void addSlice(String nickname, String path, int size) {
        java.util.List<BufferedImage> list = new java.util.ArrayList<>();
        try {
            InputStream in = getClass().getResourceAsStream(path);
            if (in == null) {
                System.out.println("Could not find tileset '" + nickname + "' at " + path);
                tilesets.put(nickname, list);
                return;
            }
            BufferedImage sheet = ImageIO.read(in);
            in.close();
            int cols = sheet.getWidth() / size;
            int rows = sheet.getHeight() / size;
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    list.add(sheet.getSubimage(c * size, r * size, size, size));
        } catch (Exception e) {
            System.out.println("Could not load tileset '" + nickname + "' from " + path);
        }
        tilesets.put(nickname, list);
    }

    private BufferedImage image(String nickname, int number) {
        java.util.List<BufferedImage> list = tilesets.get(nickname);
        if (list == null || list.isEmpty()) {
            throw new RuntimeException("Tileset '" + nickname + "' is missing or empty");
        }
        int safeIndex = Math.max(0, Math.min(number, list.size() - 1));
        return list.get(safeIndex);
    }

    private Tile tile(String nickname, int number)  { return new Tile(image(nickname, number), false); }
    private Tile solid(String nickname, int number) { return new Tile(image(nickname, number), true); }

    public void loadMap(String path) {
        try {
            InputStream stream = getClass().getResourceAsStream(path);
            if (stream == null) throw new FileNotFoundException("Map resource not found: " + path);
            BufferedReader br = new BufferedReader(new InputStreamReader(stream));
            java.util.List<String[]> lines = new java.util.ArrayList<>();
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) lines.add(line.trim().split("\\s+"));
            }
            br.close();

            if (lines.isEmpty()) throw new IOException("Map is empty: " + path);
            worldRows = lines.size();
            worldCols = lines.get(0).length;
            map = new int[worldRows][worldCols];
            for (int row = 0; row < worldRows; row++) {
                if (lines.get(row).length != worldCols)
                    throw new IOException("Map rows have different widths: " + path + " (row " + row + ")");
                for (int col = 0; col < worldCols; col++)
                    map[row][col] = Integer.parseInt(lines.get(row)[col]);
            }
            currentMapPath = path;
            System.out.println("Loaded map " + path + " (" + worldCols + " x " + worldRows + " tiles)");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ===== COLLISION =====

    public int worldWidthPx()  { return worldCols * gp.tileSize; }
    public int worldHeightPx() { return worldRows * gp.tileSize; }

    public boolean isSolidTile(int col, int row) {
        if (map == null || col < 0 || row < 0 || col >= worldCols || row >= worldRows) return true;

        if (barrelsAreSolid && barrelsOn()) {
            for (int[] b : barrels) {
                if (b[0] == col && b[1] + 1 == row) return true;
            }
        }

        if (anyPropsActive()) {
            for (Prop p : props) {
                if (!isPropActive(p)) continue;
                int scale = Math.max(1, p.cellPx / 16);
                int r = (row - p.row) / scale;
                int c = (col - p.col) / scale;
                if (r >= 0 && r < p.solidCells.length && c >= 0 && c < p.solidCells[0].length
                        && p.solidCells[r][c]) return true;
            }
        }

        int n = map[row][col];
        if (n < 0 || n >= palette.length || palette[n] == null) return false;
        return palette[n].collision;
    }

    // True if this map tile is toxic water (map numbers 104-359). Handy for dash/knockback code.
    public boolean isWaterTile(int col, int row) {
        if (map == null || col < 0 || row < 0 || col >= worldCols || row >= worldRows) return false;
        return map[row][col] >= 104 && map[row][col] <= 359;
    }

    public boolean isSolid(int px, int py, int w, int h) {
        if (px < 0 || py < 0) return true;
        int ts = gp.tileSize;
        int c1 = px / ts, c2 = (px + w - 1) / ts;
        int r1 = py / ts, r2 = (py + h - 1) / ts;
        for (int r = r1; r <= r2; r++)
            for (int c = c1; c <= c2; c++)
                if (isSolidTile(c, r)) return true;
        return false;
    }

    // ===== DRAWING =====

    public void draw(Graphics2D g2) {
        if (map == null) return;
        int ts = gp.tileSize;
        int camX = gp.Player.camX, camY = gp.Player.camY;

        int startCol = Math.max(0, camX / ts);
        int endCol   = Math.min(worldCols - 1, (camX + gp.screenWidth) / ts);
        int startRow = Math.max(0, camY / ts);
        int endRow   = Math.min(worldRows - 1, (camY + gp.screenHeight) / ts);

        for (int row = startRow; row <= endRow; row++) {
            for (int col = startCol; col <= endCol; col++) {
                int n = map[row][col];
                if (n < 0 || n >= palette.length || palette[n] == null) continue;
                g2.drawImage(palette[n].image, col * ts - camX, row * ts - camY, ts, ts, null);
            }
        }

        if (anyPropsActive()) {
            for (Prop p : props) {
                if (!isPropActive(p)) continue;
                int sx = p.col * ts - camX;
                int sy = p.row * ts - camY;
                int dw = p.img.getWidth() * ts / p.cellPx;
                int dh = p.img.getHeight() * ts / p.cellPx;
                if (sx + dw < 0 || sx > gp.screenWidth || sy + dh < 0 || sy > gp.screenHeight) continue;
                g2.drawImage(p.img, sx, sy, dw, dh, null);
            }
        }

        if (barrelsOn() && barrelFrames[0] != null) {
            long tick = System.currentTimeMillis() / 150;
            for (int[] b : barrels) {
                int sx = b[0] * ts - camX;
                int sy = b[1] * ts - camY;
                int dw = ts;
                int dh = ts * 2;
                if (sx + dw < 0 || sx > gp.screenWidth || sy + dh < 0 || sy > gp.screenHeight) continue;
                int frame = (int) ((tick + b[2]) % 4);
                g2.drawImage(barrelFrames[frame], sx, sy, dw, dh, null);
            }
        }
    }
}