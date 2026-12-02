import io.github.engineeringlogbook.core.RecipeViewMatch;
import io.github.engineeringlogbook.core.RecipeViewMatch.Candidate;
import java.util.*;
public class RecipeViewMatchTest {
 static int n;
 static void check(boolean ok){n++;if(!ok)throw new AssertionError("check "+n);}
 public static void main(String[] args){
  String id="create:milling/cobblestone",mill="create:milling",crush="create:crushing";
  var a=new Candidate("toomanyrecipeviewers:/create/milling/cobblestone",id,id,mill,true,true);
  var b=new Candidate(id,id,id,crush,true,true);
  check(RecipeViewMatch.choose(id,mill,List.of(b,a))==1);
  check(RecipeViewMatch.choose(id,mill,List.of(a,b))==0);
  check(RecipeViewMatch.choose(id,mill,List.of(b))==-1);
  var c=new Candidate("test:other",id,"",mill,false,true);
  check(RecipeViewMatch.choose(id,mill,List.of(c))==-1);
  var d=new Candidate("test:unrelated","","",mill,true,false);
  check(RecipeViewMatch.choose(id,mill,List.of(d))==-1);
  var e=new Candidate("test:equivalent","","",mill,true,true);
  check(RecipeViewMatch.choose(id,mill,List.of(e))==0);
  check(RecipeViewMatch.choose(id,mill,List.of(e,e))==-1);
  check(RecipeViewMatch.choose(id,mill,List.of(e,a))==1);
  check(RecipeViewMatch.choose(id,null,List.of(e))==-1);
  for(String name:List.of("pressing","mixing","packing","sawing","fan_washing","fan_haunting","spout_filling","draining","deploying")){
   String cat="create:"+name, rid="create:"+name+"/test";
   var exact=new Candidate(rid,"","",cat,true,false);
   var wrong=new Candidate(rid,"","",mill,true,true);
   check(RecipeViewMatch.choose(rid,cat,List.of(wrong,exact))==1);
   check(RecipeViewMatch.choose(rid,cat,List.of(wrong))==-1);
  }
  System.out.println("RecipeViewMatchTest OK: "+n+" checks");
 }
}
