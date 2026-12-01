package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.Planner.*;
import java.util.*;
public class GraphVisualTest {
 static int checks=0;
 static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
 static Method recipe(String id,String out,String... ins){return new Method(id,out,1,Arrays.stream(ins).map(k->new Input(List.of(k),1)).toList(),"Manual",20,0,false,0,"");}
 public static void main(String[] args){
  Catalog c=new Catalog();c.add(recipe("1","root","a","b"));c.add(recipe("2","a","shared","fluid/water"));c.add(recipe("3","b","shared","other"));c.add(recipe("4","shared","ore"));c.sort();Project p=new Project();p.target="root";p.amount=64;Result r=Planner.calculate(c,p);List<Node> nodes=new ArrayList<>(r.nodes().values());
  for(boolean vertical:new boolean[]{false,true})for(boolean compact:new boolean[]{false,true})for(int h:new int[]{88,174,218}){
    var pos=GraphVisual.arrange(nodes,218,h,vertical,compact);check(pos.size()==nodes.size(),"all visible nodes");
    for(Node a:nodes)for(Node b:nodes)if(!a.key.equals(b.key)){int[] x=pos.get(a.key),y=pos.get(b.key);check(x[0]+218<=y[0]||y[0]+218<=x[0]||x[1]+h<=y[1]||y[1]+h<=x[1],"no overlapping automatic cards");}
    for(Node n:nodes)for(String child:n.children.keySet())check(pos.get(child)[vertical?1:0]>pos.get(n.key)[vertical?1:0],"dependency advances along primary axis");
  }
  for(boolean vertical:new boolean[]{false,true})for(boolean compact:new boolean[]{false,true}){
    java.util.function.ToIntFunction<Node> h=n->n.key.equals("a")?274:n.key.equals("root")?317:88;
    var pos=GraphVisual.arrange(nodes,218,h,vertical,compact);
    for(Node a:nodes)for(Node b:nodes)if(!a.key.equals(b.key)){int[] x=pos.get(a.key),y=pos.get(b.key);check(x[0]+218<=y[0]||y[0]+218<=x[0]||x[1]+h.applyAsInt(a)<=y[1]||y[1]+h.applyAsInt(b)<=x[1],"mixed heights never overlap");}
  }
  var t=GraphVisual.trace(nodes,Set.of(),"a");check(t.nodes().containsAll(List.of("root","a","shared","ore","fluid/water")),"focus includes inputs and ancestors");check(!t.nodes().contains("b")&&!t.nodes().contains("other"),"focus excludes unrelated branch");check(!t.edges().contains(new GraphVisual.Edge("b","shared")),"focus excludes unrelated edge");
  var shared=GraphVisual.trace(nodes,Set.of(),"shared");check(shared.nodes().containsAll(List.of("a","b","root","ore")),"shared dependency traces every parent");check(!shared.nodes().contains("other"),"no sibling leakage");
  check(GraphVisual.trace(nodes,Set.of("a"),"a").nodes().equals(Set.of("a","root")),"collapsed branch is respected");check(GraphVisual.trace(nodes,Set.of(),"missing").nodes().isEmpty(),"missing focus safe");
  check(GraphVisual.mix(0xff112233,0xffeeddcc,0)==0xff112233,"mix identity");check(GraphVisual.mix(0xff112233,0xffeeddcc,100)==0xffeeddcc,"mix full");
  int geometries=0;for(int[] size:new int[][]{{320,180},{360,202},{426,240},{480,270},{640,360},{854,480},{1280,720}})for(boolean sheet:new boolean[]{false,true})for(int mask=0;mask<8;mask++)for(boolean legend:new boolean[]{false,true}){BookLayout l=BookLayout.of(size[0],size[1],sheet,(mask&1)!=0,(mask&2)!=0,(mask&4)!=0);int graphTop=l.top()+36+GraphVisual.legendHeight(l.top(),l.bottom(),legend);check(graphTop<l.bottom(),"toolbar leaves graph visible");geometries++;}
  check(p.positions.isEmpty()&&p.amount==64&&r.nodes().get("shared").demand==128,"layout never mutates project/calculation");
  System.out.println(checks+" graph assertions passed ("+geometries+" viewport cases)");
 }
}
