package com.dierks.homecraft.games.clubhouse;

/** The parts of the great house the hiding places are spread over (plan 20), and the smallest area each one is in. */
enum HideRoom {

    FRONT("by the front door", HideArea.CLUBHOUSE),
    BAR("at the bar", HideArea.CLUBHOUSE),
    FIRESIDE("by the fire", HideArea.CLUBHOUSE),
    DINING("in the dining room", HideArea.CLUBHOUSE),
    LEAVES("in the hanging leaves", HideArea.CLUBHOUSE),
    LIBRARY("in the library", HideArea.CLUBHOUSE),
    GALLERY("in the Trophy Gallery", HideArea.CLUBHOUSE),
    BRIDGE("on the bridge", HideArea.CLUBHOUSE),
    SKYWALK("on the skywalk", HideArea.CLUBHOUSE),
    GREEN("on the putting green", HideArea.KIDS),
    ROSE("in the Rose Corner", HideArea.KIDS),
    DEN("in the star den", HideArea.KIDS),
    ARCADE("in the Arcade Room", HideArea.KIDS),
    TOYS("among the Arcade Room's toys", HideArea.KIDS),
    PARTY("in the Party Room", HideArea.PARTY),
    GARDEN("on the garden path", HideArea.PARTY),
    MINI("in the Mini World", HideArea.PARTY);

    final String where;
    final HideArea area;

    HideRoom(String where, HideArea area) {
        this.where = where;
        this.area = area;
    }
}
