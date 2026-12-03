package io.github.engineeringlogbook.core;

import java.util.*;

/** Bounded virtual grid. No world or inventory mutations. */
public final class WorkshopDesign<S> {
    public static final int SIZE=32, LIMIT=Math.max(4096,Math.min(8192,Integer.getInteger("engineeringlogbook.workshopLimit",4096))), HISTORY=128;
    public record Cell(int x,int y,int z) {
        public boolean valid(){return x>=0&&y>=0&&z>=0&&x<SIZE&&y<SIZE&&z<SIZE;}
    }
    public record Bounds(int minX,int minY,int minZ,int maxX,int maxY,int maxZ) {}
    public record Link(Cell a,Cell b) {
        public Link { Objects.requireNonNull(a);Objects.requireNonNull(b);if(a.equals(b)||!a.valid()||!b.valid())throw new IllegalArgumentException("link endpoints");
            if(Comparator.comparingInt(Cell::x).thenComparingInt(Cell::y).thenComparingInt(Cell::z).compare(a,b)>0){Cell c=a;a=b;b=c;} }
        public boolean touches(Cell p){return a.equals(p)||b.equals(p);}
        public Cell other(Cell p){return a.equals(p)?b:a;}
    }
    private record Change<T>(Cell cell,T before,T after,Link link,boolean linkedBefore,boolean linkedAfter,boolean rpmChange,Integer rpmBefore,Integer rpmAfter) {
        Change(Cell cell,T before,T after,Link link,boolean linkedBefore,boolean linkedAfter){this(cell,before,after,link,linkedBefore,linkedAfter,false,null,null);}
    }
    private final Map<Cell,Integer> settings=new HashMap<>();
    private long revision;
    public long revision(){return revision;}
    private final java.util.function.Function<S,Integer> initialRpm;
    public WorkshopDesign(){this(s->null);}
    public WorkshopDesign(java.util.function.Function<S,Integer> initialRpm){this.initialRpm=Objects.requireNonNull(initialRpm);}
    private Map<Cell,Integer> motorSnapshot;
    public Map<Cell,Integer> motorSettings(){if(motorSnapshot==null)motorSnapshot=Map.copyOf(settings);return motorSnapshot;}
    public void loadMotorSettings(Map<Cell,Integer> data){var checked=new HashMap<Cell,Integer>();for(var e:data.entrySet())if(cells.containsKey(e.getKey())&&initialRpm.apply(cells.get(e.getKey()))!=null){if(e.getValue()==null||Math.abs((long)e.getValue())>256)throw new IllegalArgumentException("RPM inválida");checked.put(e.getKey(),e.getValue());}revision++;motorSnapshot=null;settings.clear();settings.putAll(checked);for(var e:cells.entrySet()){Integer v=initialRpm.apply(e.getValue());if(v!=null)settings.putIfAbsent(e.getKey(),v);}}
    private void applyRpm(Cell c,Integer v){revision++;motorSnapshot=null;if(v==null)settings.remove(c);else settings.put(c,v);}
    public boolean setMotor(Cell c,Integer v){if(v!=null&&(!cells.containsKey(c)||initialRpm.apply(cells.get(c))==null||Math.abs((long)v)>256))throw new IllegalArgumentException("RPM inválida");Integer old=settings.get(c);if(Objects.equals(old,v))return false;applyRpm(c,v);record(new Change<>(c,null,null,null,false,false,true,old,v));return true;}

    private final Map<Cell,S> cells=new LinkedHashMap<>();
    private final Set<Link> links=new LinkedHashSet<>();
    private final Deque<List<Change<S>>> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
    private List<Change<S>> stroke;
    public void beginStroke(){endStroke();stroke=new ArrayList<>();}
    public void endStroke(){if(stroke!=null&&!stroke.isEmpty())remember(List.copyOf(stroke));stroke=null;}
    private void remember(List<Change<S>> changes){undo.addLast(changes);while(undo.size()>HISTORY)undo.removeFirst();redo.clear();}
    /** Interpolate along a layer so fast pointer movements do not skip cells. */
    public boolean paintLine(Cell a,Cell b,S value){return paintLine(a,b,value,false);}
    public boolean paintLineEmpty(Cell a,Cell b,S value){return paintLine(a,b,value,true);}
    public boolean paintLineChecked(Cell a,Cell b,S value,java.util.function.Predicate<Cell> allowed){return paintLine(a,b,value,true,allowed);}
    private boolean paintLine(Cell a,Cell b,S value,boolean onlyEmpty){return paintLine(a,b,value,onlyEmpty,p->true);}
    private boolean paintLine(Cell a,Cell b,S value,boolean onlyEmpty,java.util.function.Predicate<Cell> allowed){
        if(a==null||b==null||!a.valid()||!b.valid()||a.y!=b.y)return false;
        boolean changed=false;int x=a.x,z=a.z,dx=Math.abs(b.x-x),dz=-Math.abs(b.z-z),sx=x<b.x?1:-1,sz=z<b.z?1:-1,err=dx+dz;
        while(true){Cell p=new Cell(x,a.y,z);if((!onlyEmpty||value==null||get(p)==null)&&allowed.test(p))changed|=put(p,value);if(x==b.x&&z==b.z)break;int e=2*err;if(e>=dz){err+=dz;x+=sx;}if(e<=dx){err+=dx;z+=sz;}}return changed;
    }
    private final Map<Cell,S> cellsView=Collections.unmodifiableMap(cells);
    private final Set<Link> linksView=Collections.unmodifiableSet(links);
    public Map<Cell,S> cells(){return cellsView;}
    public Set<Link> links(){return linksView;}
    public boolean link(Link link,boolean add){if(add&&(!cells.containsKey(link.a())||!cells.containsKey(link.b())||links.size()>=LIMIT*2))return false;
        if(links.contains(link)==add)return false;applyLink(link,add);record(new Change<>(null,null,null,link,!add,add));return true;}
    private void applyLink(Link link,boolean add){revision++;if(add)links.add(link);else links.remove(link);}
    private void record(Change<S> change){if(stroke!=null){stroke.add(change);redo.clear();}else remember(List.of(change));}
    public S get(Cell c){return cells.get(c);}
    public boolean put(Cell c,S value){
        if(!c.valid())return false;
        S old=cells.get(c);if(Objects.equals(old,value))return false;
        if(old==null&&value!=null&&cells.size()>=LIMIT)return false;
        boolean own=stroke==null;if(own)beginStroke();try{if(value==null)for(Link l:List.copyOf(links))if(l.touches(c))link(l,false);apply(c,value);record(new Change<>(c,old,value,null,false,false));
            Integer initial=value==null?null:initialRpm.apply(value);
            Integer previous=old==null?null:initialRpm.apply(old);
            if(initial==null)setMotor(c,null);else if(previous==null||!settings.containsKey(c))setMotor(c,initial);}finally{if(own)endStroke();}return true;
    }
    private void apply(Cell c,S v){revision++;if(v==null)cells.remove(c);else cells.put(c,v);}
    public boolean undo(){endStroke();if(undo.isEmpty())return false;var cs=undo.removeLast();for(int i=cs.size()-1;i>=0;i--){var c=cs.get(i);if(c.rpmChange)applyRpm(c.cell,c.rpmBefore);else if(c.link!=null)applyLink(c.link,c.linkedBefore);else apply(c.cell,c.before);}redo.addLast(cs);return true;}
    public boolean redo(){endStroke();if(redo.isEmpty())return false;var cs=redo.removeLast();for(var c:cs)if(c.rpmChange)applyRpm(c.cell,c.rpmAfter);else if(c.link!=null)applyLink(c.link,c.linkedAfter);else apply(c.cell,c.after);undo.addLast(cs);return true;}
    public void replace(Map<Cell,S> next){replace(next,Set.of());}
    public void replace(Map<Cell,S> next,Set<Link> nextLinks){
        if(next.size()>LIMIT||next.entrySet().stream().anyMatch(e->e.getKey()==null||!e.getKey().valid()||e.getValue()==null))throw new IllegalArgumentException("Diseño fuera de límites");
        if(nextLinks.size()>LIMIT*2||nextLinks.stream().anyMatch(l->!next.containsKey(l.a())||!next.containsKey(l.b())))throw new IllegalArgumentException("Enlaces fuera del diseño");
        var copy=new LinkedHashMap<>(next);var copyLinks=new LinkedHashSet<>(nextLinks);cells.clear();cells.putAll(copy);loadMotorSettings(Map.of());links.clear();links.addAll(copyLinks);undo.clear();redo.clear();stroke=null;
    }
    public Optional<Bounds> bounds(){if(cells.isEmpty())return Optional.empty();int a=SIZE,b=SIZE,c=SIZE,d=0,e=0,f=0;for(Cell p:cells.keySet()){a=Math.min(a,p.x);b=Math.min(b,p.y);c=Math.min(c,p.z);d=Math.max(d,p.x);e=Math.max(e,p.y);f=Math.max(f,p.z);}return Optional.of(new Bounds(a,b,c,d,e,f));}
    public <K> Map<K,Integer> count(java.util.function.Function<S,K> key){Map<K,Integer> m=new LinkedHashMap<>();cells.values().forEach(s->m.merge(key.apply(s),1,Integer::sum));return m;}
}
