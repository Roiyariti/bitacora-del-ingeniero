package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;

import io.github.engineeringlogbook.core.Planner;
import io.github.engineeringlogbook.core.AssemblyPlan;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import java.util.*;
import java.lang.reflect.Method;

/** Reads recipes synchronized by the game; optional Create/EMI adapters have no hard linkage. */
final class RecipeCatalog {
    record Profile(String label,String block,double ticks,double fallback,boolean kinetic,int rank) {}
    record Output(String key,long amount) {}
    record Yield(String key,long amount,double chance) {}
    private final Map<String,List<Yield>> recipeYields=new HashMap<>();
    List<Yield> yields(Planner.Method m){List<Yield> known=recipeYields.get(m.id());if(known!=null&&!known.isEmpty())return known;List<Yield> list=new ArrayList<>();list.add(new Yield(m.output(),m.yield(),m.probabilistic()?Double.NaN:1));m.coproducts().forEach((k,v)->list.add(new Yield(k,v,1)));return list;}
    private static RecipeCatalog cached;private static java.lang.ref.WeakReference<Object> cachedLevel=new java.lang.ref.WeakReference<>(null);private static List<?> cachedRecipes;private static Object cachedLanguage;
    static RecipeCatalog shared(Minecraft mc){if(mc.level==null)return new RecipeCatalog(mc);List<?> collection=List.copyOf(mc.level.getRecipeManager().getRecipes());Object language=net.minecraft.locale.Language.getInstance();if(cached==null||cachedLevel.get()!=mc.level||!collection.equals(cachedRecipes)||cachedLanguage!=language){cached=new RecipeCatalog(mc);cachedLevel=new java.lang.ref.WeakReference<>(mc.level);cachedRecipes=collection;cachedLanguage=language;}return cached;}
    static void invalidate(){cached=null;cachedLevel.clear();cachedRecipes=null;cachedLanguage=null;}
    private List<String> searchOrder;private final Map<String,String> searchNames=new HashMap<>();
    List<String> search(String query){if(searchOrder==null||searchOrder.size()!=labels.size()){searchNames.clear();labels.keySet().forEach(k->searchNames.put(k,io.github.engineeringlogbook.core.ItemSearch.normalize(name(k)+" "+k)));searchOrder=labels.keySet().stream().sorted(Comparator.comparing(this::name,String.CASE_INSENSITIVE_ORDER).thenComparing(k->k)).toList();}String q=io.github.engineeringlogbook.core.ItemSearch.normalize(query);var predicate=io.github.engineeringlogbook.core.ItemSearch.compiled(q);return q.isBlank()?searchOrder:searchOrder.stream().filter(k->predicate.test(searchNames.get(k))).toList();}

    final Planner.Catalog catalog=new Planner.Catalog();
    final Map<String,AssemblyPlan> assemblies=new HashMap<>();
    List<String> equipment(Planner.Method m){var a=assemblies.get(m.id());return a==null?(io.github.engineeringlogbook.core.MechanicalPlanning.crafters(m)>0?java.util.Collections.nCopies(io.github.engineeringlogbook.core.MechanicalPlanning.crafters(m),"create:mechanical_crafter"):ProcessVisual.equipment(m.machine())):a.steps().stream().map(AssemblyPlan.Step::machine).toList();}
    final Map<String,ItemStack> icons=new HashMap<>();
    final Map<String,Fluid> fluids=new HashMap<>();
    final Map<String,String> labels=new HashMap<>();
    final Map<String,String> viewCategories=new HashMap<>();
    final Set<String> deterministicViews=new HashSet<>();
    final Map<String,String> referenceIds=new HashMap<>();
    private final Map<String,Object> referenceRecipes=new HashMap<>();
    private Object referenceManager; private Object referenceList;
    private boolean emiAbsent;private final Set<String> mechanicalEmiIds=new HashSet<>();private boolean mechanicalChanged;private int referenceCursor;private List<?> indexing=List.of();
    boolean indexing(){return referenceCursor<indexing.size();}
    int scanned, skipped, stochastic, unsupported, stressFallbacks,syntheticAdded,syntheticRejected;
    private static final Map<String,Profile> PROFILES=Map.ofEntries(
        Map.entry("crushing",new Profile("Trituradoras","crushing_wheel",160,8,true,1)),
        Map.entry("milling",new Profile("Molino","millstone",120,4,true,2)),
        Map.entry("pressing",new Profile("Prensa","mechanical_press",100,8,true,1)),
        Map.entry("compacting",new Profile("Prensa + cuenco","mechanical_press",120,8,true,1)),
        Map.entry("mixing",new Profile("Mezclador + cuenco","mechanical_mixer",120,4,true,1)),
        Map.entry("cutting",new Profile("Sierra","mechanical_saw",100,4,true,1)),
        Map.entry("deploying",new Profile("Aplicador","deployer",100,4,true,3)),
        Map.entry("filling",new Profile("Surtidor","spout",40,0,false,2)),
        Map.entry("emptying",new Profile("Desagüe","item_drain",40,0,false,2)),
        Map.entry("splashing",new Profile("Ventilador: lavado","encased_fan",150,2,true,2)),
        Map.entry("haunting",new Profile("Ventilador: almas","encased_fan",150,2,true,2)),
        Map.entry("sandpaper_polishing",new Profile("Manual","",80,0,false,9)),
        Map.entry("item_application",new Profile("Manual","",20,0,false,9))
    );
    private static final Set<String> CONSUMPTION_UNCERTAIN=Set.of("deploying","item_application","sandpaper_polishing");
    RecipeCatalog(Minecraft mc){
        if(mc.level==null)return;
        for(RecipeHolder<?> holder:mc.level.getRecipeManager().getRecipes()){
            scanned++;
            try { read(holder,mc); } catch(Exception|LinkageError e){skipped++;}
        }
        for(var f:List.of(Fluids.WATER,Fluids.LAVA)){fluidKey(new FluidStack(f,1000));}
        for(var item:BuiltInRegistries.ITEM){if(item!=Items.AIR)itemKey(new ItemStack(item));}
        for(var entry:icons.entrySet()){
            ItemStack stack=entry.getValue();
            if(stack.is(net.minecraft.tags.ItemTags.LOGS)||stack.is(net.minecraft.tags.ItemTags.LEAVES)||stack.is(net.minecraft.tags.ItemTags.SAPLINGS)||stack.is(net.minecraft.tags.ItemTags.SAND)||stack.is(net.minecraft.tags.ItemTags.WOOL))catalog.defaultBases.add(entry.getKey());
        }
        catalog.defaultBases.addAll(List.of("minecraft:cobblestone","minecraft:deepslate","minecraft:cobbled_deepslate","minecraft:stone","minecraft:gravel","minecraft:clay_ball","minecraft:raw_iron","minecraft:raw_gold","minecraft:raw_copper","create:raw_zinc","minecraft:coal","minecraft:redstone","minecraft:diamond","minecraft:quartz","minecraft:lapis_lazuli","minecraft:emerald","minecraft:wheat","minecraft:sugar_cane","minecraft:bone","minecraft:string","minecraft:slime_ball","minecraft:blaze_rod","minecraft:leather","minecraft:egg","minecraft:honeycomb","fluid/minecraft:water","fluid/minecraft:lava"));
        addRenewableExtraction();
        readSyntheticEmi();
        catalog.sort();
    }
    /** Synthetic EMI-only recipes with unambiguous item semantics. No guesses for world interaction, fuel, repair or machines. */
    private void readSyntheticEmi(){
        try{Class<?> api=Class.forName("dev.emi.emi.api.EmiApi"),reload=Class.forName("dev.emi.emi.runtime.EmiReloadManager"),rt=Class.forName("dev.emi.emi.api.recipe.EmiRecipe"),mt=Class.forName("dev.emi.emi.api.recipe.EmiRecipeManager"),it=Class.forName("dev.emi.emi.api.stack.EmiIngredient"),st=Class.forName("dev.emi.emi.api.stack.EmiStack"),cats=Class.forName("dev.emi.emi.api.recipe.VanillaEmiRecipeCategories");
            if(!Boolean.TRUE.equals(reload.getMethod("isLoaded").invoke(null)))return;
            Object manager=api.getMethod("getRecipeManager").invoke(null),craft=cats.getField("CRAFTING").get(null),stone=cats.getField("STONECUTTING").get(null);
            Set<String> known=new HashSet<>();catalog.methods.values().forEach(l->l.forEach(m->known.add(m.id())));
            for(Object r:(List<?>)mt.getMethod("getRecipes").invoke(manager)){
                if(syntheticAdded>=2048)break;
                Object cat=rt.getMethod("getCategory").invoke(r);if(cat!=craft&&cat!=stone)continue;
                try{Object raw=rt.getMethod("getId").invoke(r);if(raw==null||known.contains(raw.toString())||rt.getMethod("getBackingRecipe").invoke(r)!=null||!Boolean.TRUE.equals(rt.getMethod("supportsRecipeTree").invoke(r)))continue;
                    if(!((List<?>)rt.getMethod("getCatalysts").invoke(r)).isEmpty()){syntheticRejected++;continue;}
                    List<Planner.Input> inputs=new ArrayList<>();boolean valid=true;
                    for(Object in:(List<?>)rt.getMethod("getInputs").invoke(r)){
                        if(Boolean.TRUE.equals(it.getMethod("isEmpty").invoke(in)))continue;long amount=((Number)it.getMethod("getAmount").invoke(in)).longValue();if(amount<1||amount>1_000_000||((Number)it.getMethod("getChance").invoke(in)).doubleValue()!=1){valid=false;break;}
                        List<String> opts=new ArrayList<>();for(Object stack:(List<?>)it.getMethod("getEmiStacks").invoke(in)){String key=plainEmiItem(st,stack);if(key==null){valid=false;break;}opts.add(key);}if(!valid||opts.isEmpty()){valid=false;break;}inputs.add(new Planner.Input(opts.stream().distinct().sorted().toList(),amount));
                    }
                    if(!valid||inputs.isEmpty()||inputs.size()>64){syntheticRejected++;continue;}
                    List<?> outputs=(List<?>)rt.getMethod("getOutputs").invoke(r);if(outputs.size()!=1){syntheticRejected++;continue;}Object out=outputs.getFirst();String output=plainEmiItem(st,out);long amount=((Number)st.getMethod("getAmount").invoke(out)).longValue();if(output==null||amount<1||amount>1_000_000||inputs.stream().anyMatch(i->i.options().contains(output))){syntheticRejected++;continue;}
                    catalog.add(new Planner.Method(raw.toString(),output,amount,inputs,cat==craft?"Manual":"Cortapiedras",20,0,false,9,UiText.t("Receta sintética EMI, tiempo orientativo; semántica de ítems simples.")));known.add(raw.toString());syntheticAdded++;
                }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){syntheticRejected++;}
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){/* EMI optional, native catalog retained */}
    }
    /** Index unmodelled EMI recipes for inspection only, not as guaranteed manufacturing methods. */
    boolean refreshEmiReferences(){
        if(emiAbsent)return false;
        try{
            Class<?> api=Class.forName("dev.emi.emi.api.EmiApi"),reload=Class.forName("dev.emi.emi.runtime.EmiReloadManager"),rt=Class.forName("dev.emi.emi.api.recipe.EmiRecipe"),mt=Class.forName("dev.emi.emi.api.recipe.EmiRecipeManager"),it=Class.forName("dev.emi.emi.api.stack.EmiIngredient"),st=Class.forName("dev.emi.emi.api.stack.EmiStack"),ct=Class.forName("dev.emi.emi.api.recipe.EmiRecipeCategory");
            if(!Boolean.TRUE.equals(reload.getMethod("isLoaded").invoke(null)))return false;
            Object manager=api.getMethod("getRecipeManager").invoke(null);List<?> all=(List<?>)mt.getMethod("getRecipes").invoke(manager);
            if(referenceManager!=manager||referenceList!=all){
            catalog.clearReferences();if(!mechanicalEmiIds.isEmpty()){catalog.methods.values().forEach(l->l.removeIf(m->mechanicalEmiIds.contains(m.id())));catalog.methods.entrySet().removeIf(e->e.getValue().isEmpty());mechanicalEmiIds.forEach(recipeYields::remove);mechanicalEmiIds.forEach(viewCategories::remove);mechanicalEmiIds.clear();mechanicalChanged=true;}referenceRecipes.clear();referenceIds.clear();recipeYields.keySet().removeIf(k->k.startsWith("engineeringlogbook:emi_reference/"));referenceManager=manager;referenceList=all;indexing=all;referenceCursor=0;}
            if(!indexing()){if(mechanicalChanged){catalog.sort();mechanicalChanged=false;revision++;return true;}return false;}
            long deadline=System.nanoTime()+3_000_000L;int processed=0;
            while(indexing()&&processed++<96&&(processed==1||System.nanoTime()<deadline)){int serial=referenceCursor;Object r=indexing.get(referenceCursor++);try{
                Object raw=rt.getMethod("getId").invoke(r);String id=raw==null?"":raw.toString();String localId="engineeringlogbook:emi_reference/"+serial;Object category=rt.getMethod("getCategory").invoke(r);String cat=ct.getMethod("getId").invoke(category).toString();String label=((net.minecraft.network.chat.Component)ct.getMethod("getName").invoke(category)).getString();
                String backing=EmiRecipePreview.backing(r,rt);String original=EmiRecipePreview.original(r);
                List<Planner.Input> inputs=new ArrayList<>();
                for(Object in:(List<?>)rt.getMethod("getInputs").invoke(r)){
                    long amount=((Number)it.getMethod("getAmount").invoke(in)).longValue();if(amount<1||amount>1_000_000)continue;
                    List<String> options=new ArrayList<>();for(Object stack:(List<?>)it.getMethod("getEmiStacks").invoke(in)){String key=referenceKey(st,stack);if(key!=null)options.add(key);}if(!options.isEmpty())inputs.add(new Planner.Input(options.stream().distinct().toList(),amount));
                }
                List<Yield> referenceYields=new ArrayList<>();
                for(Object out:(List<?>)rt.getMethod("getOutputs").invoke(r)){String key=referenceKey(st,out);long amount=((Number)st.getMethod("getAmount").invoke(out)).longValue();double chance=((Number)st.getMethod("getChance").invoke(out)).doubleValue();if(key!=null&&amount>0&&Double.isFinite(chance)&&chance>=0&&chance<=1)referenceYields.add(new Yield(key,amount,chance));}
                if(!referenceYields.isEmpty())recipeYields.put(localId,List.copyOf(referenceYields));
                try{promoteMechanical(r,rt,it,st,cat,id,original,backing);}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}

                for(Object out:(List<?>)rt.getMethod("getOutputs").invoke(r)){
                    String key=referenceKey(st,out);long amount=((Number)st.getMethod("getAmount").invoke(out)).longValue();if(key==null||amount<1||amount>1_000_000)continue;
                    if(catalog.forItem(key).stream().anyMatch(m->io.github.engineeringlogbook.core.RecipeViewMatch.score(m.id(),viewCategories.get(m.id()),new io.github.engineeringlogbook.core.RecipeViewMatch.Candidate(id,original,backing,cat,true,false))>0))continue;
                    double chance=((Number)st.getMethod("getChance").invoke(out)).doubleValue();if(!Double.isFinite(chance)||chance<=0||chance>1)continue;double expected=chance<1?amount*chance:0;
                    catalog.addReference(new Planner.Method(localId,key,amount,inputs,label,20,0,false,99,"",0,List.of(),Map.of(),expected));referenceIds.put(localId,id.isBlank()?cat:id);referenceRecipes.put(localId,r);
                }
            }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){syntheticRejected++;}}
            if(!indexing()&&mechanicalChanged){catalog.sort();mechanicalChanged=false;revision++;}
            return !indexing();
        }catch(ClassNotFoundException e){emiAbsent=true;}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        return false;
    }
    int revision;
    private void promoteMechanical(Object recipe,Class<?> rt,Class<?> it,Class<?> st,String category,String id,String original,String backing)throws ReflectiveOperationException{
        if(!io.github.engineeringlogbook.core.MechanicalPlanning.category(category)||id.isBlank())return;
        String stable=!backing.isBlank()?backing:!original.isBlank()?original:id;
        // A foreign catalyst may be a reusable tool or an additional condition, not a consumed ingredient.
        for(Object catalyst:(List<?>)rt.getMethod("getCatalysts").invoke(recipe)){
            for(Object stack:(List<?>)it.getMethod("getEmiStacks").invoke(catalyst))if(!"create:mechanical_crafter".equals(plainEmiItem(st,stack)))return;
        }
        List<?> outputs=(List<?>)rt.getMethod("getOutputs").invoke(recipe);
        if(outputs.size()!=1)return;Object out=outputs.getFirst();String output=plainEmiItem(st,out);long quantity=((Number)st.getMethod("getAmount").invoke(out)).longValue();
        if(output==null||quantity<1||quantity>1_000_000||catalog.forItem(output).stream().anyMatch(m->m.id().equals(stable)))return;
        List<Planner.Input> inputs=new ArrayList<>();
        for(Object ingredient:(List<?>)rt.getMethod("getInputs").invoke(recipe)){
            if(Boolean.TRUE.equals(it.getMethod("isEmpty").invoke(ingredient)))continue;
            long amount=((Number)it.getMethod("getAmount").invoke(ingredient)).longValue();
            if(amount<1||amount>256||((Number)it.getMethod("getChance").invoke(ingredient)).doubleValue()!=1)return;
            List<String> options=new ArrayList<>();for(Object stack:(List<?>)it.getMethod("getEmiStacks").invoke(ingredient)){String key=plainEmiItem(st,stack);if(key==null)return;options.add(key);}
            if(options.isEmpty()||inputs.size()+amount>256)return;
            inputs.addAll(io.github.engineeringlogbook.core.MechanicalPlanning.expandSlots(options,amount));
        }
        if(inputs.isEmpty()||inputs.size()>256||inputs.stream().anyMatch(i->i.options().contains(output)))return;
        // The JEI/EMI category provides the crafter shape for the preview. Never guess a shape from a flat list.
        addMechanical(stable,output,quantity,inputs);mechanicalEmiIds.add(stable);viewCategories.put(stable,category);referenceRecipes.put(stable,recipe);referenceIds.put(stable,id);mechanicalChanged=true;
    }
    Object referenceRecipe(String id,Object manager){return referenceManager==manager?referenceRecipes.get(id):null;}
    String displayRecipeId(String id){return referenceIds.getOrDefault(id,id);}
    private String referenceKey(Class<?> st,Object stack)throws ReflectiveOperationException{
        ItemStack item=(ItemStack)st.getMethod("getItemStack").invoke(stack);if(item!=null&&!item.isEmpty())return itemKey(item);
        Object key=st.getMethod("getKey").invoke(stack);return key instanceof Fluid f&&f!=Fluids.EMPTY?fluidKey(new FluidStack(f,1000)):null;
    }
    private String plainEmiItem(Class<?> stackType,Object stack)throws ReflectiveOperationException{
        if(((Number)stackType.getMethod("getChance").invoke(stack)).doubleValue()!=1)return null;
        Object remainder=stackType.getMethod("getRemainder").invoke(stack);if(remainder!=null&&!Boolean.TRUE.equals(stackType.getMethod("isEmpty").invoke(remainder)))return null;
        Object patch=stackType.getMethod("getComponentChanges").invoke(stack);if(!(patch instanceof net.minecraft.core.component.DataComponentPatch changes)||!changes.isEmpty())return null;
        ItemStack item=(ItemStack)stackType.getMethod("getItemStack").invoke(stack);return item==null||item.isEmpty()?null:itemKey(item);
    }
    /** Renewable extraction is a planning method, never places blocks or operates machines. */
    private void addRenewableExtraction(){
        Profile drill=new Profile("Taladro mecánico","mechanical_drill",1,4,true,1);
        double impact=stress(drill);
        catalog.add(new Planner.Method("engineeringlogbook:extract_cobblestone","minecraft:cobblestone",1,List.of(),drill.label,40,impact,true,0,UiText.t("Generador de adoquín. Duración orientativa; no simula el flujo de líquidos."),30,List.of("minecraft:water_bucket","minecraft:lava_bucket")));
        catalog.add(new Planner.Method("engineeringlogbook:extract_basalt","minecraft:basalt",1,List.of(),drill.label,25,impact,true,0,UiText.t("Generador de basalto. Duración orientativa."),30,List.of("minecraft:lava_bucket","minecraft:soul_soil","minecraft:blue_ice")));
    }
    private void read(RecipeHolder<?> holder,Minecraft mc)throws Exception{
        Recipe<?> recipe=holder.value();
        
        ResourceLocation type=BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
        if(type==null){unsupported++;return;}
        String path=type.getPath();boolean create=type.getNamespace().equals("create");
        if(create)viewCategories.put(holder.id().toString(),"create:"+switch(path){case "compacting"->"packing";case "cutting"->"sawing";case "filling"->"spout_filling";case "emptying"->"draining";case "splashing"->"fan_washing";case "haunting"->"fan_haunting";default->path;});
        if(create&&path.equals("sequenced_assembly")){readAssembly(holder,recipe);return;}
        if(recipe instanceof ShapedRecipe shaped&&(create&&path.equals("mechanical_crafting")||ResourceLocation.fromNamespaceAndPath("create","mechanical_crafting").equals(BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer())))){readMechanical(holder,shaped,mc);return;}
        if(!create && recipe.isSpecial()){unsupported++;return;}
        Profile profile;
        if(create){profile=PROFILES.get(path);if(profile==null){unsupported++;return;}}
        else if(recipe instanceof AbstractCookingRecipe cook){profile=new Profile(switch(path){case "blasting"->"Alto horno";case "smoking"->"Ahumador";case "campfire_cooking"->"Hoguera";default->"Horno";},"",Math.max(1,cook.getCookingTime()),0,false,5);}
        else if(recipe instanceof StonecutterRecipe)profile=new Profile("Cortapiedras","",20,0,false,8);
        else if(recipe instanceof CraftingRecipe)profile=new Profile("Manual","",20,0,false,8);
        else {unsupported++;return;}
        // Applying or polishing can retain tools. They are deliberately excluded until catalyst semantics are implemented.
        if(create && CONSUMPTION_UNCERTAIN.contains(path)){unsupported++;return;}
        List<Planner.Input> inputs=new ArrayList<>();
        for(Ingredient i:recipe.getIngredients()){
            if(i.isEmpty())continue;
            List<String> options=Arrays.stream(i.getItems()).filter(s->!s.isEmpty()).map(this::itemKey).distinct().sorted().toList();
            if(options.isEmpty()){skipped++;return;}
            inputs.add(new Planner.Input(options,1));
        }
        double ticks=profile.ticks;String note=create?UiText.t("Tiempo aproximado; depende de la máquina y transporte."):"";
        List<Yield> rawYields=new ArrayList<>();List<Output> outputs=new ArrayList<>();Map<String,Double> expectedYields=new LinkedHashMap<>();Map<String,Long> nominalYields=new LinkedHashMap<>();boolean random=false;
        if(create){
            for(Object f:iter(call(recipe,"getFluidIngredients"))){if(!(f instanceof SizedFluidIngredient fluid)){skipped++;return;}
                List<String> options=Arrays.stream(fluid.getFluids()).filter(s->!s.isEmpty()).map(this::fluidKey).distinct().sorted().toList();
                if(options.isEmpty()){skipped++;return;}inputs.add(new Planner.Input(options,fluid.amount()));}
            for(Object result:iter(call(recipe,"getRollableResults"))){
                ItemStack stack=(ItemStack)call(result,"getStack");double chance=((Number)call(result,"getChance")).doubleValue();
                if(stack.isEmpty())continue;if(Double.isFinite(chance)&&chance>=0&&chance<=1)rawYields.add(new Yield(itemKey(stack),stack.getCount(),chance));if(chance<1.0){random=true;stochastic++;if(Double.isFinite(chance)&&chance>0){String key=itemKey(stack);expectedYields.merge(key,stack.getCount()*chance,Double::sum);nominalYields.merge(key,(long)stack.getCount(),Long::sum);catalog.addExpected(key,holder.id().toString(),profile.label,stack.getCount()*chance);}note+=UiText.t(" Salida aleatoria: ")+itemKey(stack)+" ("+String.format(Locale.ROOT,"%.2f",stack.getCount()*chance)+UiText.t(" esperadas/op; no garantizadas).");continue;}outputs.add(new Output(itemKey(stack),stack.getCount()));
            }
            for(Object f:iter(call(recipe,"getFluidResults")))if(f instanceof FluidStack fluid&&!fluid.isEmpty()){outputs.add(new Output(fluidKey(fluid),fluid.getAmount()));rawYields.add(new Yield(fluidKey(fluid),fluid.getAmount(),1));}
            int duration=((Number)call(recipe,"getProcessingDuration")).intValue();
            if(duration>0)ticks=duration;
            Object heat=call(recipe,"getRequiredHeat");if(heat!=null&&!heat.toString().equalsIgnoreCase("none"))note+=UiText.t(" Calor: ")+heat;
        } else {
            ItemStack stack=recipe.getResultItem(mc.level.registryAccess());if(!stack.isEmpty())outputs.add(new Output(itemKey(stack),stack.getCount()));
            if(recipe instanceof AbstractCookingRecipe)note=UiText.t("No incluye combustible ni tiempo de transporte.");
            if(recipe instanceof CraftingRecipe)note=UiText.t("No descuenta recipientes devueltos o herramientas reutilizables.");
        }
        if(!rawYields.isEmpty())recipeYields.put(holder.id().toString(),List.copyOf(rawYields));
        if(inputs.isEmpty()||(outputs.isEmpty()&&expectedYields.isEmpty())){unsupported++;return;}
        if(!random&&create&&!CONSUMPTION_UNCERTAIN.contains(path)&&outputs.size()==1)deterministicViews.add(holder.id().toString());
        Map<String,Long> yields=new LinkedHashMap<>();for(Output out:outputs)yields.merge(out.key,out.amount,Long::sum);
        double su=profile.kinetic?stress(profile):0;
        if(path.equals("crushing") && create){su*=2;note+=UiText.t(" Una estación incluye dos ruedas trituradoras.");}
        if(yields.size()>1)note+=UiText.t(" Coproductos: crédito conservador solo en suministro externo independiente.");
        for(var out:expectedYields.entrySet()){
            if(yields.containsKey(out.getKey())||inputs.stream().anyMatch(i->i.options().contains(out.getKey())))continue;
            catalog.add(new Planner.Method(holder.id().toString(),out.getKey(),nominalYields.get(out.getKey()),inputs,profile.label,ticks,su,profile.kinetic,profile.rank,note,0,List.of(),yields,out.getValue()));
        }
        for(var out:yields.entrySet()){
            if(inputs.stream().anyMatch(i->i.options().size()==1 && i.options().getFirst().equals(out.getKey())))continue;
            Map<String,Long> coproducts=new LinkedHashMap<>(yields);coproducts.remove(out.getKey());
            catalog.add(new Planner.Method(holder.id().toString(),out.getKey(),out.getValue(),inputs,profile.label,ticks,su,profile.kinetic,profile.rank,note,0,List.of(),coproducts));
        }
    }
    private void readMechanical(RecipeHolder<?> holder,ShapedRecipe recipe,Minecraft mc){
        List<Planner.Input> inputs=new ArrayList<>();
        for(Ingredient ingredient:recipe.getIngredients()){
            if(ingredient.isEmpty())continue;
            List<String> keys=Arrays.stream(ingredient.getItems()).filter(s->!s.isEmpty()).map(this::itemKey).distinct().sorted().toList();
            if(keys.isEmpty()){skipped++;return;}inputs.add(new Planner.Input(keys,1));
        }
        ItemStack out=recipe.getResultItem(mc.level.registryAccess());
        if(out.isEmpty()||inputs.isEmpty()||inputs.size()>256){unsupported++;return;}
        addMechanical(holder.id().toString(),itemKey(out),out.getCount(),inputs);
    }
    private void addMechanical(String id,String output,long amount,List<Planner.Input> inputs){
        if(catalog.forItem(output).stream().anyMatch(m->m.id().equals(id)))return;
        if(inputs.stream().anyMatch(i->i.options().contains(output)))return;
        double impact=stress(new Profile("Elaboración mecánica","mechanical_crafter",120,2,true,2));
        catalog.add(io.github.engineeringlogbook.core.MechanicalPlanning.method(id,output,amount,inputs,impact));
        viewCategories.put(id,"create:mechanical_crafting");
        recipeYields.put(id,List.of(new Yield(output,amount,1)));
    }
    private Planner.Input assemblyInput(Ingredient ingredient){
        List<String> options=Arrays.stream(ingredient.getItems()).filter(i->!i.isEmpty()).map(this::itemKey).distinct().sorted().toList();
        return new Planner.Input(options,1);
    }
    private void readAssembly(RecipeHolder<?> holder,Recipe<?> recipe)throws Exception{
        String id=holder.id().toString();
        Ingredient base=(Ingredient)call(recipe,"getIngredient");
        ItemStack transition=(ItemStack)call(recipe,"getTransitionalItem");
        if(transition.isEmpty()){unsupported++;return;}
        int loops=((Number)call(recipe,"getLoops")).intValue();List<AssemblyPlan.Step> steps=new ArrayList<>();
        for(Object wrapper:iter(call(recipe,"getSequence"))){
            if(!(call(wrapper,"getRecipe") instanceof Recipe<?> step)){unsupported++;return;}
            ResourceLocation type=BuiltInRegistries.RECIPE_TYPE.getKey(step.getType());
            if(type==null||!type.getNamespace().equals("create")||!Set.of("deploying","pressing").contains(type.getPath())){unsupported++;return;}
            String path=type.getPath();Profile profile=PROFILES.get(path);List<Planner.Input> additions=new ArrayList<>();
            if(step.getIngredients().isEmpty()||!step.getIngredients().getFirst().test(transition)){unsupported++;return;}
            if(path.equals("deploying")){
                if(Boolean.TRUE.equals(call(step,"shouldKeepHeldItem"))||step.getIngredients().size()!=2){unsupported++;return;}
                additions.add(assemblyInput((Ingredient)call(step,"getRequiredHeldItem")));
            }else if(step.getIngredients().size()!=1){unsupported++;return;}
            if(iter(call(step,"getFluidIngredients")).iterator().hasNext()||iter(call(step,"getFluidResults")).iterator().hasNext()){unsupported++;return;}
            int outputs=0;for(Object out:iter(call(step,"getRollableResults"))){ItemStack stack=(ItemStack)call(out,"getStack");if(!stack.is(transition.getItem())||stack.getCount()!=1||((Number)call(out,"getChance")).doubleValue()!=1){unsupported++;return;}outputs++;}if(outputs!=1){unsupported++;return;}
            double duration=((Number)call(step,"getProcessingDuration")).doubleValue();
            steps.add(new AssemblyPlan.Step("create:"+profile.block(),additions,duration>0?duration:profile.ticks(),stress(profile)));
        }
        List<AssemblyPlan.Reward> rewards=new ArrayList<>();
        for(Object out:iter(recipe.getClass().getField("resultPool").get(recipe))){ItemStack stack=(ItemStack)call(out,"getStack");double weight=((Number)call(out,"getChance")).doubleValue();if(stack.isEmpty()||!Double.isFinite(weight)||weight<0){unsupported++;return;}if(weight>0)rewards.add(new AssemblyPlan.Reward(itemKey(stack),stack.getCount(),weight));}
        if(rewards.isEmpty()){unsupported++;return;}
        AssemblyPlan plan=new AssemblyPlan(id,assemblyInput(base),loops,steps,rewards,itemKey(transition));
        Planner.Method method=plan.method(UiText.t("Ensamblaje por ciclos; rendimiento esperado y tiempos estimados."));
        catalog.add(method);assemblies.put(id,plan);
        recipeYields.put(id,rewards.stream().map(r->new Yield(r.item(),r.count(),plan.chance(r))).toList());
        if(method.probabilistic())stochastic++;
    }
    private double stress(Profile p){
        try{Block block=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create",p.block));
            Class<?> cls=Class.forName("com.simibubi.create.api.stress.BlockStressValues");
            double v=((Number)cls.getMethod("getImpact",Block.class).invoke(null,block)).doubleValue();if(Double.isFinite(v)&&v>=0)return v;
        }catch(ReflectiveOperationException|LinkageError e){/* use clearly labelled fallback */}
        stressFallbacks++;return p.fallback;
    }
    private static String cleanName(String s){String plain=net.minecraft.ChatFormatting.stripFormatting(s);return plain==null?"":plain;}
    private String itemKey(ItemStack stack){String key=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();icons.putIfAbsent(key,stack.copyWithCount(1));labels.putIfAbsent(key,cleanName(stack.getHoverName().getString()));return key;}
    private String fluidKey(FluidStack stack){String key="fluid/"+BuiltInRegistries.FLUID.getKey(stack.getFluid());labels.putIfAbsent(key,cleanName(stack.getHoverName().getString()));fluids.putIfAbsent(key,stack.getFluid());return key;}
    String name(String key){Fluid f=fluids.get(key);if(f!=null)return cleanName(new FluidStack(f,1000).getHoverName().getString());ItemStack stack=icons.get(key);return stack==null?labels.getOrDefault(key,key):cleanName(stack.getHoverName().getString());}
    Fluid fluid(String key){if(!key.startsWith("fluid/"))return Fluids.EMPTY;Fluid f=fluids.get(key);if(f!=null)return f;try{return BuiltInRegistries.FLUID.get(ResourceLocation.parse(key.substring(6)));}catch(RuntimeException ex){return Fluids.EMPTY;}}
    ItemStack icon(String key){if(!key.startsWith("fluid/"))return icons.getOrDefault(key,ItemStack.EMPTY);Fluid f=fluid(key);if(f==Fluids.EMPTY)return ItemStack.EMPTY;var bucket=f.getBucket();return bucket==Items.AIR||bucket==Items.BUCKET?ItemStack.EMPTY:new ItemStack(bucket);}
    String unit(String key){return key.startsWith("fluid/")?" mB":"";}
    private static Object call(Object obj,String name)throws ReflectiveOperationException{return obj.getClass().getMethod(name).invoke(obj);}
    private static Iterable<?> iter(Object obj){if(obj instanceof Iterable<?> it)return it;throw new IllegalArgumentException("Not a list");}
    /** Open the exact selected recipe when its public EMI ID or backing recipe matches. */
    String emiMethod(Planner.Node node){
        if(node==null)return UiText.t("EMI no disponible");
        if(node.method==null)return emi(node.material)?"":UiText.t("EMI no disponible");
        try{
            Class<?> api=Class.forName("dev.emi.emi.api.EmiApi");
            Class<?> recipeType=Class.forName("dev.emi.emi.api.recipe.EmiRecipe");
            Object manager=api.getMethod("getRecipeManager").invoke(null);
            Object exact=EmiRecipePreview.resolve(this,node,manager);
            if(exact!=null){var mc=Minecraft.getInstance();var before=mc.screen;api.getMethod("displayRecipe",recipeType).invoke(null,exact);if(EmiReturn.track(mc,before,api))return "";}
        }catch(ReflectiveOperationException|LinkageError|RuntimeException ignored){}
        return emi(node.material)?UiText.t("Receta exacta no encontrada: se mostraron alternativas del producto"):UiText.t("Receta exacta no encontrada y EMI no abrió recetas");
    }
    Object emiEntry(String key)throws ReflectiveOperationException{
        ItemStack stack=icon(key);Class<?> emiStack=Class.forName("dev.emi.emi.api.stack.EmiStack");Object entry=null;
        if(key.startsWith("fluid/")){
            Fluid f=fluid(key);if(f==Fluids.EMPTY)return null;
            for(Method m:emiStack.getMethods())if(m.getName().equals("of")&&java.lang.reflect.Modifier.isStatic(m.getModifiers())){Class<?>[] t=m.getParameterTypes();try{if(t.length==1&&t[0]==Fluid.class)entry=m.invoke(null,f);else if(t.length==1&&t[0]==FluidStack.class)entry=m.invoke(null,new FluidStack(f,1000));else if(t.length==2&&t[0]==Fluid.class&&t[1]==long.class)entry=m.invoke(null,f,1000L);}catch(ReflectiveOperationException|RuntimeException ignored){}if(entry!=null)break;}
            return entry; // Do not silently substitute a bucket recipe for a fluid.
        }
        return stack.isEmpty()?null:emiStack.getMethod("of",ItemStack.class).invoke(null,stack);
    }
    boolean emi(String key){
        try{Class<?> api=Class.forName("dev.emi.emi.api.EmiApi");Object entry=emiEntry(key);if(entry==null)return false;
            var mc=Minecraft.getInstance();var before=mc.screen;
            for(Method method:api.getMethods())if(method.getName().equals("displayRecipes")&&method.getParameterCount()==1&&method.getParameterTypes()[0].isInstance(entry)){method.invoke(null,entry);return EmiReturn.track(mc,before,api);}
        }catch(ReflectiveOperationException|LinkageError|RuntimeException ex){return false;}return false;
    }
}
