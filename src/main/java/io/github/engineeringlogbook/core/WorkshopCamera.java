package io.github.engineeringlogbook.core;

import java.util.Map;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;

/** Orthographic camera and unit-cell ray picking, independent of Minecraft. */
public record WorkshopCamera(double cx,double cy,double cz,double screenX,double screenY,double scale,double yaw,double pitch) {
    public record V(double x,double y,double z) {}
    public record Hit(Cell cell,Cell adjacent,double depth) {}
    private double a(){return Math.toRadians(yaw);}
    private double b(){return Math.toRadians(pitch);}
    public V project(double x,double y,double z){
        x-=cx;y-=cy;z-=cz;
        double xx=Math.cos(a())*x+Math.sin(a())*z, zz=-Math.sin(a())*x+Math.cos(a())*z;
        return new V(screenX+scale*xx,screenY-scale*(Math.cos(b())*y+Math.sin(b())*zz),-Math.sin(b())*y+Math.cos(b())*zz);
    }
    public V unproject(double sx,double sy,double depth){
        double x=(sx-screenX)/scale, y=-(sy-screenY)/scale;
        double yy=Math.cos(b())*y-Math.sin(b())*depth, z=Math.sin(b())*y+Math.cos(b())*depth;
        return new V(cx+Math.cos(a())*x-Math.sin(a())*z,cy+yy,cz+Math.sin(a())*x+Math.cos(a())*z);
    }
    /** Fit every corner of the occupied bounding box, including its outer faces. */
    public static double fitScale(WorkshopDesign.Bounds bounds,double yaw,double pitch,double width,double height){
        var camera=new WorkshopCamera((bounds.minX()+bounds.maxX()+1)/2.0,(bounds.minY()+bounds.maxY()+1)/2.0,(bounds.minZ()+bounds.maxZ()+1)/2.0,0,0,1,yaw,pitch);
        double maxX=0,maxY=0;
        for(int x:new int[]{bounds.minX(),bounds.maxX()+1})for(int y:new int[]{bounds.minY(),bounds.maxY()+1})for(int z:new int[]{bounds.minZ(),bounds.maxZ()+1}){
            V v=camera.project(x,y,z);maxX=Math.max(maxX,Math.abs(v.x));maxY=Math.max(maxY,Math.abs(v.y));
        }
        return Math.max(0.25,Math.min(40,Math.min(Math.max(1,width)/(2*maxX),Math.max(1,height)/(2*maxY))));
    }
    public Cell plane(double sx,double sy,int layer){
        if(!validView(sx,sy))return null;
        V o=unproject(sx,sy,0),d=unproject(sx,sy,1); double dy=d.y-o.y;
        if(Math.abs(dy)<1e-7)return null;
        double t=(layer-o.y)/dy;
        Cell c=new Cell((int)Math.floor(o.x+t*(d.x-o.x)),layer,(int)Math.floor(o.z+t*(d.z-o.z)));
        return c.valid()?c:null;
    }
    private static int compareCells(Cell a,Cell b){int d=Integer.compare(a.y(),b.y());if(d==0)d=Integer.compare(a.x(),b.x());return d==0?Integer.compare(a.z(),b.z()):d;}
    private boolean validView(double sx,double sy){return Double.isFinite(sx)&&Double.isFinite(sy)&&Double.isFinite(scale)&&scale>0&&Double.isFinite(cx)&&Double.isFinite(cy)&&Double.isFinite(cz)&&Double.isFinite(screenX)&&Double.isFinite(screenY)&&Double.isFinite(yaw)&&Double.isFinite(pitch);}
    public Hit pick(double sx,double sy,Map<Cell,?> cells){
        if(!validView(sx,sy)||cells.isEmpty())return null;
        double ca=Math.cos(a()),sa=Math.sin(a()),cb=Math.cos(b()),sb=Math.sin(b());
        double padX=scale*(Math.abs(ca)+Math.abs(sa))/2+1e-7,padY=scale*(Math.abs(cb)+Math.abs(sb*sa)+Math.abs(sb*ca))/2+1e-7;
        V o=unproject(sx,sy,0),q=unproject(sx,sy,1);
        double[] origin={o.x,o.y,o.z},dir={q.x-o.x,q.y-o.y,q.z-o.z};
        Hit best=null;
        // GUI depth increases toward the viewer; use the exit face of the ray.
        for(Cell c:cells.keySet()){
            double x=c.x()+.5-cx,y=c.y()+.5-cy,z=c.z()+.5-cz;
            double px=screenX+scale*(ca*x+sa*z),py=screenY-scale*(cb*y+sb*(-sa*x+ca*z));
            if(Math.abs(px-sx)>padX||Math.abs(py-sy)>padY)continue;
            int[] min={c.x(),c.y(),c.z()};double near=Double.NEGATIVE_INFINITY,far=Double.POSITIVE_INFINITY;int axis=-1,sign=0;boolean miss=false;
            for(int i=0;i<3;i++){
                if(Math.abs(dir[i])<1e-9){if(origin[i]<min[i]||origin[i]>min[i]+1){miss=true;break;}continue;}
                double t0=(min[i]-origin[i])/dir[i],t1=(min[i]+1-origin[i])/dir[i];
                near=Math.max(near,Math.min(t0,t1));
                if(Math.max(t0,t1)<far){far=Math.max(t0,t1);axis=i;sign=dir[i]>0?1:-1;}if(near>far){miss=true;break;}
            }
            if(miss||axis<0||best!=null&&(far<best.depth-1e-9||Math.abs(far-best.depth)<=1e-9&&compareCells(c,best.cell())<=0))continue;
            Cell adjacent=new Cell(c.x()+(axis==0?sign:0),c.y()+(axis==1?sign:0),c.z()+(axis==2?sign:0));
            best=new Hit(c,adjacent.valid()?adjacent:null,far);
        }
        return best;
    }
}
