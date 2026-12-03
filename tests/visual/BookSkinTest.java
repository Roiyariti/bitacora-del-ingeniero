package io.github.engineeringlogbook.client;
import net.minecraft.client.gui.GuiGraphics;
final class BookSkinTest {
 static double luminance(int c){double[] v={(c>>16&255)/255.0,(c>>8&255)/255.0,(c&255)/255.0};for(int i=0;i<3;i++)v[i]=v[i]<=.04045?v[i]/12.92:Math.pow((v[i]+.055)/1.055,2.4);return .2126*v[0]+.7152*v[1]+.0722*v[2];}
 static void contrast(int a,int b){double x=luminance(a),y=luminance(b);if((Math.max(x,y)+.05)/(Math.min(x,y)+.05)<4.5)throw new AssertionError("Low contrast");}
 public static void main(String[] args){int checks=0;for(int w:new int[]{320,426,640,854,1280})for(int h:new int[]{180,240,360,720})for(boolean sheet:new boolean[]{false,true}){
   var g=new GuiGraphics(w,h);BookSkin.draw(g,w,h,w/4,12,sheet);BookSkin.heading(g,12,9,w-24,13);BookSkin.emblem(g,16,10);BookSkin.panel(g,12,30,w-24,70,BookPalette.PAPER);BookSkin.control(g,20,40,48,15,BookPalette.SELECT,BookPalette.EDGE,true,false);if(g.pixels[47][44]!=BookPalette.SELECT)throw new AssertionError("selection");BookSkin.bookmark(g,80,4,48,17,BookPalette.BLUE,1,true);BookSkin.node(g,80,40,70,50,BookPalette.BLUE,BookPalette.CARD,true);BookSkin.recipeSlot(g,160,40,18,18,false,true);BookSkin.recipeArrow(g,180,40,22,18);BookSkin.tool(g,20,110,55,15,true,false,false);OverlaySkin.frame(g,20,130,100,30,15);OverlaySkin.gauge(g,25,150,80,5,.5,OverlaySkin.GREEN);if(g.calls<30)throw new AssertionError("empty skin");checks++;
  }
  contrast(BookPalette.INK,BookPalette.PAPER);contrast(BookPalette.MUTED,BookPalette.PANEL);contrast(BookPalette.INK,BookPalette.SELECT);contrast(OverlaySkin.INK,BookPalette.DARK);contrast(0xffffedcf,BookPalette.BLUE);
  System.out.println(checks+" headless skin draw cases and 5 contrast checks passed (GuiGraphics stub)");
 }
}
