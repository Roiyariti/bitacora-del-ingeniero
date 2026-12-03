package net.minecraft.client.gui;
/** Minimal draw recorder for headless skin checks, never part of the game JAR. */
public final class GuiGraphics {
 public int calls;public final int width,height; public final int[][] pixels;
 public GuiGraphics(int width,int height){this.width=width;this.height=height;pixels=new int[height][width];}
 public void fill(int x,int y,int r,int b,int color){if(x<0||y<0||r>width||b>height||r<=x||b<=y)throw new AssertionError("Invalid fill "+x+","+y+","+r+","+b);calls++;for(int j=y;j<b;j++)java.util.Arrays.fill(pixels[j],x,r,color);}
}
