package io.github.engineeringlogbook.client;

import net.minecraft.client.gui.GuiGraphics;

/** Original pixel-art book chrome; no third-party art or rendering dependencies. */
final class BookSkin {
    private static void rect(GuiGraphics g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(x,y,x+w,y+h,c);}
    static void draw(GuiGraphics g,int w,int h,int spine,int inset,boolean sheet){
        rect(g,0,0,w,h,0xff262522);
        // Folded leather grain, discreet shadows and brass binding corners.
        for(int y=0;y<h;y+=4)rect(g,0,y,w,1,0xff2c2925);
        if(sheet){
            // A loose unfolded engineering sheet rather than another book cover.
            rect(g,5,6,w-10,h-8,0xff1b1712);
            rect(g,4,4,w-8,h-9,0xffae8a52);
            rect(g,6,5,w-12,h-12,0xffe2c591);
            rect(g,7,6,w-14,h-14,0xfff0e4c9);
            rect(g,8,7,w-16,1,0xfff8e8c5);
            rect(g,8,h-10,w-16,1,0xffcfac71);
            for(int i=0;i<5;i++)rect(g,w-8-i,6+i,i+1,1,0xffc8a56e);
            return;
        }
        // Book cover, leather edges and a stepped stack of paper.
        rect(g,4,4,w-8,h-6,0xff17130f);
        rect(g,3,3,w-6,h-7,0xff41312b);
        rect(g,5,5,w-10,h-11,0xff9e743e);
        rect(g,7,7,w-14,h-15,0xff394a46);
        rect(g,8,6,w-16,h-14,0xffb18b55);
        rect(g,9,7,w-18,h-17,0xffd1b17a);
        rect(g,10,7,w-20,h-20,0xffe5c994);
        int edge=Math.max(5,inset-5);
        rect(g,edge,7,w-2*edge,h-19,0xfff0e4c9);
        for(int i=0;i<5;i++){rect(g,edge+i,8,1,h-22,0xffd2b78b+i*0x00050403);rect(g,w-edge-1-i,8,1,h-22,0xffd2b78b+i*0x00050403);}
        // Restrict grain to outer page margins: never compete with text.
        for(int y=25;y<h-19;y+=9){rect(g,edge+5,y,1,2,0xffd7bc91);rect(g,w-edge-6,y+3,1,2,0xffd7bc91);}
        for(int i=0;i<3;i++)rect(g,edge+6,h-13-i,w-2*edge-12,1,0xffbda075+i*0x000c0a08);
        // A slightly irregular outer page margin and bottom leaf edges.
        for(int i=0;i<3;i++){
            rect(g,edge+1,8+i,w-2*edge-2,1,0xffd7ba85+i*0x00080706);
            rect(g,edge+1,h-12-i,w-2*edge-2,1,0xffb99b69+i*0x000a0907);
        }
        // Stitching in the leather and original pixel wear along the outside.
        for(int y=13;y<h-16;y+=11){rect(g,4,y,2,3,0xffb6895c);rect(g,w-6,y,2,3,0xffb6895c);}
        for(int x=15;x<w-15;x+=14){rect(g,x,4,3,1,0xffc09768);rect(g,x,h-7,3,1,0xffc09768);}
        if(!sheet){
            // The narrow index leaf meets a fold-out engineering page.
            int center=spine;
            int[] tones={0xffe7cfa1,0xffd9b984,0xffc6a273,0xffad8957,0xffc4a272,0xffdfc390,0xffead2a3};
            for(int i=0;i<tones.length;i++)rect(g,center-3+i,8,1,h-21,tones[i]);
            for(int y=15;y<h-15;y+=37){rect(g,center-1,y,3,2,0xff8b6743);rect(g,center,y+2,1,3,0xffeddbb5);}
        }
        // Page-edge grain and a cloth ribbon at the upper binding.
        for(int y=17;y<h-17;y+=7){int tone=(y%3==0)?0xffd8b982:0xffe7cea0;rect(g,edge,y,2,3,tone);rect(g,w-edge-2,y+2,2,2,tone);}
        rect(g,spine-3,4,6,5,0xff764334);rect(g,spine-2,4,4,4,0xffa65a40);
        // brass corners on the cover, kept outside the interactive area.
        for(int x:new int[]{4,w-10})for(int y:new int[]{4,h-12}){rect(g,x,y,6,6,0xff755124);rect(g,x+1,y+1,4,4,0xffc9a26a);rect(g,x+1,y+1,2,1,0xfff1d39b);}
    }
    static void heading(GuiGraphics g,int x,int y,int w,int h){rect(g,x,y,w,h,0xffd6c39b);rect(g,x+3,y,w-6,1,0xfff3e5bd);rect(g,x,y+h-1,w,1,0xff9c8964);rect(g,x,y,2,h,0xffa57639);}
    static void panel(GuiGraphics g,int x,int y,int w,int h,int paper){rect(g,x,y,w,h,0xffad936a);rect(g,x+1,y+1,w-2,h-2,paper);rect(g,x+2,y+2,w-4,1,0xfff9edce);rect(g,x+2,y+h-2,w-4,1,0xffc1b18c);for(int i=0;i<2;i++){rect(g,x+2+i,y+3,1,h-6,0xffdecba5);rect(g,x+w-3-i,y+3,1,h-6,0xffdecba5);}}
    static void rule(GuiGraphics g,int x,int y,int end){rect(g,x+1,y,end-x-2,1,0xffbfa577);}
    static void control(GuiGraphics g,int x,int y,int w,int h,int paper,int edge,boolean focus,boolean bookmark){
        rect(g,x,y+1,w,h-1,0xffa28e6b);rect(g,x,y,w,h-1,focus?0xff825321:edge);rect(g,x+1,y+1,w-2,h-3,paper);
        rect(g,x+2,y+1,w-4,1,0xfff6dfad);rect(g,x+1,y+h-3,w-2,1,0xffbd9f6e);
        if(bookmark){rect(g,x+1,y+2,2,h-5,0xff9a663b);rect(g,x+w-4,y+2,2,h-5,0xff9a663b);}
    }
    static int bookmarkColor(String key){
        if(key.equals("Taller"))return 0xff496b68;
        if(key.startsWith("Índice")||key.equals("Productos"))return 0xff886039;
        if(key.startsWith("Detalle")||key.equals("Planos"))return 0xff815254;
        if(key.startsWith("Útiles")||key.equals("Añadir hojas"))return 0xff566a8b;
        return 0xff52755a;
    }
    static void bookmark(GuiGraphics g,int x,int y,int w,int h,int color,float hover,boolean selected){
        int rise=Math.round(hover*2),yy=y-rise,tail=5,mid=w/2;
        // Cut a genuine swallowtail in the cloth; no light rectangle behind the notch.
        for(int i=0;i<h+rise;i++){
            int row=yy+i,cut=Math.max(0,i-(h+rise-tail-1));
            int left=Math.max(1,mid-cut*2),right=Math.min(w-1,mid+cut*2);
            if(cut==0){rect(g,x+1,row+1,w,1,0xff6d5140);rect(g,x,row,w,1,color);}
            else {rect(g,x+1,row+1,left,1,0xff6d5140);rect(g,x+right+1,row+1,w-right,1,0xff6d5140);rect(g,x,row,left,1,color);rect(g,x+right,row,w-right,1,color);}
        }
        int light=GraphVisual.mix(color,0xffffe5b6,32),dark=GraphVisual.mix(color,0xff30251e,42);
        rect(g,x+1,yy,w-2,1,light);rect(g,x,yy+1,1,h+rise-2,dark);rect(g,x+w-1,yy+1,1,h+rise-2,dark);
        for(int i=3;i<h+rise-5;i+=3){rect(g,x+2,yy+i,1,2,light);rect(g,x+w-3,yy+i,1,2,light);}
        if(selected)rect(g,x+5,yy+1,w-10,2,0xffe3c18a);
    }
    static void tool(GuiGraphics g,int x,int y,int w,int h,boolean hover,boolean selected,boolean danger){
        if(hover||selected){rect(g,x,y,w,h,selected?0xffb5c3a5:0xfff6e7c6);rect(g,x,y+h-1,w,1,selected?0xff56714d:0xffad8754);}
        else if(danger)rect(g,x,y+h-1,w,1,0xffc29b85);
    }
    static void recipeSlot(GuiGraphics g,int x,int y,int w,int h,boolean output,boolean chance){
        rect(g,x,y,w,h,output?0xff9a7742:chance?0xff748a83:0xffbcaa82);
        rect(g,x+1,y+1,w-2,h-2,output?0xffead6a9:0xfff3e5c5);
        rect(g,x+2,y+2,w-4,1,0xfffdf3da);
        rect(g,x+2,y+h-2,w-4,1,0xffd5c19a);
    }
    static void recipeArrow(GuiGraphics g,int x,int y,int w,int h){
        int cy=y+h/2,head=Math.max(3,Math.min(6,h/2));
        rect(g,x+1,cy-1,Math.max(1,w-head-2),3,0xff9a7742);
        for(int i=0;i<head;i++)rect(g,x+w-head-1+i,cy-head+i,1,2*(head-i)+1,0xff9a7742);
    }
    /** Darken legacy bright colors for use as ink on a light page. */
    static int processInk(int color){int r=(color>>>16)&255,g=(color>>>8)&255,b=color&255;int max=Math.max(r,Math.max(g,b));if(max>145){r=r*145/max;g=g*145/max;b=b*145/max;}return 0xff000000|(r<<16)|(g<<8)|b;}
    private BookSkin(){}
}
