package io.github.engineeringlogbook.client;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import io.github.engineeringlogbook.UiText;
abstract class EngineeringPanel extends Screen {
 static final int INK=BookPalette.INK,MUTED=BookPalette.MUTED,GOLD=BookPalette.GOLD,PAPER=BookPalette.PAPER,EDGE=BookPalette.EDGE;
 Font bookFont; final Screen parent;
 EngineeringPanel(Screen parent,String title){super(UiText.component(title));this.parent=parent;}
 void prepare(){bookFont=BookTypography.create(font);}
 Button button(int x,int y,int w,String label,Runnable run){return addRenderableWidget(new PanelButton(x,y,w,label,run));}
 private final class PanelButton extends Button {PanelButton(int x,int y,int w,String label,Runnable run){super(x,y,Math.max(1,w),18,UiText.component(label),b->run.run(),DEFAULT_NARRATION);}@Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){BookSkin.control(g,getX(),getY(),getWidth(),getHeight(),!active?0xffc9bda5:isHovered?0xfff3e7c5:0xffdfd1ae,EDGE,isHovered||isFocused(),false);String s=bookFont.plainSubstrByWidth(getMessage().getString(),Math.max(0,getWidth()-6));g.drawString(bookFont,s,getX()+(getWidth()-bookFont.width(s))/2,getY()+5,active?INK:MUTED,false);}}
 void line(GuiGraphics g,String s,int x,int y,int w,int c){g.drawString(bookFont,bookFont.plainSubstrByWidth(s,Math.max(0,w)),x,y,c,false);}
 void background(GuiGraphics g){BookSkin.draw(g,width,height,width/2,8,true);BookSkin.heading(g,12,8,width-24,15);line(g,getTitle().getString(),16,12,width-32,GOLD);}
 @Override public void renderBackground(GuiGraphics g,int x,int y,float dt){}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void onClose(){minecraft.setScreen(parent);}
}
