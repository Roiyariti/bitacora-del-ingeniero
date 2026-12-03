package io.github.engineeringlogbook.client;

import net.minecraft.client.gui.GuiGraphics;
import static io.github.engineeringlogbook.client.BookPalette.*;

/** Pixel-aligned book chrome, shared by all engineering screens. */
final class BookSkin {
    private static void rect(GuiGraphics g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(x,y,x+w,y+h,c);}
    // Stepped corners retain the native Minecraft pixel language rather than smooth vectors.
    private static void cut(GuiGraphics g,int x,int y,int w,int h,int c){
        if(w<5||h<5){rect(g,x,y,w,h,c);return;}
        rect(g,x+2,y,w-4,1,c);rect(g,x+1,y+1,w-2,1,c);rect(g,x,y+2,w,h-4,c);
        rect(g,x+1,y+h-2,w-2,1,c);rect(g,x+2,y+h-1,w-4,1,c);
    }
    private static void framed(GuiGraphics g,int x,int y,int w,int h,int border,int fill){cut(g,x,y,w,h,border);cut(g,x+1,y+1,w-2,h-2,fill);}
    static void draw(GuiGraphics g,int w,int h,int spine,int inset,boolean sheet){
        rect(g,0,0,w,h,0xff28221e);
        if(w<28||h<28)return;
        if(sheet){cut(g,5,6,w-10,h-9,0xff181511);framed(g,4,4,w-8,h-9,EDGE,PAPER);rect(g,9,h-8,w-18,1,RULE);return;}
        cut(g,2,3,w-4,h-5,0xff231712);
        framed(g,3,3,w-6,h-7,0xff38251d,LEATHER);
        framed(g,5,5,w-10,h-11,0xff97683e,0xff714837);
        // Paper stack and subtle edge wear, never under the widgets.
        framed(g,7,6,w-14,h-14,0xffa17a51,0xffd8bd91);
        rect(g,9,h-11,w-18,1,0xffb18a59);rect(g,9,h-13,w-18,1,0xffebd4ae);
        framed(g,8,7,w-16,h-20,0xffc5a578,PAPER);
        for(int x=13;x<w-13;x+=15){rect(g,x,4,3,1,0xffa97a52);rect(g,x,h-6,3,1,0xffa97a52);}
        for(int y=14;y<h-15;y+=15){rect(g,4,y,1,3,0xffa97a52);rect(g,w-5,y,1,3,0xffa97a52);}
        // The gutter is deliberately narrow; the canvas is a continuous fold-out page.
        if(spine>inset+7&&spine<w-inset-7){rect(g,spine-1,8,1,h-23,0xffd5bd98);rect(g,spine,8,1,h-23,0xffe6d2b0);}
        for(int x:new int[]{4,w-10})for(int y:new int[]{4,h-12}){rect(g,x,y,6,2,BRASS);rect(g,x,y,2,6,BRASS);rect(g,x,y,2,1,0xffe6c68c);}
        // Ribbon and clasp sit in the non-interactive binding margins.
        rect(g,w/2-4,h-7,8,5,0xff8e622f);rect(g,w/2-3,h-7,6,3,BRASS);
    }
    /** Small brass gear drawn in GUI pixels; independent of installed resource packs. */
    static void emblem(GuiGraphics g,int x,int y){
        rect(g,x+3,y,4,10,0xff875724);rect(g,x,y+3,10,4,0xff875724);
        rect(g,x+1,y+1,8,8,0xffa87532);rect(g,x+2,y+2,6,6,0xffdfb66b);
        rect(g,x+4,y+1,2,2,0xffedcf92);rect(g,x+3,y+3,4,4,0xff91612e);rect(g,x+4,y+4,2,2,PAPER);
    }
    static void heading(GuiGraphics g,int x,int y,int w,int h){rect(g,x,y,w,h,PAPER);rect(g,x,y+h-1,w,1,RULE);rect(g,x,y+2,2,h-4,BRASS);}
    static void panel(GuiGraphics g,int x,int y,int w,int h,int paper){framed(g,x,y,w,h,EDGE,GraphVisual.mix(PANEL,paper,14));}
    static void rule(GuiGraphics g,int x,int y,int end){rect(g,x+1,y,end-x-2,1,RULE);}
    static void control(GuiGraphics g,int x,int y,int w,int h,int paper,int edge,boolean focus,boolean bookmark){
        boolean tinted=paper==0xffbbcead||paper==0xffc1d1ae||paper==SELECT;int bg=tinted?SELECT:focus?HOVER:GraphVisual.mix(PANEL,paper,paper==0xffc9bda5||paper==0xffd4c29f?55:20);
        framed(g,x,y,w,h,tinted?BLUE:focus?BRASS:EDGE,bg);
        if(bookmark)rect(g,x+2,y+h-2,w-4,1,BRASS);
    }
    static void listRow(GuiGraphics g,int x,int y,int w,int h,boolean selected,boolean hovered,boolean alternate){
        if(selected){cut(g,x,y,w,h,SELECT);rect(g,x,y+2,2,h-4,BLUE);}else if(hovered){cut(g,x,y,w,h,HOVER);rect(g,x,y+2,1,h-4,BRASS);}else if(alternate)rect(g,x+1,y+1,w-2,h-2,0x087d5432);
    }
    static void node(GuiGraphics g,int x,int y,int w,int h,int border,int paper,boolean chosen){
        if(w>=45&&h>=24)cut(g,x+1,y+2,w,h,SHADOW);
        framed(g,x,y,w,h,chosen?0xffad7737:GraphVisual.mix(border,EDGE,50),paper);
        if(w>8&&h>8){rect(g,x+2,y+3,chosen?2:1,h-6,chosen?BRASS:GraphVisual.mix(border,EDGE,20));if(chosen&&w>=28)rect(g,x+4,y+2,w-8,1,0xffd7b27a);}
    }
    static int bookmarkColor(String key){
        if(key.equals("Ruta de fabricación"))return 0xff8a633e;
        if(key.equals("Nodos")||key.equals("Taller"))return BLUE;
        if(key.equals("Recursos"))return 0xff52755a;
        if(key.startsWith("Índice")||key.equals("Productos"))return 0xff875d41;
        if(key.startsWith("Detalle")||key.equals("Planos"))return 0xff81565b;
        if(key.startsWith("Útiles")||key.equals("Añadir hojas"))return 0xff4c6685;
        return 0xff52755a;
    }
    static void bookmark(GuiGraphics g,int x,int y,int w,int h,int color,float hover,boolean selected){
        int rise=Math.round(hover*2),yy=y-rise,body=h+rise;
        int cloth=selected?color:GraphVisual.mix(color,LEATHER,12),dark=GraphVisual.mix(cloth,0xff30251e,40);
        cut(g,x,yy,w,body-2,dark);cut(g,x+1,yy+1,w-2,body-3,cloth);
        // A small cloth notch instead of a large triangular decoration.
        int mid=x+w/2;rect(g,x+2,yy+body-2,w-4,1,cloth);rect(g,x+3,yy+body-1,Math.max(1,mid-x-5),1,cloth);rect(g,mid+2,yy+body-1,Math.max(1,x+w-mid-5),1,cloth);
        rect(g,mid-1,yy+body-3,2,1,PAPER);rect(g,mid-2,yy+body-2,4,1,PAPER);rect(g,mid-3,yy+body-1,6,1,PAPER);
        for(int sy=yy+4;sy<yy+body-4;sy+=3){rect(g,x+2,sy,1,1,GraphVisual.mix(cloth,0xffffe5b6,35));rect(g,x+w-3,sy,1,1,GraphVisual.mix(cloth,0xffffe5b6,35));}
        rect(g,x+3,yy+2,w-6,1,GraphVisual.mix(cloth,0xffffe5b6,42));
        if(selected)rect(g,x+4,yy+body-4,w-8,1,0xffe7c68d);
    }
    static void scrollbar(GuiGraphics g,int x,int y,int height,int first,int visible,int total){
        if(height<4||visible<1||total<=visible)return;
        int thumb=Math.min(height,Math.max(6,(int)((long)height*visible/total)));
        int at=(int)((long)(height-thumb)*Math.max(0,Math.min(total-visible,first))/(total-visible));
        rect(g,x,y,2,height,BookPalette.RULE);rect(g,x,y+at,2,thumb,BookPalette.BLUE);
    }
    static void tool(GuiGraphics g,int x,int y,int w,int h,boolean hover,boolean selected,boolean danger){
        int edge=selected?BLUE:hover?BRASS:danger?0xffbd9882:RULE;
        framed(g,x,y,w,h,edge,selected?SELECT:hover?HOVER:PANEL);
    }
    static void recipeSlot(GuiGraphics g,int x,int y,int w,int h,boolean output,boolean chance){
        framed(g,x,y,w,h,output?BRASS:chance?BLUE:EDGE,output?0xffefdbb6:chance?SELECT:0xfff1e2c9);
        rect(g,x+2,y+2,w-4,1,0xfffcf3e3);
    }
    static void recipeArrow(GuiGraphics g,int x,int y,int w,int h){
        int cy=y+h/2,head=Math.max(3,Math.min(6,h/2));rect(g,x+1,cy-1,Math.max(1,w-head-2),3,BLUE);
        for(int i=0;i<head;i++)rect(g,x+w-head-1+i,cy-head+i,1,2*(head-i)+1,BLUE);
    }
    static int processInk(int color){int r=(color>>>16)&255,g=(color>>>8)&255,b=color&255;int max=Math.max(r,Math.max(g,b));if(max>145){r=r*145/max;g=g*145/max;b=b*145/max;}return 0xff000000|(r<<16)|(g<<8)|b;}
    private BookSkin(){}
}
