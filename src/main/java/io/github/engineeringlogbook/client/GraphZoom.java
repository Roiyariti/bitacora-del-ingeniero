package io.github.engineeringlogbook.client;
/** Stable cursor-centered zoom and semantic detail thresholds. */
final class GraphZoom {
    static final double MIN=.10,MAX=3.0;
    static double wheel(double old,double steps){return Math.max(MIN,Math.min(MAX,old*Math.pow(1.20,steps)));}
    static double anchor(double cursor,double pan,double old,double next){return cursor-(cursor-pan)*next/old;}
    static boolean detail(double zoom){return zoom>=.76;}
    // Keep small text at one logical pixel per glyph pixel instead of downsampling.
    static double textScale(double zoom){return Math.max(.95,Math.min(1.55,zoom));}
    private GraphZoom(){}
}
