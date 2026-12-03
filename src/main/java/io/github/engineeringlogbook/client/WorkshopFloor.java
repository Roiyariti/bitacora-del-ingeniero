package io.github.engineeringlogbook.client;

import io.github.engineeringlogbook.core.WorkshopCamera;
import io.github.engineeringlogbook.core.WorkshopPlatform;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import java.util.List;

/** Opaque Ponder-inspired platform. Pure GUI geometry; never part of a virtual level. */
final class WorkshopFloor {
    private record Key(WorkshopCamera camera,int l,int t,int r,int b){}
    private static Key last;
    private static List<WorkshopPlatform.Face> mesh=List.of();
    private WorkshopFloor(){}
    static void render(GuiGraphics g,WorkshopCamera c,int l,int t,int r,int b){
        var key=new Key(c,l,t,r,b);
        if(!key.equals(last)){mesh=WorkshopPlatform.faces(c,l,t,r,b);last=key;}
        g.flush();com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        var buffer=g.bufferSource().getBuffer(RenderType.gui());var matrix=g.pose().last().pose();
        for(var face:mesh){
            var a=face.a();var u=face.u();var v=face.v();
            // Match the winding used by GuiGraphics.fill, irrespective of camera yaw.
            if((u.x()-a.x())*(v.y()-a.y())-(u.y()-a.y())*(v.x()-a.x())>0){var swap=u;u=v;v=swap;}
            var fourth=WorkshopPlatform.fourth(face);
            for(var p:List.of(a,u,fourth,v))buffer.addVertex(matrix,(float)p.x(),(float)p.y(),(float)WorkshopPlatform.guiDepth(c,p.z())).setColor(face.color());
        }
        g.bufferSource().endBatch(RenderType.gui());
    }
}
