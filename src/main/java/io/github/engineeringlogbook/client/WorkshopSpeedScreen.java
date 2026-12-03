package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;

import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Small isolated numeric editor. Returning to the workshop preserves the design. */
final class WorkshopSpeedScreen extends Screen {
    private net.minecraft.client.gui.Font bookFont;
    private final WorkshopScreen parent;private final String block;private final int initial,bound;private final IntConsumer apply;
    private EditBox value;private Button accept;private int x,y,w;private String error="";
    WorkshopSpeedScreen(WorkshopScreen parent,String block,int initial,int bound,IntConsumer apply){super(Component.literal(UiText.t("Ajuste cinético")));this.parent=parent;this.block=block;this.initial=initial;this.bound=bound;this.apply=apply;}
    @Override protected void init(){bookFont=BookTypography.create(this.font);w=Math.min(240,width-20);x=(width-w)/2;y=(height-132)/2;
        String previous=value==null?Integer.toString(initial):value.getValue();
        value=new EditBox(bookFont,x+12,y+49,w-24,20,Component.literal("RPM"));value.setMaxLength(5);value.setValue(previous);addRenderableWidget(value);
        accept=addRenderableWidget(new SpeedButton(x+12,y+99,(w-28)/2,UiText.component("Aplicar"),this::confirm));
        addRenderableWidget(new SpeedButton(x+16+(w-28)/2,y+99,(w-28)/2,UiText.component("Cancelar"),this::onClose));
        value.setResponder(v->validate());validate();setInitialFocus(value);
    }
    private final class SpeedButton extends Button {
        SpeedButton(int x,int y,int w,Component label,Runnable action){super(x,y,w,20,label,b->action.run(),DEFAULT_NARRATION);}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){BookSkin.control(g,getX(),getY(),getWidth(),getHeight(),isHovered?0xfff3e7c5:0xffdfd1ae,BookPalette.EDGE,isHovered||isFocused(),false);String text=bookFont.plainSubstrByWidth(getMessage().getString(),getWidth()-4);g.drawString(bookFont,text,getX()+(getWidth()-bookFont.width(text))/2,getY()+6,active?BookPalette.INK:BookPalette.MUTED,false);}
    }
    private Integer parsed(){try{int v=Integer.parseInt(value.getValue().trim());return Math.abs((long)v)<=bound?v:null;}catch(NumberFormatException ex){return null;}}
    private void validate(){boolean valid=parsed()!=null;accept.active=valid;error=valid?UiText.t("0 detiene · negativo invierte"):UiText.t("Introduce un entero entre -")+bound+UiText.t(" y ")+bound;}
    private void confirm(){Integer v=parsed();if(v==null)return;apply.accept(v);onClose();}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==257||key==335){confirm();return true;}return super.keyPressed(key,scan,mods);}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){g.fill(0,0,width,height,0xff4d3a2e);BookSkin.panel(g,x,y,w,132,BookPalette.PAPER);BookSkin.heading(g,x+4,y+4,w-8,18);
        g.drawString(bookFont,UiText.t("AJUSTE CINÉTICO"),x+12,y+9,BookPalette.GOLD,false);g.drawString(bookFont,bookFont.plainSubstrByWidth(block,w-24),x+12,y+28,BookPalette.INK,false);
        g.drawString(bookFont,UiText.t("RPM objetivo / sentido"),x+12,y+39,BookPalette.GOLD,false);g.drawString(bookFont,bookFont.plainSubstrByWidth(error,w-24),x+12,y+78,parsed()==null?0xffa43f2e:BookPalette.MUTED,false);super.render(g,mx,my,dt);}
    @Override public boolean isPauseScreen(){return false;}
}
