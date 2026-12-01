import io.github.engineeringlogbook.core.WorkshopCamera;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import java.util.*;
public final class WorkshopCameraTest {
    static int checks;
    static void ok(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
    static boolean close(double a,double b){return Math.abs(a-b)<1e-7;}
    public static void main(String[] args){
        for(double yaw:new double[]{0,45,90,135,180,270,359})for(double pitch:new double[]{-8,-30,-60,-85})for(double scale:new double[]{1,10,40}){
            var camera=new WorkshopCamera(8.5,5,8.5,160,120,scale,yaw,pitch);
            for(int x:new int[]{0,7,31})for(int y:new int[]{0,8,31})for(int z:new int[]{0,9,31}){
                var screen=camera.project(x+.5,y,z+.5);var world=camera.unproject(screen.x(),screen.y(),screen.z());
                ok(close(world.x(),x+.5)&&close(world.y(),y)&&close(world.z(),z+.5),"inverse");
                ok(new Cell(x,y,z).equals(camera.plane(screen.x(),screen.y(),y)),"plane");
                Cell c=new Cell(x,y,z);var center=camera.project(x+.5,y+.5,z+.5);var hit=camera.pick(center.x(),center.y(),Map.of(c,"block"));ok(hit!=null&&hit.cell().equals(c),"hit");
                if(hit.adjacent()!=null)ok(Math.abs(hit.adjacent().x()-x)+Math.abs(hit.adjacent().y()-y)+Math.abs(hit.adjacent().z()-z)==1,"adjacent");
            }
        }
        var c=new WorkshopCamera(2,2,2,100,100,20,0,-30);var lower=new Cell(2,1,2);var upper=new Cell(2,2,2);var pt=c.project(2.5,2,2.5);var hit=c.pick(pt.x(),pt.y(),Map.of(lower,"a",upper,"b"));ok(hit!=null&&hit.cell().equals(upper),"frontmost at shared boundary");
        ok(c.pick(-999,-999,Map.of(lower,"a"))==null,"miss");ok(c.plane(-999,-999,1)==null,"outside");
        // A near cell must win regardless of insertion order, and expose its front face.
        var frontCam=new WorkshopCamera(0,0,0,0,0,10,0,-45);
        Cell front=new Cell(4,5,5),back=new Cell(4,3,3);
        var point=frontCam.project(4.5,5.5,5.5);
        var cells=new LinkedHashMap<Cell,String>();cells.put(back,"back");cells.put(front,"front");
        ok(frontCam.pick(point.x(),point.y(),cells).cell().equals(front),"occlusion independent of order");
        cells.clear();cells.put(front,"front");cells.put(back,"back");
        ok(frontCam.pick(point.x(),point.y(),cells).cell().equals(front),"occlusion reverse order");
        for(var bounds:List.of(new io.github.engineeringlogbook.core.WorkshopDesign.Bounds(0,0,0,31,31,31),new io.github.engineeringlogbook.core.WorkshopDesign.Bounds(1,2,3,1,2,3),new io.github.engineeringlogbook.core.WorkshopDesign.Bounds(0,4,2,31,4,3)))
            for(double yaw:new double[]{0,45,90,180,270})for(double pitch:new double[]{-8,-30,-60,-85})for(double w:new double[]{50,180,450})for(double h:new double[]{40,100,260}){
                double scale=WorkshopCamera.fitScale(bounds,yaw,pitch,w,h);
                var fitted=new WorkshopCamera((bounds.minX()+bounds.maxX()+1)/2.0,(bounds.minY()+bounds.maxY()+1)/2.0,(bounds.minZ()+bounds.maxZ()+1)/2.0,0,0,scale,yaw,pitch);
                for(int x:new int[]{bounds.minX(),bounds.maxX()+1})for(int y:new int[]{bounds.minY(),bounds.maxY()+1})for(int z:new int[]{bounds.minZ(),bounds.maxZ()+1}){
                    var corner=fitted.project(x,y,z);ok(Math.abs(corner.x())<=w/2+1e-7&&Math.abs(corner.y())<=h/2+1e-7,"fit corners");
                }
            }
        System.out.println(checks+" workshop camera checks passed");
    }
}
