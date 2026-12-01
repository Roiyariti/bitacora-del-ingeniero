import io.github.engineeringlogbook.core.KineticPlacement;
import io.github.engineeringlogbook.core.KineticPlacement.*;
import io.github.engineeringlogbook.core.WorkshopDesign;
import io.github.engineeringlogbook.core.WorkshopDesign.Cell;
import io.github.engineeringlogbook.core.KineticPreviewGraph;
import java.util.*;
public class KineticPlacementTest {
    static int checks;
    static void ok(boolean x,String message){if(!x)throw new AssertionError(message);checks++;}
    static Cell at(Cell p,Axis a,int i){return KineticPlacement.offset(p,a,i);}
    static double r(Cell a,Kind k,Axis ax,Cell b,Kind l,Axis bx){return KineticPlacement.ratio(a,new Part(k,ax),b,new Part(l,bx));}
    public static void main(String[] args){
        Cell p=new Cell(15,15,15);
        for(Axis ax:Axis.values())for(int sign:new int[]{-1,1}){
            Cell q=at(p,ax,sign);
            for(Kind a:List.of(Kind.SHAFT,Kind.SMALL,Kind.LARGE))for(Kind b:List.of(Kind.SHAFT,Kind.SMALL,Kind.LARGE)){
                ok(r(p,a,ax,q,b,ax)==1,"axial 1:1");
                ok(KineticPlacement.candidates(p,new Part(a,ax),new Face(ax,sign),b).stream().anyMatch(c->c.cell().equals(q)&&c.axis()==ax&&c.ratio()==1),"axial candidate");
            }
            for(Axis side:Axis.values())if(side!=ax){
                Cell radial=at(p,side,sign);
                ok(r(p,Kind.SMALL,ax,radial,Kind.SMALL,ax)==-1,"small mesh");
                ok(r(p,Kind.LARGE,ax,radial,Kind.SMALL,ax)==0,"large/small direct blocked");
                ok(KineticPlacement.obstructs(p,new Part(Kind.LARGE,ax),radial,new Part(Kind.SMALL,ax)),"overlap blocked");
                ok(!KineticPlacement.obstructs(p,new Part(Kind.SMALL,ax),radial,new Part(Kind.SMALL,ax)),"small legal");
                for(Axis other:Axis.values())if(other!=ax&&other!=side)for(int s:new int[]{-1,1}){
                    Cell diagonal=at(radial,other,s);
                    ok(r(p,Kind.LARGE,ax,diagonal,Kind.SMALL,ax)==-2,"large drives small");
                    ok(r(diagonal,Kind.SMALL,ax,p,Kind.LARGE,ax)==-.5,"small drives large");
                    ok(KineticPlacement.candidates(p,new Part(Kind.LARGE,ax),new Face(side,sign),Kind.SMALL).stream().anyMatch(c->c.cell().equals(diagonal)&&c.axis()==ax),"diagonal candidate");
                    ok(r(p,Kind.SMALL,ax,diagonal,Kind.SMALL,ax)==0,"small diagonal disconnected");
                }
                for(int s:new int[]{-1,1}){Cell bevel=at(radial,ax,s);ok(r(p,Kind.LARGE,ax,bevel,Kind.LARGE,side)==(s==sign?1:-1),"bevel sign");ok(KineticPlacement.candidates(p,new Part(Kind.LARGE,ax),new Face(side,sign),Kind.LARGE).stream().anyMatch(c->c.cell().equals(bevel)&&c.axis()==side),"bevel candidate");}
                ok(r(p,Kind.SHAFT,ax,radial,Kind.SMALL,side)==0,"wrong shaft face");
            }
            ok(r(p,Kind.SHAFT,ax,at(p,ax,2),Kind.SHAFT,ax)==0,"distance limit");
        }
        for(Kind from:Kind.values())for(Kind to:Kind.values())for(Axis a:Axis.values())for(Axis b:Axis.values())for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){
            Cell q=new Cell(p.x()+x,p.y()+y,p.z()+z);double f=r(p,from,a,q,to,b),rev=r(q,to,b,p,from,a);ok(f==0?rev==0:Math.abs(f*rev-1)<1e-8,"reciprocal ratio");
        }
        for(Cell boundary:List.of(new Cell(0,0,0),new Cell(31,31,31)))for(Axis a:Axis.values())for(int s:new int[]{-1,1})for(Kind kind:Kind.values())
            for(Candidate c:KineticPlacement.candidates(boundary,new Part(Kind.LARGE,a),new Face(a,s),kind))ok(c.cell().valid(),"bounds");
        var design=new WorkshopDesign<String>();Cell start=new Cell(0,0,0),middle=new Cell(1,0,0),end=new Cell(2,0,0);design.put(middle,"existing");design.beginStroke();design.paintLineEmpty(start,end,"new");design.endStroke();ok(design.get(middle).equals("existing"),"paint does not overwrite");ok(design.undo()&&design.get(start)==null&&design.get(middle).equals("existing"),"undo atomic");
        // Graph integration at the pure-core level: powered shaft, large, small, shaft.
        Cell large=at(p,Axis.Y,1),small=at(at(large,Axis.X,1),Axis.Z,1),endShaft=at(small,Axis.Y,1);
        Map<Cell,Part> parts=Map.of(p,new Part(Kind.SHAFT,Axis.Y),large,new Part(Kind.LARGE,Axis.Y),small,new Part(Kind.SMALL,Axis.Y),endShaft,new Part(Kind.SHAFT,Axis.Y));
        Map<Cell,List<KineticPreviewGraph.Edge>> graph=new HashMap<>();for(var a:parts.entrySet()){List<KineticPreviewGraph.Edge> edges=new ArrayList<>();for(var b:parts.entrySet()){double ratio=KineticPlacement.ratio(a.getKey(),a.getValue(),b.getKey(),b.getValue());if(ratio!=0)edges.add(new KineticPreviewGraph.Edge(b.getKey(),ratio));}graph.put(a.getKey(),edges);}
        var result=KineticPreviewGraph.solve(graph,Map.of(p,32d),256);ok(result.conflicts().isEmpty(),"valid network");ok(result.rpm().get(large)==32d&&result.rpm().get(small)==-64d&&result.rpm().get(endShaft)==-64d,"transmission across mesh");
        System.out.println(checks+" kinetic placement checks passed");
    }
}
