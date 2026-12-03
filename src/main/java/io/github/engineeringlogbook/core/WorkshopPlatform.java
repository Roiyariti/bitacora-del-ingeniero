package io.github.engineeringlogbook.core;

import java.util.*;
import io.github.engineeringlogbook.core.WorkshopCamera.V;

/** Project a solid, one-block-thick 32x32 visual base, independently of the design. */
public final class WorkshopPlatform {
    public record Face(V a,V u,V v,int color){}
    private WorkshopPlatform(){}
    /** Shared GUI depth transform: identical to the world pose in WorkshopScreen. */
    public static double guiDepth(WorkshopCamera c,double depth){return 350+Math.min(c.scale(),5)*depth;}
    public static V fourth(Face f){return new V(f.u().x()+f.v().x()-f.a().x(),f.u().y()+f.v().y()-f.a().y(),f.u().z()+f.v().z()-f.a().z());}
    public static List<Face> faces(WorkshopCamera c,int l,int t,int r,int b){
        int n=WorkshopDesign.SIZE;List<Face> out=new ArrayList<>();
        var eye=c.unproject(c.screenX(),c.screenY(),1);var center=c.unproject(c.screenX(),c.screenY(),0);
        int x=eye.x()>center.x()?n:0,z=eye.z()>center.z()?n:0;
        // Side faces are drawn first, then the checkerboard top. No transparent grid.
        add(out,new Face(c.project(x,-1,0),c.project(x,-1,n),c.project(x,0,0),0xff939e9a),l,t,r,b);
        add(out,new Face(c.project(0,-1,z),c.project(n,-1,z),c.project(0,0,z),0xffb0b9b3),l,t,r,b);
        int step=c.scale()<2?4:c.scale()<5?2:1;
        for(int i=0;i<n;i+=step)for(int j=0;j<n;j+=step){
            int color=((i/step+j/step)&1)==0?0xffe6e6de:0xffd3d9d2;
            add(out,new Face(c.project(i,0,j),c.project(i+step,0,j),c.project(i,0,j+step),color),l,t,r,b);
        }
        return out;
    }
    private static void add(List<Face> out,Face f,int l,int t,int r,int b){
        var a=f.a;var u=f.u;var v=f.v;double x=u.x()+v.x()-a.x(),y=u.y()+v.y()-a.y();
        if(Math.max(Math.max(a.x(),u.x()),Math.max(v.x(),x))<l||Math.min(Math.min(a.x(),u.x()),Math.min(v.x(),x))>r||Math.max(Math.max(a.y(),u.y()),Math.max(v.y(),y))<t||Math.min(Math.min(a.y(),u.y()),Math.min(v.y(),y))>b)return;
        out.add(f);
    }
}
