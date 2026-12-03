package io.github.engineeringlogbook.core;
import java.text.Normalizer;
import java.util.Locale;
public final class ItemSearch {
 private ItemSearch(){}
 private static final java.util.regex.Pattern MARKS=java.util.regex.Pattern.compile("\\p{M}+");
 private static final java.util.regex.Pattern SPACE=java.util.regex.Pattern.compile("\\s+");
 public static String normalize(String s){return MARKS.matcher(Normalizer.normalize(s,Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT).replace('_',' ').strip();}
 public static boolean matchesNormalized(String query,String name,String id){return matchesIndex(query,normalize(name+" "+id));}
 public static boolean matchesIndex(String query,String hay){return compiled(query).test(hay);}
 public static java.util.function.Predicate<String> compiled(String normalized){String[] tokens=SPACE.split(normalized);return hay->{for(String token:tokens)if(!hay.contains(token))return false;return true;};}
}
