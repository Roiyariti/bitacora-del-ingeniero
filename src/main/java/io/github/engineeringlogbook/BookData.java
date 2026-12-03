package io.github.engineeringlogbook;

import com.google.gson.*;
import io.github.engineeringlogbook.core.Planner.Project;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import java.util.*;

/** Server-owned, bounded item data. No client-local world file is used. */
public final class BookData {
 public static final int MAX=20, MAX_PAPER=64, MAX_PLAN=8192;
 private static final Gson GSON=new Gson();
 public static CompoundTag tag(ItemStack s){return s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();}
 public static int revision(ItemStack s){return tag(s).getInt("revision");}
 public static int paper(ItemStack s){return Math.max(0,Math.min(MAX_PAPER,tag(s).getInt("paper")));}
 private static io.github.engineeringlogbook.core.PlanSlots.Scan<Project> scan(ItemStack s){CompoundTag t=tag(s);List<String> raw=new ArrayList<>();for(int i=0;i<MAX;i++)raw.add(t.getString("plan"+i));return io.github.engineeringlogbook.core.PlanSlots.scan(raw,BookData::decode);}
 public static List<Project> plans(ItemStack s){return new ArrayList<>(scan(s).valid());}
 private static List<net.minecraft.nbt.Tag> brokenTags(ItemStack s){CompoundTag t=tag(s);List<net.minecraft.nbt.Tag> out=new ArrayList<>();for(int i=0;i<MAX;i++){String key="plan"+i;var raw=t.get(key);if(raw==null)continue;if(!(raw instanceof net.minecraft.nbt.StringTag)){out.add(raw.copy());continue;}String json=t.getString(key);if(json.isEmpty())continue;try{decode(json);}catch(RuntimeException e){out.add(raw.copy());}}return out;}
 public static int damaged(ItemStack s){return brokenTags(s).size();}
 public static String encode(Project p){JsonObject obj=GSON.toJsonTree(p).getAsJsonObject();if(p.projectId==null||p.projectId.isBlank())obj.remove("projectId");if(!p.expandBases)obj.remove("expandBases");if(!p.guided){obj.remove("guided");obj.remove("guideSignature");obj.remove("guideOrder");}if(p.guideOrder==0)obj.remove("guideOrder");if(p.goal==null||p.goal==io.github.engineeringlogbook.core.Planner.Goal.BALANCED)obj.remove("goal");String json=GSON.toJson(obj);if(json.length()>MAX_PLAN)throw new IllegalArgumentException("Plano demasiado grande");return json;}
 public static Project decode(String json){
  if(json==null||json.length()>MAX_PLAN)throw new IllegalArgumentException("Tamaño inválido");
  Project p=GSON.fromJson(json,Project.class);if(p==null||p.target==null||p.target.isBlank()||p.target.length()>256||p.name==null||p.name.length()>64||p.amount<1||p.amount>1_000_000_000L||p.minutes<1||p.minutes>1440||p.rpm<1||p.rpm>256)throw new IllegalArgumentException("Plano inválido");
  if(p.methods==null||p.alternatives==null||p.speeds==null||p.external==null||p.done==null||p.positions==null||p.colors==null)throw new IllegalArgumentException("Datos incompletos");
  for(var m:List.of(p.methods,p.alternatives,p.speeds,p.positions,p.colors))if(m.size()>512||m.containsKey(null)||m.containsValue(null))throw new IllegalArgumentException("Mapa inválido");
  if(p.external.size()>512||p.done.size()>512||p.external.contains(null)||p.done.contains(null))throw new IllegalArgumentException("Lista inválida");
  for(int rpm:p.speeds.values())if(rpm<1||rpm>256)throw new IllegalArgumentException("RPM inválida");
  for(int[] xy:p.positions.values())if(xy.length!=2||Math.abs((long)xy[0])>100000||Math.abs((long)xy[1])>100000)throw new IllegalArgumentException("Posición inválida");
  if(p.goal==null)p.goal=io.github.engineeringlogbook.core.Planner.Goal.BALANCED;
  if(p.guideOrder<0||p.guideOrder>2)throw new IllegalArgumentException("Invalid guide order");
  if(p.guideSignature==null)p.guideSignature="";if(p.guided&&!p.guideSignature.matches("[0-9a-f]{64}"))throw new IllegalArgumentException("Invalid guide signature");
  if(p.projectId==null)p.projectId="";if(!p.projectId.isBlank())UUID.fromString(p.projectId);
  encode(p); // validate normalized representation before exposing it through network
  return p;
 }
 public static void write(ItemStack stack,List<Project> plans,int paper){
  if(plans.size()>MAX)throw new IllegalArgumentException("Libro lleno");
  CompoundTag t=tag(stack);
  // Preserve unreadable entries in their own bounded slots; never overwrite a damaged original.
  List<net.minecraft.nbt.Tag> broken=brokenTags(stack);
  if(plans.size()+broken.size()>MAX)throw new IllegalArgumentException("Libro lleno; contiene planos dañados conservados");
  List<String> encoded=new ArrayList<>();for(Project p:plans)encoded.add(encode(p));
  for(int i=0;i<MAX;i++)t.remove("plan"+i);
  for(int i=0;i<encoded.size();i++)t.putString("plan"+i,encoded.get(i));
  for(int i=0;i<broken.size();i++)t.put("plan"+(plans.size()+i),broken.get(i));
  t.putInt("paper",Math.max(0,Math.min(MAX_PAPER,paper)));t.putInt("revision",t.getInt("revision")+1);stack.set(DataComponents.CUSTOM_DATA,CustomData.of(t));
 }
 private BookData(){}
}
