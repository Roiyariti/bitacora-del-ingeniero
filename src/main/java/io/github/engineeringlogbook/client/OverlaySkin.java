package io.github.engineeringlogbook.client;

import net.minecraft.client.gui.GuiGraphics;

/** Shared visual surface for workshop overlays. No input or simulation state. */
final class OverlaySkin {
    static final int INK=0xffedf0e8, MUTED=0xffb5c7c4, GOLD=0xfff4d49a, GREEN=0xff83bc91;
    private static void r(GuiGraphics g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(x,y,x+w,y+h,c);}
    static void frame(GuiGraphics g,int x,int y,int w,int h,int header){
        r(g,x+2,y+3,w,h,0x6631261d);r(g,x-1,y-1,w+2,h+2,0xff92734b);r(g,x,y,w,h,BookPalette.DARK);
        r(g,x+1,y+1,w-2,header-1,BookPalette.DARK_HEAD);r(g,x+1,y+header,w-2,1,0xffa58b59);
        r(g,x+1,y+1,w-2,1,0xff9b795b);r(g,x+1,y+h-2,w-2,1,0xff2c211c);
    }
    static void row(GuiGraphics g,int x,int y,int w,int h,boolean hover,boolean selected,boolean alternate){
        r(g,x,y,w,h,selected?0xff4d6252:hover?0xff5e4c3b:alternate?0xff45372d:0xff493b30);
        if(selected||hover)r(g,x,y,2,h,selected?GREEN:0xffbca674);
    }
    static void button(GuiGraphics g,int x,int y,int w,int h,boolean hover){
        r(g,x,y,w,h,0xff967955);r(g,x+1,y+1,w-2,h-2,hover?0xff70553f:0xff574333);r(g,x+1,y+h-2,w-2,1,0xff34271f);
    }
    static void gauge(GuiGraphics g,int x,int y,int w,int h,double fraction,int color){
        double f=Double.isFinite(fraction)?Math.max(0,Math.min(1,fraction)):0;
        r(g,x,y,w,h,0xff271e19);r(g,x+1,y+1,(int)Math.round(Math.max(0,w-2)*f),Math.max(1,h-2),color);
    }
    private OverlaySkin(){}
}
