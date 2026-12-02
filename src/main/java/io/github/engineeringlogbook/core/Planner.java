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
    public enum Goal { BALANCED, MATERIALS, SPEED, STRESS, MACHINES }
    public static final class Project {
        public Goal goal=Goal.BALANCED;
        /** Optional session-only snapshot, used for recipe choice, never as guaranteed supply. */
        public Map<String,Long> inventory=Map.of();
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
    private final Catalog catalog; private final Project p; private final Map<String,String> trial;
    private final Map<String,Node> nodes=new LinkedHashMap<>();
    private final List<String> warnings=new ArrayList<>();
    private final Set<String> visiting=new HashSet<>();
    private static final long CAP=1_000_000_000_000L;
    private Planner(Catalog c,Project p,Map<String,String> trial){catalog=c;this.p=p;this.trial=trial;}
    public static Result calculate(Catalog c,Project p){
        Result initial=new Planner(c,p,Map.of()).run();
        if(!p.automatic||p.goal==null||(p.goal==Goal.BALANCED&&p.inventory.isEmpty())||initial.nodes().isEmpty())return initial;
        return optimize(c,p,initial);
    }
    /** Evaluate a single recipe within the complete plan, without editing the project. */
    public static Result compare(Catalog c,Project p,String material,String id){return compare(c,p,calculate(c,p),material,id);}
    /** Keep current choices for reachable stages, but allow new dependencies to resolve normally. */
    public static Result compare(Catalog c,Project p,Result current,String material,String id){
        Map<String,String> overrides=new HashMap<>();
        for(Node n:current.nodes().values())if(n.method!=null)overrides.put(n.material,n.method.id());
        overrides.put(material,id);return new Planner(c,p,overrides).run();
    }
    public record Metrics(long items,long fluid,double workSeconds,double stress,long machines,int unresolved,long cycleDemand,long infestedDemand){}
    public static Metrics metrics(Result r){
        long items=0,fluid=0,cycle=0,infested=0;double work=0;int unresolved=r.pending();
        for(var e:r.bases().entrySet())if(e.getKey().startsWith("fluid/"))fluid=plus(fluid,e.getValue());else items=plus(items,e.getValue());
        for(Node n:r.nodes().values()){
            if(n.method!=null)work+=n.operations*n.seconds;
            else if(n.reason.startsWith("Ciclo")||n.reason.startsWith("Límite")){cycle=plus(cycle,n.demand);unresolved++;}
        }
        for(Node n:r.nodes().values())if(isInfested(n.material))infested=plus(infested,n.demand);
        return new Metrics(items,fluid,work,r.stress(),r.machines(),unresolved,cycle,infested);
    }
    private static int compareMetrics(Metrics a,Metrics b,Goal goal){
        int cmp=Integer.compare(a.unresolved,b.unresolved);if(cmp!=0)return cmp;
        cmp=Long.compare(a.cycleDemand,b.cycleDemand);if(cmp!=0)return cmp;
        cmp=Long.compare(a.infestedDemand,b.infestedDemand);if(cmp!=0)return cmp;
        cmp=switch(goal){case MATERIALS->Long.compare(a.items,b.items);case SPEED->Double.compare(a.workSeconds,b.workSeconds);case STRESS->Double.compare(a.stress,b.stress);case MACHINES->Long.compare(a.machines,b.machines);default->0;};
        if(cmp!=0)return cmp;
        cmp=Long.compare(a.items,b.items);if(cmp!=0)return cmp;
        cmp=Long.compare(a.fluid,b.fluid);if(cmp!=0)return cmp;
        cmp=Double.compare(a.workSeconds,b.workSeconds);if(cmp!=0)return cmp;
        cmp=Double.compare(a.stress,b.stress);if(cmp!=0)return cmp;
        return Long.compare(a.machines,b.machines);
    }
    /** Bounded greedy search, comparing full dependency graphs. Manual recipe locks always win. */
    private static Result optimize(Catalog c,Project p,Result best){
        Map<String,String> chosen=new HashMap<>();int budget=32;
        Set<String> visited=new HashSet<>();
        while(budget>0){
            Node node=best.nodes().values().stream().filter(n->n.method!=null&&!p.methods.containsKey(n.material)&&!visited.contains(n.material)&&c.forItem(n.material).size()>1).findFirst().orElse(null);
            if(node==null)break;visited.add(node.material);
            for(Method m:c.forItem(node.material)){
                if(budget==0)break;if(m.id().equals(best.nodes().get(node.material).method.id()))continue;
                Map<String,String> candidate=new HashMap<>(chosen);candidate.put(node.material,m.id());budget--;
                Result evaluated=new Planner(c,p,candidate).run();
                if(compareWithInventory(evaluated,best,p)<0){best=evaluated;chosen=candidate;}
            }
        }
        return best;
    }
    private static long missingItems(Result r,Map<String,Long> inventory){long n=0;for(var e:r.bases().entrySet())if(!e.getKey().startsWith("fluid/"))n=plus(n,Math.max(0,e.getValue()-Math.max(0,inventory.getOrDefault(e.getKey(),0L))));return n;}
    private static int compareWithInventory(Result a,Result b,Project p){Metrics x=metrics(a),y=metrics(b);if(!p.inventory.isEmpty()&&x.unresolved()==y.unresolved()&&x.cycleDemand()==y.cycleDemand()&&x.infestedDemand()==y.infestedDemand()){int c=Long.compare(missingItems(a,p.inventory),missingItems(b,p.inventory));if(c!=0)return c;}return compareMetrics(x,y,p.goal);}
    static long plus(long a,long b){return a>=CAP-b?CAP:a+b;}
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
        if(depth>0 && catalog.defaultBases.contains(material) && !p.methods.containsKey(material)&&!trial.containsKey(material)){n.reason="Material base predeterminado";return material;}
        List<Method> methods=catalog.forItem(material);
        if(methods.isEmpty()){n.reason=catalog.expected.containsKey(material)?"Solo rendimiento probabilístico; no garantizado":"Sin método admitido";if(catalog.expected.containsKey(material))warn("Hay salidas aleatorias; consulta su rendimiento esperado, no se usan como suministro garantizado");return material;}
        String choice=trial.getOrDefault(material,p.methods.get(material));
        n.method=methods.stream().filter(m->m.id().equals(choice)).findFirst().orElse(null);
        if(n.method==null && p.automatic){
            n.method=methods.stream().filter(m->m.inputs().stream().noneMatch(i->i.options().stream().allMatch(o->o.equals(material)||visiting.contains(o)))).min(Comparator.comparingInt(m->m.rank()+(isReversible(m)?100:0)+ingredientPenalty(m))).orElse(methods.getFirst());
        }
        if(n.method==null){n.reason="Elegir método";return material;}
        visiting.add(material);
        for(int j=0;j<n.method.inputs().size();j++){
            Input input=n.method.inputs().get(j);String chosen=p.alternatives.get(n.method.id()+"#"+j);
            if(chosen==null || !input.options().contains(chosen))chosen=input.options().stream().filter(o->!visiting.contains(o)).min(Comparator.comparingInt(o->isInfested(o)?1:0)).orElse(input.options().getFirst());
            n.chosenInputs.add(chosen);String child=discover(chosen,depth+1);n.children.merge(child,input.amount(),Planner::plus);
        }
        visiting.remove(material);return material;
    }
    /** Infested blocks are niche survival inputs; retain recipes, but prefer ordinary supply. */
    public static boolean isInfested(String key){return key.startsWith("minecraft:infested_");}
    private static int ingredientPenalty(Method m){return m.inputs().stream().anyMatch(i->i.options().stream().allMatch(Planner::isInfested))?1000:0;}
    public static List<Method> alternatives(Catalog c,String material){return c.forItem(material).stream().sorted(Comparator.comparingInt(Planner::ingredientPenalty).thenComparingInt(Method::rank).thenComparing(Method::id)).toList();}
    /** Explicit selection clears external override; no other recipe locks are changed. */
    public static void selectMethod(Catalog c,Project p,String material,String id){
        if(c.forItem(material).stream().noneMatch(m->m.id().equals(id)))throw new IllegalArgumentException("Unknown recipe");
        if(!Objects.equals(p.methods.get(material),id)||p.external.contains(material))p.done.remove(material);
        p.external.remove(material);p.methods.put(material,id);
    }
    /** Preview the same calculation that applying this lock will trigger. */
    public static Result previewMethod(Catalog c,Project p,String material,String id){
        Project copy=new Project();copy.target=p.target;copy.amount=p.amount;copy.minutes=p.minutes;copy.rpm=p.rpm;copy.goal=p.goal;copy.automatic=p.automatic;copy.inventory=Map.copyOf(p.inventory);
        copy.methods.putAll(p.methods);copy.external.addAll(p.external);copy.alternatives.putAll(p.alternatives);copy.speeds.putAll(p.speeds);
        selectMethod(c,copy,material,id);return calculate(c,copy);
    }
    private boolean isReversible(Method m){if(m.inputs().size()!=1 || m.inputs().getFirst().options().size()!=1)return false;String input=m.inputs().getFirst().options().getFirst();return catalog.forItem(input).stream().anyMatch(other->other.inputs().size()==1&&other.inputs().getFirst().options().contains(m.output())&&java.math.BigInteger.valueOf(other.yield()).multiply(java.math.BigInteger.valueOf(m.yield())).equals(java.math.BigInteger.valueOf(other.inputs().getFirst().amount()).multiply(java.math.BigInteger.valueOf(m.inputs().getFirst().amount()))));}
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
