package io.github.engineeringlogbook.core;

import java.util.*;

/** Pure calculation layer; amounts are items or millibuckets. No Minecraft dependencies. */
public final class Planner {
    public record Input(List<String> options, long amount) {
        public Input { options=List.copyOf(options); if(options.isEmpty() || amount<1) throw new IllegalArgumentException(); }
    }
    public record Method(String id, String output, long yield, List<Input> inputs, String machine,
                         double ticksAt64, double stressPerRpm, boolean kinetic, int rank, String note, double fixedTicks, List<String> reusable, Map<String,Long> coproducts) {
        public Method(String id,String output,long yield,List<Input> inputs,String machine,double ticksAt64,double stressPerRpm,boolean kinetic,int rank,String note){this(id,output,yield,inputs,machine,ticksAt64,stressPerRpm,kinetic,rank,note,0,List.of(),Map.of());}
        public Method(String id,String output,long yield,List<Input> inputs,String machine,double ticksAt64,double stressPerRpm,boolean kinetic,int rank,String note,double fixedTicks,List<String> reusable){this(id,output,yield,inputs,machine,ticksAt64,stressPerRpm,kinetic,rank,note,fixedTicks,reusable,Map.of());}
        public Method { coproducts=Map.copyOf(coproducts); inputs=List.copyOf(inputs); reusable=List.copyOf(reusable); if(!Double.isFinite(fixedTicks)||fixedTicks<0)throw new IllegalArgumentException(); if(yield<1 || !Double.isFinite(ticksAt64) || ticksAt64<=0 || !Double.isFinite(stressPerRpm) || stressPerRpm<0) throw new IllegalArgumentException(); }
    }
    public static final class Project {
        public String name="Nuevo plano", target="", projectId="";
        public long amount=64;
        public int minutes=5, rpm=64;
        public boolean automatic=true;
        public Map<String,String> methods=new HashMap<>(), alternatives=new HashMap<>();
        public Map<String,Integer> speeds=new HashMap<>();
        public Set<String> external=new HashSet<>(), done=new HashSet<>();
        public Map<String,int[]> positions=new HashMap<>();
        public Map<String,Integer> colors=new HashMap<>();
        public boolean expanded=false;
    }
    public static final class Node {
        public final String key, material;
        public Method method;
        public String reason="";
        public final Map<String,Long> children=new LinkedHashMap<>();
        public final List<String> chosenInputs=new ArrayList<>();
        public long demand, operations, produced, surplus, machines;
        public int depth, rpm, suggestedRpm;
        public double stress, utilization, seconds, rate;
        Node(String key,String material){this.key=key;this.material=material;}
    }
    public record Result(Map<String,Node> nodes, Map<String,Long> bases, long machines, double stress, int pending, List<String> warnings) {}
    public static final class Catalog {
        public final Map<String,List<Method>> methods=new TreeMap<>();
        public final Set<String> defaultBases=new HashSet<>();
        public record Expected(String recipe,String machine,double perOperation){public long operations(long target){return perOperation>0?(long)Math.min(CAP,Math.ceil(target/perOperation)):CAP;}}
        public final Map<String,List<Expected>> expected=new HashMap<>();
        public void addExpected(String output,String recipe,String machine,double perOperation){if(Double.isFinite(perOperation)&&perOperation>0)expected.computeIfAbsent(output,k->new ArrayList<>()).add(new Expected(recipe,machine,perOperation));}
        public void add(Method m){ methods.computeIfAbsent(m.output(), k->new ArrayList<>()).add(m); }
        public void sort(){ methods.values().forEach(l->l.sort(Comparator.comparingInt(Method::rank).thenComparingInt(m->m.inputs().size()).thenComparing(Method::id))); }
        public List<Method> forItem(String key){return methods.getOrDefault(key,List.of());}
    }
    private final Catalog catalog; private final Project p;
    private final Map<String,Node> nodes=new LinkedHashMap<>();
    private final List<String> warnings=new ArrayList<>();
    private final Set<String> visiting=new HashSet<>();
    private static final long CAP=1_000_000_000_000L;
    private Planner(Catalog c,Project p){catalog=c;this.p=p;}
    public static Result calculate(Catalog c,Project p){return new Planner(c,p).run();}
    static long plus(long a,long b){return Math.min(CAP,a+b);}
    static long times(long a,long b){return a==0||b==0?0:a>CAP/b?CAP:a*b;}
    public static long timesForDisplay(long operations,long amount){return times(operations,amount);}
    static long ceil(long a,long b){return a/b+(a%b==0?0:1);}
    private String external(String material,String reason){String key="external|"+reason+"|"+material; nodes.computeIfAbsent(key,k->{Node n=new Node(k,material);n.reason=reason;return n;});return key;}
    private String discover(String material,int depth){
        if(visiting.contains(material)) return external(material,"Ciclo: adquirir fuera");
        if(nodes.containsKey(material))return material;
        if(depth>35 || nodes.size()>350){if(!warnings.contains("Límite del grafo; hay ramas externas"))warnings.add("Límite del grafo; hay ramas externas");return external(material,"Límite del grafo");}
        Node n=new Node(material,material);nodes.put(material,n);
        if(p.external.contains(material)){n.reason="Material externo elegido";return material;}
        if(depth>0 && catalog.defaultBases.contains(material) && !p.methods.containsKey(material)){n.reason="Material base predeterminado";return material;}
        List<Method> methods=catalog.forItem(material);
        if(methods.isEmpty()){n.reason=catalog.expected.containsKey(material)?"Solo rendimiento probabilístico; no garantizado":"Sin método admitido";if(catalog.expected.containsKey(material))warn("Hay salidas aleatorias; consulta su rendimiento esperado, no se usan como suministro garantizado");return material;}
        String choice=p.methods.get(material);
        n.method=methods.stream().filter(m->m.id().equals(choice)).findFirst().orElse(null);
        if(n.method==null && p.automatic){
            n.method=methods.stream().filter(m->m.inputs().stream().noneMatch(i->i.options().stream().allMatch(o->o.equals(material)||visiting.contains(o)))).min(Comparator.comparingInt(m->m.rank()+(isReversible(m)?100:0))).orElse(methods.getFirst());
        }
        if(n.method==null){n.reason="Elegir método";return material;}
        visiting.add(material);
        for(int j=0;j<n.method.inputs().size();j++){
            Input input=n.method.inputs().get(j);String chosen=p.alternatives.get(n.method.id()+"#"+j);
            if(chosen==null || !input.options().contains(chosen))chosen=input.options().stream().filter(o->!visiting.contains(o)).findFirst().orElse(input.options().getFirst());
            n.chosenInputs.add(chosen);String child=discover(chosen,depth+1);n.children.merge(child,input.amount(),Planner::plus);
        }
        visiting.remove(material);return material;
    }
    private boolean isReversible(Method m){if(m.inputs().size()!=1 || m.inputs().getFirst().options().size()!=1)return false;String input=m.inputs().getFirst().options().getFirst();return catalog.forItem(input).stream().anyMatch(other->other.inputs().size()==1&&other.inputs().getFirst().options().contains(m.output())&&other.yield()*m.yield()==other.inputs().getFirst().amount()*m.inputs().getFirst().amount());}
    private Result run(){
        if(p.target==null||p.target.isBlank())return new Result(nodes,Map.of(),0,0,0,warnings);
        String root=discover(p.target,0);nodes.get(root).demand=Math.max(1,Math.min(1_000_000_000L,p.amount));
        Map<String,Integer> indegree=new LinkedHashMap<>();nodes.keySet().forEach(k->indegree.put(k,0));
        for(Node n:nodes.values())for(String child:n.children.keySet())indegree.merge(child,1,Integer::sum);
        ArrayDeque<String> queue=new ArrayDeque<>();indegree.forEach((k,v)->{if(v==0)queue.add(k);});
        Map<String,Long> bases=new TreeMap<>();long machines=0;double stress=0;int pending=0,processed=0;List<Node> order=new ArrayList<>();
        double time=Math.max(1,Math.min(1440,p.minutes))*60.0;
        while(!queue.isEmpty()){
            Node n=nodes.get(queue.remove());processed++;order.add(n);
            if(n.method==null){if(n.reason.equals("Elegir método"))pending++;else bases.merge(n.material,n.demand,Planner::plus);}
            else {
                Method m=n.method;n.operations=ceil(n.demand,m.yield());n.produced=times(n.operations,m.yield());n.surplus=n.produced-n.demand;
                n.rpm=Math.max(1,Math.min(256,p.speeds.getOrDefault(n.material,p.rpm)));
                n.seconds=duration(m,n.rpm);n.suggestedRpm=suggestedRpm(m,n.operations,p.minutes);double work=n.operations*n.seconds;
                n.machines=(m.machine().equals("Manual")||m.machine().equals("Cortapiedras"))?0:Math.max(1,(long)Math.ceil(work/time));
                n.utilization=n.machines==0?0:work/(n.machines*time);n.rate=m.yield()*60/n.seconds;
                n.stress=m.kinetic()?n.machines*n.rpm*m.stressPerRpm():0;
                machines=plus(machines,n.machines);stress+=n.stress;
                if(m.machine().equals("Manual")||m.machine().equals("Cortapiedras"))warn("Hay trabajo manual; no se incluye en máquinas/SU");
                for(var edge:n.children.entrySet()){Node child=nodes.get(edge.getKey());child.demand=plus(child.demand,times(n.operations,edge.getValue()));child.depth=Math.max(child.depth,n.depth+1);}
            }
            for(String child:n.children.keySet())if(indegree.merge(child,-1,Integer::sum)==0)queue.add(child);
        }
        if(processed!=nodes.size())warn("Ciclo no resuelto");
        if(nodes.values().stream().anyMatch(n->n.demand>=CAP || n.produced>=CAP))warn("Cantidad truncada por límite numérico");
        if(nodes.values().stream().anyMatch(n->n.reason.startsWith("Ciclo")))warn("Los ciclos se tratan como suministro externo");
        // Execute dependencies before their consumers, using only coproduct stock already generated.
        // This avoids free material from circular exchanges and leaves the graph's gross flow intact.
        Map<String,Long> credits=new HashMap<>();
        for(int i=order.size()-1;i>=0;i--){Node producer=order.get(i);if(producer.method==null||producer.operations==0)continue;
            for(var edge:producer.children.entrySet()){Node child=nodes.get(edge.getKey());if(child.method!=null||child.reason.startsWith("Ciclo")||p.external.contains(child.material))continue;
                long amount=times(producer.operations,edge.getValue());long credit=Math.min(amount,Math.min(bases.getOrDefault(child.material,0L),credits.getOrDefault(child.material,0L)));if(credit<=0)continue;
                credits.computeIfPresent(child.material,(k,v)->v-credit);bases.computeIfPresent(child.material,(k,v)->v-credit==0?null:v-credit);warn("Coproductos garantizados descontados del suministro externo; conexiones muestran demanda bruta");
            }
            for(var co:producer.method.coproducts().entrySet())if(co.getValue()>0)credits.merge(co.getKey(),times(producer.operations,co.getValue()),Planner::plus);
        }
        return new Result(nodes,bases,machines,stress,pending,List.copyOf(warnings));
    }
    private void warn(String s){if(!warnings.contains(s))warnings.add(s);}
    public static int suggestedRpm(Method m,long operations,int minutes){if(!m.kinetic())return 0;for(int rpm=1;rpm<=256;rpm++)if(operations*duration(m,rpm)<=Math.max(1,minutes)*60.0)return rpm;return -1;}
    public static double duration(Method m,int rpm){return Math.max(1,m.kinetic()?m.ticksAt64()*64.0/Math.max(1,rpm):m.ticksAt64())/20.0+m.fixedTicks()/20.0;}
}
