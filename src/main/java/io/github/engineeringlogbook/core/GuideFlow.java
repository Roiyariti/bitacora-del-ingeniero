package io.github.engineeringlogbook.core;

import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import io.github.engineeringlogbook.core.Planner.*;

/** A dependency-first checklist. Inventory evidence is advisory, never consumed or double allocated. */
public final class GuideFlow {
    public enum State { DONE, LOCKED, AVAILABLE, READY }
    private static List<Node> legacyOrder(Result result){
        Map<String,Integer> remaining=new HashMap<>(); Map<String,List<String>> consumers=new HashMap<>();
        for(Node n:result.nodes().values()){
            int count=0;for(String k:n.children.keySet())if(result.nodes().containsKey(k)){count++;consumers.computeIfAbsent(k,v->new ArrayList<>()).add(n.key);}remaining.put(n.key,count);
        }
        PriorityQueue<String> q=new PriorityQueue<>();remaining.forEach((k,v)->{if(v==0)q.add(k);});List<Node> ordered=new ArrayList<>();
        while(!q.isEmpty()){String k=q.remove();ordered.add(result.nodes().get(k));for(String consumer:consumers.getOrDefault(k,List.of()))if(remaining.merge(consumer,-1,Integer::sum)==0)q.add(consumer);}
        if(ordered.size()!=result.nodes().size())throw new IllegalArgumentException("Unresolved dependency cycle");return List.copyOf(ordered);
    }
    /** Follow each consumer's ingredients as a coherent branch before switching to another branch. */
    public static List<Node> order(Result result){
        List<Node> ordered=new ArrayList<>();Set<String> seen=new HashSet<>(),active=new HashSet<>();
        for(Node n:result.nodes().values())visit(result,n,seen,active,ordered);
        return List.copyOf(ordered);
    }
    private static void visit(Result r,Node n,Set<String> seen,Set<String> active,List<Node> out){
        if(seen.contains(n.key))return;if(!active.add(n.key))throw new IllegalArgumentException("Unresolved dependency cycle");
        for(String child:n.children.keySet()){Node next=r.nodes().get(child);if(next!=null)visit(r,next,seen,active,out);}
        active.remove(n.key);seen.add(n.key);out.add(n);
    }
    /** Preserve the exact sequence and signature of sheets exported before 0.7.4. */
    public static List<Node> order(Result result,Project p){return p.guided&&p.guideOrder<2?legacyOrder(result):order(result);}
    public static State state(Node n,Set<String> done,Map<String,Long> stock){
        if(done.contains(n.key))return State.DONE;
        if(!done.containsAll(n.children.keySet()))return State.LOCKED;
        return !n.material.startsWith("fluid/")&&n.demand>0&&stock.getOrDefault(n.material,0L)>=n.demand?State.READY:State.AVAILABLE;
    }
    public static Set<String> toggle(Result result,String key,Set<String> previous){
        Node n=result.nodes().get(key);Set<String> next=new HashSet<>(previous);if(n==null)return next;
        if(next.remove(key)){for(Node step:order(result))if(!next.containsAll(step.children.keySet()))next.remove(step.key);}
        else if(next.containsAll(n.children.keySet()))next.add(key);
        return next;
    }
    /** Ordered, contiguous prefix only. Legacy non-sequential marks remain stored but hidden until gaps are filled. */
    public static Set<String> revealed(List<Node> steps,Set<String> done){
        Set<String> out=new LinkedHashSet<>();for(Node n:steps){if(!done.contains(n.key))break;out.add(n.key);}return Collections.unmodifiableSet(out);
    }
    public static boolean canAdvance(List<Node> steps,String key,Set<String> done){
        for(Node n:steps)if(!done.contains(n.key))return n.key.equals(key);return false;
    }
    /** Strict serial guide; rewinding removes all later confirmations, even independent ones. */
    public static Set<String> serialToggle(List<Node> steps,String key,Set<String> done){
        Set<String> next=new HashSet<>(done);boolean rewind=false;
        if(done.contains(key)){for(Node n:steps){if(n.key.equals(key))rewind=true;if(rewind)next.remove(n.key);}}
        else if(canAdvance(steps,key,done))next.add(key);
        return next;
    }
    public static State serialState(List<Node> steps,Node n,Set<String> done,Set<String> revealed,Map<String,Long> stock){
        if(revealed.contains(n.key))return State.DONE;
        if(!canAdvance(steps,n.key,done))return State.LOCKED;
        return state(n,done,stock);
    }
    public static String signature(Result result){
        StringBuilder b=new StringBuilder();for(Node n:legacyOrder(result)){
            b.append(n.key).append('\t').append(n.material).append('\t').append(n.demand).append('\t').append(n.rpm).append('\t').append(n.operations).append('\t').append(n.method==null?"-":n.method.id()).append('\t');
            if(n.method!=null)b.append(n.method.yield()).append(':').append(n.method.expectedYield()).append(':').append(n.method.machine()).append(':').append(n.machines).append(':').append(n.seconds).append(':').append(new TreeMap<>(n.method.coproducts())).append(':').append(n.method.reusable());
            b.append('\t').append(n.chosenInputs).append('\t').append(new TreeMap<>(n.children)).append('\n');
        }try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b.toString().getBytes(StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    /** Pin chosen recipes and ingredients, not the current inventory or UI state. */
    public static void freeze(Project p,Result r){
        if(!Planner.guideable(r))throw new IllegalArgumentException("Resuelve los ciclos o métodos pendientes antes de exportar");
        p.automatic=false;p.inventory=Map.of();p.done.clear();p.methods.clear();p.alternatives.clear();p.external.clear();p.speeds.clear();p.positions.clear();
        for(Node n:r.nodes().values())if(!n.key.startsWith("external|")){
            if(n.method==null){if(!n.reason.equals("Elegir método"))p.external.add(n.material);continue;}
            p.methods.put(n.material,n.method.id());p.speeds.put(n.material,n.rpm);
            for(int i=0;i<n.chosenInputs.size();i++)p.alternatives.put(n.method.id()+"#"+i,n.chosenInputs.get(i));
        }
        p.guided=true;p.guideOrder=2;p.projectId=UUID.randomUUID().toString();p.guideSignature=signature(r);
    }
    private GuideFlow(){}
}
