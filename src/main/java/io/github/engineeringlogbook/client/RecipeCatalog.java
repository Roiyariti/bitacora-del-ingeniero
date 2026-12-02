package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;

import io.github.engineeringlogbook.core.Planner;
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
    final Planner.Catalog catalog=new Planner.Catalog();
    final Map<String,ItemStack> icons=new HashMap<>();
    final Map<String,Fluid> fluids=new HashMap<>();
    final Map<String,String> labels=new HashMap<>();
    final Map<String,String> viewCategories=new HashMap<>();
    final Set<String> deterministicViews=new HashSet<>();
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
    private String plainEmiItem(Class<?> stackType,Object stack)throws ReflectiveOperationException{
        if(((Number)stackType.getMethod("getChance").invoke(stack)).doubleValue()!=1)return null;
        Object remainder=stackType.getMethod("getRemainder").invoke(stack);if(remainder!=null&&!Boolean.TRUE.equals(stackType.getMethod("isEmpty").invoke(remainder)))return null;
        Object patch=stackType.getMethod("getComponentChanges").invoke(stack);if(patch==null||!Boolean.TRUE.equals(patch.getClass().getMethod("isEmpty").invoke(patch)))return null;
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
        List<Output> outputs=new ArrayList<>();boolean random=false;
        if(create){
            for(Object f:iter(call(recipe,"getFluidIngredients"))){if(!(f instanceof SizedFluidIngredient fluid)){skipped++;return;}
                List<String> options=Arrays.stream(fluid.getFluids()).filter(s->!s.isEmpty()).map(this::fluidKey).distinct().sorted().toList();
                if(options.isEmpty()){skipped++;return;}inputs.add(new Planner.Input(options,fluid.amount()));}
            for(Object result:iter(call(recipe,"getRollableResults"))){
                ItemStack stack=(ItemStack)call(result,"getStack");double chance=((Number)call(result,"getChance")).doubleValue();
                if(stack.isEmpty())continue;if(chance<0.999999){random=true;stochastic++;catalog.addExpected(itemKey(stack),holder.id().toString(),profile.label,stack.getCount()*chance);note+=UiText.t(" Salida aleatoria: ")+itemKey(stack)+" ("+String.format(Locale.ROOT,"%.2f",stack.getCount()*chance)+UiText.t(" esperadas/op; no garantizadas).");continue;}outputs.add(new Output(itemKey(stack),stack.getCount()));
            }
            for(Object f:iter(call(recipe,"getFluidResults")))if(f instanceof FluidStack fluid&&!fluid.isEmpty())outputs.add(new Output(fluidKey(fluid),fluid.getAmount()));
            int duration=((Number)call(recipe,"getProcessingDuration")).intValue();
            if(duration>0)ticks=duration;
            Object heat=call(recipe,"getRequiredHeat");if(heat!=null&&!heat.toString().equalsIgnoreCase("none"))note+=UiText.t(" Calor: ")+heat;
        } else {
            ItemStack stack=recipe.getResultItem(mc.level.registryAccess());if(!stack.isEmpty())outputs.add(new Output(itemKey(stack),stack.getCount()));
            if(recipe instanceof AbstractCookingRecipe)note=UiText.t("No incluye combustible ni tiempo de transporte.");
            if(recipe instanceof CraftingRecipe)note=UiText.t("No descuenta recipientes devueltos o herramientas reutilizables.");
        }
        if(inputs.isEmpty()||outputs.isEmpty()){unsupported++;return;}
        if(!random&&create&&!CONSUMPTION_UNCERTAIN.contains(path)&&outputs.size()==1)deterministicViews.add(holder.id().toString());
        Map<String,Long> yields=new LinkedHashMap<>();for(Output out:outputs)yields.merge(out.key,out.amount,Long::sum);
        double su=profile.kinetic?stress(profile):0;
        if(path.equals("crushing") && create){su*=2;note+=UiText.t(" Una estación incluye dos ruedas trituradoras.");}
        if(yields.size()>1)note+=UiText.t(" Coproductos: crédito conservador solo en suministro externo independiente.");
        for(var out:yields.entrySet()){
            if(inputs.stream().anyMatch(i->i.options().size()==1 && i.options().getFirst().equals(out.getKey())))continue;
            Map<String,Long> coproducts=new LinkedHashMap<>(yields);coproducts.remove(out.getKey());
            catalog.add(new Planner.Method(holder.id().toString(),out.getKey(),out.getValue(),inputs,profile.label,ticks,su,profile.kinetic,profile.rank,note,0,List.of(),coproducts));
        }
    }
    private double stress(Profile p){
        try{Block block=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create",p.block));
            Class<?> cls=Class.forName("com.simibubi.create.api.stress.BlockStressValues");
            double v=((Number)cls.getMethod("getImpact",Block.class).invoke(null,block)).doubleValue();if(Double.isFinite(v)&&v>=0)return v;
        }catch(ReflectiveOperationException|LinkageError e){/* use clearly labelled fallback */}
        stressFallbacks++;return p.fallback;
    }
    private String itemKey(ItemStack stack){String key=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();icons.putIfAbsent(key,stack.copyWithCount(1));labels.putIfAbsent(key,stack.getHoverName().getString());return key;}
    private String fluidKey(FluidStack stack){String key="fluid/"+BuiltInRegistries.FLUID.getKey(stack.getFluid());labels.putIfAbsent(key,stack.getHoverName().getString());fluids.putIfAbsent(key,stack.getFluid());return key;}
    String name(String key){Fluid f=fluids.get(key);if(f!=null)return new FluidStack(f,1000).getHoverName().getString();ItemStack stack=icons.get(key);return stack==null?labels.getOrDefault(key,key):stack.getHoverName().getString();}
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
