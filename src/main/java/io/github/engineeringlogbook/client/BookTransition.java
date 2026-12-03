package io.github.engineeringlogbook.client;
import net.minecraft.client.gui.GuiGraphics;

/** Non-blocking visual transition. Never changes the widget coordinate system. */
final class BookTransition {
    private long started=System.nanoTime();
    private boolean page;
    BookTransition(boolean page){this.page=page;}
    void restart(){started=System.nanoTime();}
    void page(){page=true;restart();}
    void draw(GuiGraphics g,int w,int h){
        double duration=page?360:460;
        double t=(System.nanoTime()-started)/1_000_000d/duration;
        if(t>=1||w<20||h<20)return;
        t=Math.max(0,t);double ease=t*t*(3-2*t);
        g.flush();g.pose().pushPose();
        try{
            g.pose().translate(0,0,950);
            if(page){
                int left=(int)(w*ease),edge=Math.min(w,left+Math.max(3,(int)(w*.15*(1-t))));
                if(left<w){g.fill(left,0,w,h,0xffe8d5a7);g.fill(left,0,edge,h,0xffbc9761);
                    for(int i=0;i<6;i++){int x=left+i;if(x<edge)g.fill(x,0,x+1,h,0xff765435+i*0x00090705);}
                    for(int y=16;y<h-10;y+=12)g.fill(edge+4,y,Math.max(edge+4,w-8),y+1,0xffc5aa7c);
                }
            }else{
                int half=(int)(w*.5*(1-ease));
                if(half>0){
                    g.fill(0,0,half,h,0xff493129);g.fill(w-half,0,w,h,0xff493129);
                    g.fill(Math.max(0,half-4),0,half,h,0xffb58b4a);g.fill(w-half,0,Math.min(w,w-half+4),h,0xffb58b4a);
                    for(int y=9;y<h-6;y+=13){g.fill(3,y,5,y+3,0xffb99058);g.fill(w-5,y,w-3,y+3,0xffb99058);}
                }
                // Show the actual open item during the opening animation, since the opaque book UI hides the player's hands.
                if(t<.8){
                    float size=(float)(Math.min(40,Math.min(w,h)*.25)*Math.sin(Math.PI*(t+.08)/.88));
                    if(size>2){g.flush();g.pose().pushPose();try{
                        g.pose().translate(w/2f,h/2f,10);g.pose().scale(size,-size,size);
                        var mc=net.minecraft.client.Minecraft.getInstance();
                        var baked=BookModels.get(t<.30?BookModels.CLOSED:BookModels.OPEN);if(baked!=mc.getModelManager().getMissingModel())mc.getItemRenderer().render(new net.minecraft.world.item.ItemStack(io.github.engineeringlogbook.EngineeringLogbook.BOOK.get()),net.minecraft.world.item.ItemDisplayContext.GUI,false,g.pose(),g.bufferSource(),net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,baked);
                        g.flush();
                    }finally{g.pose().popPose();}}
                }
            }
            g.flush();
        }finally{g.pose().popPose();}
    }
}
