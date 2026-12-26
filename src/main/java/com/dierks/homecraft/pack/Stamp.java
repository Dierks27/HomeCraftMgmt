package com.dierks.homecraft.pack;

/**
 * A small picture on cloth, drawn as rows of letters, a letter a dot (two dots to a pixel): the star on a back, the horse on a
 * T-shirt. A space is nothing.
 */
record Stamp(String keys, int[] colours, String... rows) {

    /** Its colour at (x, y) of a side, its own middle at (cx, cy), in the skin's pixels, or {@link SkinCanvas#KEEP}. */
    int at(double x, double y, double cx, double cy) {
        int col = (int) Math.floor((x - cx) * SkinCanvas.K + rows[0].length() / 2.0);
        int row = (int) Math.floor((y - cy) * SkinCanvas.K + rows.length / 2.0);
        if (row < 0 || row >= rows.length || col < 0 || col >= rows[row].length()) {
            return SkinCanvas.KEEP;
        }
        int k = keys.indexOf(rows[row].charAt(col));
        return k < 0 ? SkinCanvas.KEEP : colours[k];
    }

    /** The stamp where it is, else {@code other}. */
    int on(double x, double y, double cx, double cy, int other) {
        int c = at(x, y, cx, cy);
        return c == SkinCanvas.KEEP ? other : c;
    }
}
