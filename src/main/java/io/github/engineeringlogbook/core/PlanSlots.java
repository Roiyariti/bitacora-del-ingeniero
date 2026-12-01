package io.github.engineeringlogbook.core;
import java.util.*;import java.util.function.Function;
/** Bounded slot scan; corrupt data is returned verbatim for later recovery. */
public final class PlanSlots {
 public record Scan<T>(List<T> valid,List<String> damaged){}
 public static <T> Scan<T> scan(List<String> raw,Function<String,T> decode){List<T> valid=new ArrayList<>();List<String> damaged=new ArrayList<>();for(String s:raw){if(s==null||s.isEmpty())continue;try{valid.add(Objects.requireNonNull(decode.apply(s)));}catch(RuntimeException e){damaged.add(s);}}return new Scan<>(List.copyOf(valid),List.copyOf(damaged));}
 private PlanSlots(){}
}
