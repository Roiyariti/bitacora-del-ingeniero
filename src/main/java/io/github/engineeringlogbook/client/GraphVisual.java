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
        Map<String,Integer> depths=new HashMap<>(), incoming=new HashMap<>();Map<String,Node> byKey=new HashMap<>();
        for(Node n:nodes){byKey.put(n.key,n);depths.put(n.key,0);incoming.put(n.key,0);}
        for(Node n:nodes)for(String child:n.children.keySet())if(byKey.containsKey(child))incoming.merge(child,1,Integer::sum);
        ArrayDeque<String> queue=new ArrayDeque<>();incoming.forEach((key,count)->{if(count==0)queue.add(key);});int visited=0;
        while(!queue.isEmpty()){String key=queue.remove();visited++;for(String child:byKey.get(key).children.keySet())if(byKey.containsKey(child)){depths.merge(child,depths.get(key)+1,Math::max);if(incoming.merge(child,-1,Integer::sum)==0)queue.add(child);}}
        for(Node n:nodes)levels.computeIfAbsent(visited==nodes.size()?depths.get(n.key):n.depth,k->new ArrayList<>()).add(n);
        int gap=compact?38:56,lane=compact?112:170,primary=0;
        Map<String,List<String>> parents=new HashMap<>();for(Node n:nodes)for(String child:n.children.keySet())parents.computeIfAbsent(child,k->new ArrayList<>()).add(n.key);
        Map<String,Double> rank=new HashMap<>();
        for(var group:levels.values()){group.sort(Comparator.comparing(n->n.key));for(int i=0;i<group.size();i++)rank.put(group.get(i).key,(i+.5)/group.size());}
        // Alternating barycentric sweeps reduce crossings on shared dependencies.
        for(int pass=0;pass<4;pass++){
            List<List<Node>> groups=new ArrayList<>(levels.values());boolean reverse=(pass&1)!=0;if(reverse)Collections.reverse(groups);
            for(var group:groups){group.sort(Comparator.<Node>comparingDouble(n->{Collection<String> neighbors=reverse?n.children.keySet():parents.getOrDefault(n.key,List.of());return neighbors.stream().filter(rank::containsKey).mapToDouble(rank::get).average().orElse(rank.get(n.key));}).thenComparingDouble(n->rank.get(n.key)).thenComparing(n->n.key));for(int i=0;i<group.size();i++)rank.put(group.get(i).key,(i+.5)/group.size());}
        }
        int maxSpan=0;for(var group:levels.values()){int span=0;for(Node n:group)span+=(vertical?w:height.applyAsInt(n))+gap;maxSpan=Math.max(maxSpan,Math.max(0,span-gap));}
        for(var entry:levels.entrySet()){
            List<Node> group=entry.getValue();int span=0;for(Node n:group)span+=(vertical?w:height.applyAsInt(n))+gap;
            int offset=(maxSpan-Math.max(0,span-gap))/2,maxHeight=0;
            for(Node n:group){int h=height.applyAsInt(n);out.put(n.key,vertical?new int[]{offset,primary}:new int[]{primary,offset});offset+=(vertical?w:h)+gap;maxHeight=Math.max(maxHeight,h);}
            primary+=(vertical?maxHeight:w)+lane;
        }return out;
    }
    static List<int[]> route(int ax,int ay,int bx,int by,boolean vertical,List<int[]> obstacles,int lane){
        if(vertical){List<int[]> swap=obstacles.stream().map(r->new int[]{r[1],r[0],r[3],r[2]}).toList();return route(ay,ax,by,bx,false,swap,lane).stream().map(p->new int[]{p[1],p[0]}).toList();}
        int dir=bx>=ax?1:-1,mid=ax+(bx-ax)/2;List<int[]> best=List.of();long cost=Long.MAX_VALUE;
        int[] mids={mid+lane,mid,ax+dir*5,bx-dir*5};
        for(int m:mids){if((m-ax)*dir<0||(bx-m)*dir<0)continue;List<int[]> p=List.of(new int[]{ax,ay},new int[]{m,ay},new int[]{m,by},new int[]{bx,by});if(clear(p,obstacles))return p;}
        int start=ax+dir*5,end=bx-dir*5;if((end-start)*dir<0)return detour(ax,ay,bx,by,obstacles);
        TreeSet<Integer> lanes=new TreeSet<>();lanes.add(Math.min(ay,by)-8);lanes.add(Math.max(ay,by)+8);for(int[] r:obstacles){lanes.add(r[1]-4);lanes.add(r[1]+r[3]+4);}
        for(int y:lanes.stream().sorted(Comparator.comparingLong(y->Math.abs((long)y-ay)+Math.abs((long)y-by))).limit(48).toList()){long d=Math.abs((long)y-ay)+Math.abs((long)y-by);if(d>=cost)continue;List<int[]> p=List.of(new int[]{ax,ay},new int[]{start,ay},new int[]{start,y},new int[]{end,y},new int[]{end,by},new int[]{bx,by});if(clear(p,obstacles)){best=p;cost=d;}}
        return best.isEmpty()?detour(ax,ay,bx,by,obstacles):best;
    }
    /** Bounded coordinate-compressed search, used only when cheap channels fail. */
    private static List<int[]> detour(int ax,int ay,int bx,int by,List<int[]> obstacles){
        TreeSet<Integer> xs=new TreeSet<>(),ys=new TreeSet<>();xs.add(ax);xs.add(bx);ys.add(ay);ys.add(by);
        for(int[] r:obstacles){xs.add(r[0]-4);xs.add(r[0]+r[2]+4);ys.add(r[1]-4);ys.add(r[1]+r[3]+4);}
        if((long)xs.size()*ys.size()>16000)return List.of();
        int[] x=xs.stream().mapToInt(Integer::intValue).toArray(),y=ys.stream().mapToInt(Integer::intValue).toArray();int ny=y.length,n=x.length*ny;
        int start=Arrays.binarySearch(x,ax)*ny+Arrays.binarySearch(y,ay),end=Arrays.binarySearch(x,bx)*ny+Arrays.binarySearch(y,by);
        long[] dist=new long[n];Arrays.fill(dist,Long.MAX_VALUE);int[] prev=new int[n];Arrays.fill(prev,-1);
        record Step(int index,long cost,long estimate){}
        PriorityQueue<Step> q=new PriorityQueue<>(Comparator.comparingLong(Step::estimate).thenComparingLong(Step::cost).thenComparingInt(Step::index));dist[start]=0;q.add(new Step(start,0,Math.abs((long)ax-bx)+Math.abs((long)ay-by)));
        int budget=3000;while(!q.isEmpty()&&budget-->0){Step st=q.remove();int u=st.index();if(st.cost()!=dist[u])continue;if(u==end)break;int i=u/ny,j=u%ny;
            for(int k=0;k<4;k++){int ii=i+(k==0?1:k==1?-1:0),jj=j+(k==2?1:k==3?-1:0);if(ii<0||ii>=x.length||jj<0||jj>=ny)continue;int v=ii*ny+jj;
                long cost=dist[u]+Math.abs((long)x[i]-x[ii])+Math.abs((long)y[j]-y[jj]);if(cost>=dist[v]||!clear(List.of(new int[]{x[i],y[j]},new int[]{x[ii],y[jj]}),obstacles))continue;
                dist[v]=cost;prev[v]=u;q.add(new Step(v,cost,cost+Math.abs((long)x[ii]-bx)+Math.abs((long)y[jj]-by)));
            }
        }
        if(start!=end&&prev[end]<0)return List.of();List<int[]> path=new ArrayList<>();for(int u=end;u>=0;u=prev[u])path.add(new int[]{x[u/ny],y[u%ny]});Collections.reverse(path);
        List<int[]> result=new ArrayList<>();for(int[] pt:path){int size=result.size();if(size>=2){int[] a=result.get(size-2),b=result.get(size-1);if((a[0]==b[0]&&b[0]==pt[0])||(a[1]==b[1]&&b[1]==pt[1]))result.removeLast();}result.add(pt);}return result;
    }
    static boolean clear(List<int[]> path,List<int[]> obstacles){for(int i=1;i<path.size();i++){int[] a=path.get(i-1),b=path.get(i);for(int[] r:obstacles){if(Math.max(a[0],b[0])>=r[0]&&Math.min(a[0],b[0])<=r[0]+r[2]&&Math.max(a[1],b[1])>=r[1]&&Math.min(a[1],b[1])<=r[1]+r[3])return false;}}return true;}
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
