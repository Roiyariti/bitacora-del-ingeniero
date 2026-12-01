package io.github.engineeringlogbook.client;
import java.util.*;
import io.github.engineeringlogbook.core.Planner.Node;
/** View-only DAG layout and branch tracing; never changes production data. */
final class GraphVisual {
    record Edge(String parent,String child) {}
    record Trace(Set<String> nodes,Set<Edge> edges) {}
    static Map<String,int[]> arrange(List<Node> nodes,int w,int h,boolean vertical,boolean compact){
        return arrange(nodes,w,n->h,vertical,compact);
    }
    static Map<String,int[]> arrange(List<Node> nodes,int w,java.util.function.ToIntFunction<Node> height,boolean vertical,boolean compact){
        Map<String,int[]> out=new LinkedHashMap<>();Map<Integer,List<Node>> levels=new TreeMap<>();
        for(Node n:nodes)levels.computeIfAbsent(n.depth,k->new ArrayList<>()).add(n);
        int gap=compact?28:48,lane=compact?90:150,primary=0;
        Map<String,List<String>> parents=new HashMap<>();for(Node n:nodes)for(String child:n.children.keySet())parents.computeIfAbsent(child,k->new ArrayList<>()).add(n.key);
        for(var entry:levels.entrySet()){
            List<Node> group=entry.getValue();group.sort(Comparator.comparingDouble(n->{var ps=parents.getOrDefault(n.key,List.of());return ps.stream().filter(out::containsKey).mapToInt(k->out.get(k)[vertical?0:1]).average().orElse(0);}));
            int offset=0,maxHeight=0;
            for(Node n:group){int h=height.applyAsInt(n);out.put(n.key,vertical?new int[]{offset,primary}:new int[]{primary,offset});offset+=(vertical?w:h)+gap;maxHeight=Math.max(maxHeight,h);}
            primary+=(vertical?maxHeight:w)+lane;
        }return out;
    }
    static Trace trace(List<Node> visible,Set<String> collapsed,String focus){
        Map<String,List<String>> down=new HashMap<>(),up=new HashMap<>();Set<String> keys=new HashSet<>();for(Node n:visible)keys.add(n.key);
        for(Node n:visible)if(!collapsed.contains(n.key))for(String c:n.children.keySet())if(keys.contains(c)){down.computeIfAbsent(n.key,k->new ArrayList<>()).add(c);up.computeIfAbsent(c,k->new ArrayList<>()).add(n.key);}
        Set<String> ns=new HashSet<>();Set<Edge> es=new HashSet<>();if(!keys.contains(focus))return new Trace(ns,es);
        walk(focus,down,false,ns,es);walk(focus,up,true,ns,es);return new Trace(ns,es);
    }
    private static void walk(String focus,Map<String,List<String>> map,boolean reverse,Set<String> ns,Set<Edge> es){Set<String> seen=new HashSet<>();ArrayDeque<String> q=new ArrayDeque<>();q.add(focus);while(!q.isEmpty()){String k=q.remove();if(!seen.add(k))continue;ns.add(k);for(String c:map.getOrDefault(k,List.of())){es.add(reverse?new Edge(c,k):new Edge(k,c));q.add(c);}}}
    static int mix(int a,int b,int percent){int p=Math.max(0,Math.min(100,percent));return 0xff000000|((((a>>16&255)*(100-p)+(b>>16&255)*p)/100)<<16)|((((a>>8&255)*(100-p)+(b>>8&255)*p)/100)<<8)|((a&255)*(100-p)+(b&255)*p)/100;}
    static int legendHeight(int top,int bottom,boolean open){return open&&bottom-top>=118?46:0;}
    private GraphVisual(){}
}
