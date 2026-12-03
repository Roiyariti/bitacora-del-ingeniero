package io.github.engineeringlogbook.client;
/** Stable cursor-centered zoom and semantic detail thresholds. */
final class GraphZoom {
    static final double MIN=.10,MAX=3.0;
    static double wheel(double old,double steps){if(!Double.isFinite(old)||old<=0)old=1;if(!Double.isFinite(steps))return Math.max(MIN,Math.min(MAX,old));return Math.max(MIN,Math.min(MAX,old*Math.pow(1.20,steps)));}
    static double anchor(double cursor,double pan,double old,double next){if(!Double.isFinite(cursor))return Double.isFinite(pan)?pan:0;if(!Double.isFinite(pan))pan=0;if(!Double.isFinite(old)||old<=0||!Double.isFinite(next)||next<=0)return pan;double result=cursor-(cursor-pan)*next/old;return Double.isFinite(result)?result:pan;}
    static int pixel(double position){return (int)Math.floor(position);}
    static int coordinate(int origin,double pan,int point,double zoom){return origin+pixel(pan)+pixel(point*zoom);}
    static boolean detail(double zoom){return zoom>=.90;}
    // Keep small text at one logical pixel per glyph pixel instead of downsampling.
    static double textScale(double zoom){return Math.max(.95,Math.min(1.55,zoom));}
    private GraphZoom(){}
}
