package io.github.engineeringlogbook.core;
import java.util.*;
/** Category-aware identity matching, independent of the recipe viewer implementation. */
public final class RecipeViewMatch {
    private RecipeViewMatch(){}
    public record Candidate(String id, String original, String backing, String category, boolean output, boolean signature) {}
    public static int score(String target,String category,Candidate c){
        if(!c.output())return 0;
        boolean known=category!=null&&!category.isEmpty();
        if(known&&!sameCategory(category,c.category()))return 0;
        if(target.equals(c.id()))return 100;
        if(target.equals(c.backing()))return 95;
        if(target.equals(c.original()))return 90;
        // Exact bridge convention from JEMI/TMRV; no suffix-only matches.
        int colon=target.indexOf(':');
        if(colon>0){String sub=target.substring(0,colon)+"/"+target.substring(colon+1);
            if(("toomanyrecipeviewers:/"+sub).equals(c.id())||("jei:/"+sub).equals(c.id()))return 85;
        }
        return known&&c.signature()?20:0;
    }
    public static boolean sameCategory(String a,String b){return Objects.equals(canonical(a),canonical(b));}
    private static String canonical(String s){if(s==null)return null;if(MechanicalPlanning.category(s))return "create:mechanical_crafting";return switch(s){case "create:compacting"->"create:packing";case "create:cutting"->"create:sawing";case "create:filling"->"create:spout_filling";case "create:emptying"->"create:draining";case "create:splashing"->"create:fan_washing";case "create:haunting"->"create:fan_haunting";case "create:mechanical_crafter"->"create:mechanical_crafting";default->s;};}
    /** Ambiguous semantic matches are not substituted for the selected recipe. */
    public static int choose(String target,String category,List<Candidate> candidates){
        int best=0,index=-1;
        for(int i=0;i<candidates.size();i++){int s=score(target,category,candidates.get(i));if(s>best){best=s;index=i;}else if(s>0&&s==best)index=-1;}
        return index;
    }
}
