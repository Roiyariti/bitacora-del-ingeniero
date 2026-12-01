package io.github.engineeringlogbook.core;
import java.util.List;
/** Registry names verified against Create 6.0.10; no virtual or live world mutation. */
public final class CasingRules {
 public record Parts(String casing,String mechanism){}
 public static boolean casing(String id){return "create:andesite_casing".equals(id)||"create:brass_casing".equals(id);}
 public static String encase(String casing,String mechanism){if(!casing(casing)||mechanism==null)return null;for(String part:List.of("shaft","cogwheel","large_cogwheel"))if(mechanism.equals("create:"+part))return casing.replace("_casing","_encased_")+part;return null;}
 public static Parts parts(String id){if(id==null)return null;for(String material:List.of("andesite","brass"))for(String part:List.of("shaft","cogwheel","large_cogwheel"))if(id.equals("create:"+material+"_encased_"+part))return new Parts("create:"+material+"_casing","create:"+part);return null;}
 public static boolean equivalent(String a,String b){if(a==null||b==null)return false;Parts pa=parts(a),pb=parts(b);return (pa==null?a:pa.mechanism()).equals(pb==null?b:pb.mechanism());}
 private CasingRules(){}
}
