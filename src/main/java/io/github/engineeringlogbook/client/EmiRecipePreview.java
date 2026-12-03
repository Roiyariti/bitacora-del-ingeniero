package io.github.engineeringlogbook.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.engineeringlogbook.core.Planner.Node;
import io.github.engineeringlogbook.core.RecipeViewMatch;
import io.github.engineeringlogbook.UiText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import java.lang.reflect.Method;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Optional EMI integration. TMRV recipes use the same widget API as native EMI recipes. */
final class EmiRecipePreview {
    private static final Logger LOG=LoggerFactory.getLogger("engineeringlogbook/emi-preview");
    private record Key(String id,String output){}
    private record Panel(int width,int height,List<?> widgets){}
    private final Map<Key,Optional<Panel>> cache=new LinkedHashMap<>(64,.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Key,Optional<Panel>> e){return size()>96;}
    };
    private Object manager,recipeList;private int catalogRevision=-1;
    private Method render;
    private record ManagerApi(Method loaded,Method manager,Method recipes){}
    private ManagerApi managerApi;
    private ManagerApi managerApi()throws ReflectiveOperationException{if(managerApi==null){var api=Class.forName("dev.emi.emi.api.EmiApi");var reload=Class.forName("dev.emi.emi.runtime.EmiReloadManager");var mt=Class.forName("dev.emi.emi.api.recipe.EmiRecipeManager");managerApi=new ManagerApi(reload.getMethod("isLoaded"),api.getMethod("getRecipeManager"),mt.getMethod("getRecipes"));}return managerApi;}
    private final Map<Class<?>,Skin> skins=new HashMap<>();
    private interface Skin { void draw(Object widget,GuiGraphics g,int mx,int my,float delta)throws ReflectiveOperationException; }
    private boolean absent;
    private List<Component> hovered=List.of();
    void beginFrame(){hovered=List.of();}
    boolean renderHover(GuiGraphics g,Font font,int mx,int my){if(hovered.isEmpty())return false;g.renderComponentTooltip(font,hovered,mx,my);return true;}
    private record HoverApi(Class<?> slot,Method bounds,Method contains,Method stack,Method empty,Method stacks,Method name,Method amount,Method chance,Method tooltip,Method widgetTooltip,Method id,Method itemStack,java.lang.reflect.Field output){}
    private HoverApi hoverApi;private boolean hoverUnavailable;
    private final Map<Class<?>,Optional<java.lang.reflect.Field>> tooltipTextFields=new HashMap<>();
    private List<Component> providerTooltip(Object widget,int mx,int my,HoverApi a){List<Component> lines=new ArrayList<>();try{
        for(Object element:(List<?>)a.widgetTooltip.invoke(widget,mx,my)){if(element==null)continue;var field=tooltipTextFields.computeIfAbsent(element.getClass(),type->{for(Class<?> c=type;c!=null;c=c.getSuperclass())for(var f:c.getDeclaredFields())if(net.minecraft.util.FormattedCharSequence.class.isAssignableFrom(f.getType()))try{f.setAccessible(true);return Optional.of(f);}catch(RuntimeException ignored){}return Optional.empty();});if(field.isEmpty())continue;
            var seq=(net.minecraft.util.FormattedCharSequence)field.get().get(element);var text=Component.empty();seq.accept((i,style,cp)->{text.append(Component.literal(new String(Character.toChars(cp))).setStyle(style));return true;});lines.add(text);
        }
    }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}return lines;}

    private void capture(Object widget,int mx,int my,RecipeCatalog catalog,Node node){if(hoverUnavailable)return;try{
        if(hoverApi==null){Class<?> slot=Class.forName("dev.emi.emi.api.widget.SlotWidget"),b=Class.forName("dev.emi.emi.api.widget.Bounds"),i=Class.forName("dev.emi.emi.api.stack.EmiIngredient"),st=Class.forName("dev.emi.emi.api.stack.EmiStack");hoverApi=new HoverApi(slot,slot.getMethod("getBounds"),b.getMethod("contains",int.class,int.class),slot.getMethod("getStack"),i.getMethod("isEmpty"),i.getMethod("getEmiStacks"),st.getMethod("getName"),i.getMethod("getAmount"),i.getMethod("getChance"),st.getMethod("getTooltipText"),slot.getMethod("getTooltip",int.class,int.class),st.getMethod("getId"),st.getMethod("getItemStack"),field(slot,"output"));}
        var a=hoverApi;if(!a.slot.isInstance(widget)||!Boolean.TRUE.equals(a.contains.invoke(a.bounds.invoke(widget),mx,my)))return;
        Object ingredient=a.stack.invoke(widget);if(Boolean.TRUE.equals(a.empty.invoke(ingredient)))return;List<?> options=(List<?>)a.stacks.invoke(ingredient);if(options.isEmpty())return;
        List<Component> lines=providerTooltip(widget,mx,my,a);if(lines.isEmpty()&&options.size()==1){Object item=options.getFirst();for(Object text:(List<?>)a.tooltip.invoke(item))if(text instanceof Component c)lines.add(c);if(lines.isEmpty())lines.add((Component)a.name.invoke(item));}
        else if(lines.isEmpty()){lines.add(Component.literal(UiText.t("Ingredientes alternativos")));for(Object item:options.stream().limit(8).toList())lines.add((Component)a.name.invoke(item));if(options.size()>8)lines.add(Component.literal("+"+(options.size()-8)));}
        long amount=((Number)a.amount.invoke(ingredient)).longValue();double chance=((Number)a.chance.invoke(ingredient)).doubleValue();lines.add(Component.literal(UiText.t("Cantidad por operación: ")+amount));boolean output=a.output.getBoolean(widget);if(options.size()==1&&output){Object stack=options.getFirst();String key=String.valueOf(a.id.invoke(stack));Object item=a.itemStack.invoke(stack);if(item instanceof net.minecraft.world.item.ItemStack is&&is.isEmpty())key="fluid/"+key;String material=key;var exact=catalog.yields(node.method).stream().filter(o->o.key().equals(material)&&o.amount()==amount).toList();if(exact.size()==1&&Double.isFinite(exact.getFirst().chance()))chance=exact.getFirst().chance();else if(chance==1)chance=Double.NaN;}
        if((output||chance<1)&&Double.isFinite(chance))lines.addAll(RecipeTooltip.chance(chance,amount));hovered=List.copyOf(lines);
    }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){/* do not disable recipe rendering if a tooltip provider fails */}}

    void clear(){cache.clear();retry.clear();manager=null;recipeList=null;catalogRevision=-1;hovered=List.of();}
    private final Map<Key,Long> retry=new HashMap<>();
    private static String str(Object o){return o==null?"":o.toString();}
    static String original(Object r){try{return str(r.getClass().getField("originalId").get(r));}catch(ReflectiveOperationException|RuntimeException e){return "";}}
    static String backing(Object r,Class<?> rt){
        try{Object b=rt.getMethod("getBackingRecipe").invoke(r);if(b instanceof RecipeHolder<?> h)return h.id().toString();}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        // TMRV stores the JEI recipe privately; JEMI exposes it publicly.
        for(String name:List.of("jeiRecipe","recipe"))try{var f=r.getClass().getDeclaredField(name);f.setAccessible(true);if(f.get(r) instanceof RecipeHolder<?> h)return h.id().toString();}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        return "";
    }
    private static String category(Object r,Class<?> rt)throws ReflectiveOperationException{
        Object c=rt.getMethod("getCategory").invoke(r);return c==null?"":str(Class.forName("dev.emi.emi.api.recipe.EmiRecipeCategory").getMethod("getId").invoke(c));
    }
    static Object resolve(RecipeCatalog catalog,Node n,Object manager)throws ReflectiveOperationException{
        if(n==null||n.method==null)return null;
        Object direct=catalog.referenceRecipe(n.method.id(),manager);
        Class<?> mt=Class.forName("dev.emi.emi.api.recipe.EmiRecipeManager"),rt=Class.forName("dev.emi.emi.api.recipe.EmiRecipe"),st=Class.forName("dev.emi.emi.api.stack.EmiStack"),ct=Class.forName("dev.emi.emi.api.recipe.EmiRecipeCategory");
        ResourceLocation id=ResourceLocation.parse(n.method.id());
        Object entry=catalog.emiEntry(n.material);if(entry==null)return null;
        String expected=catalog.viewCategories.get(n.method.id());
        if(direct!=null)try{if(hasOutput(direct,entry,rt,st)&&(expected==null||RecipeViewMatch.sameCategory(expected,category(direct,rt))))return direct;}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        // Query the category itself: a bridge can register one original ID in multiple categories.
        List<Object> candidates=new ArrayList<>();Set<Object> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        try{Object exact=mt.getMethod("getRecipe",ResourceLocation.class).invoke(manager,id);
        if(exact!=null&&seen.add(exact))candidates.add(exact);}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        try{for(Object r:(List<?>)mt.getMethod("getRecipesByOutput",st).invoke(manager,entry))if(seen.add(r))candidates.add(r);}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        if(expected!=null)try{for(Object c:(List<?>)mt.getMethod("getCategories").invoke(manager))if(RecipeViewMatch.sameCategory(expected,str(ct.getMethod("getId").invoke(c))))
            try{for(Object r:(List<?>)mt.getMethod("getRecipes",ct).invoke(manager,c))if(seen.add(r))candidates.add(r);}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        List<RecipeViewMatch.Candidate> evidence=new ArrayList<>();
        for(Object r:candidates){
            try{String cat=category(r,rt);boolean output=hasOutput(r,entry,rt,st);
                String rid=str(rt.getMethod("getId").invoke(r)),orig=original(r),back=backing(r,rt);
                var candidate=new RecipeViewMatch.Candidate(rid,orig,back,cat,output,false);
                // An unavailable optional signature must never invalidate a proven identity.
                if(RecipeViewMatch.score(n.method.id(),expected,candidate)==0&&output&&expected!=null&&RecipeViewMatch.sameCategory(expected,cat)&&catalog.deterministicViews.contains(n.method.id())){
                    boolean signature=false;try{signature=sameSignature(catalog,n,r,rt,st,entry);}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
                    candidate=new RecipeViewMatch.Candidate(rid,orig,back,cat,true,signature);
                }
                evidence.add(candidate);
            }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){evidence.add(new RecipeViewMatch.Candidate("","","","",false,false));}
        }
        int match=RecipeViewMatch.choose(n.method.id(),expected,evidence);return match<0?null:candidates.get(match);
    }
    private static boolean hasOutput(Object recipe,Object entry,Class<?> rt,Class<?> st)throws ReflectiveOperationException{
        Method equal=st.getMethod("isEqual",st);
        for(Object output:(List<?>)rt.getMethod("getOutputs").invoke(recipe))if(Boolean.TRUE.equals(equal.invoke(output,entry)))return true;
        return false;
    }
    private static boolean sameSignature(RecipeCatalog catalog,Node n,Object recipe,Class<?> rt,Class<?> st,Object entry)throws ReflectiveOperationException{
        Class<?> it=Class.forName("dev.emi.emi.api.stack.EmiIngredient");Method equal=st.getMethod("isEqual",st);
        // A semantic fallback is deliberately restricted to deterministic, one-output recipes.
        List<?> outputs=(List<?>)rt.getMethod("getOutputs").invoke(recipe);
        if(outputs.size()!=1||!n.method.coproducts().isEmpty()||!n.method.reusable().isEmpty())return false;
        Object out=outputs.getFirst();if(!Boolean.TRUE.equals(equal.invoke(out,entry))||((Number)st.getMethod("getAmount").invoke(out)).longValue()!=n.method.yield()||((Number)st.getMethod("getChance").invoke(out)).floatValue()!=1f)return false;
        if(!((List<?>)rt.getMethod("getCatalysts").invoke(recipe)).isEmpty())return false;
        List<Object> inputs=new ArrayList<>();for(Object in:(List<?>)rt.getMethod("getInputs").invoke(recipe))if(!Boolean.TRUE.equals(it.getMethod("isEmpty").invoke(in)))inputs.add(in);
        if(inputs.size()!=n.method.inputs().size())return false;
        // Exact slot order and complete option sets; no guesses about tags or ingredient counts.
        for(int i=0;i<inputs.size();i++){Object in=inputs.get(i);var want=n.method.inputs().get(i);List<?> stacks=(List<?>)it.getMethod("getEmiStacks").invoke(in);
            if(((Number)it.getMethod("getAmount").invoke(in)).longValue()!=want.amount()||((Number)it.getMethod("getChance").invoke(in)).floatValue()!=1f)return false;
            if(stacks.size()!=want.options().size())return false;
            for(String key:want.options()){Object e=catalog.emiEntry(key);if(e==null)return false;boolean found=false;for(Object stack:stacks)if(Boolean.TRUE.equals(equal.invoke(stack,e))){Object rem=st.getMethod("getRemainder").invoke(stack);if(rem!=null&&!Boolean.TRUE.equals(st.getMethod("isEmpty").invoke(rem)))return false;found=true;break;}if(!found)return false;}
        }
        return true;
    }
    private void failed(Key key){cache.put(key,Optional.empty());retry.put(key,System.nanoTime()+5_000_000_000L);if(retry.size()>192)retry.keySet().retainAll(cache.keySet());}
    private Panel panel(RecipeCatalog catalog,Node n){
        if(absent||n.method==null)return null;
        Key key=new Key(n.method.id(),n.material);
        try{
            var api=managerApi();
            if(!Boolean.TRUE.equals(api.loaded().invoke(null))){clear();return null;}
            Object current=api.manager().invoke(null);
            Object all=api.recipes().invoke(current);
            if(current!=manager||all!=recipeList||catalogRevision!=catalog.revision){cache.clear();retry.clear();manager=current;recipeList=all;catalogRevision=catalog.revision;}
            Optional<Panel> existing=cache.get(key);if(existing!=null&&(existing.isPresent()||System.nanoTime()<retry.getOrDefault(key,0L)))return existing.orElse(null);
            Object recipe=resolve(catalog,n,current);
            if(recipe==null){failed(key);return null;}
            Class<?> rt=Class.forName("dev.emi.emi.api.recipe.EmiRecipe"),holder=Class.forName("dev.emi.emi.api.widget.WidgetHolder"),group=Class.forName("dev.emi.emi.screen.WidgetGroup");
            int w=(int)rt.getMethod("getDisplayWidth").invoke(recipe),h=(int)rt.getMethod("getDisplayHeight").invoke(recipe);
            if(w<=0||h<=0||w>2048||h>2048){failed(key);return null;}
            Object container=group.getConstructor(rt,int.class,int.class,int.class,int.class).newInstance(recipe,0,0,w,h);
            rt.getMethod("addWidgets",holder).invoke(recipe,container);
            List<?> widgets=((List<?>)group.getField("widgets").get(container)).stream().filter(o->!o.getClass().getName().equals("dev.emi.emi.widget.RecipeBackground")).toList();
            if(widgets.isEmpty()){failed(key);return null;}
            render=Class.forName("dev.emi.emi.api.widget.Widget").getMethod("render",GuiGraphics.class,int.class,int.class,float.class);
            Panel p=new Panel(w,h,widgets);cache.put(key,Optional.of(p));return p;
        }catch(ClassNotFoundException e){if(e.getMessage()!=null&&e.getMessage().equals("dev.emi.emi.api.EmiApi"))absent=true;else failed(key);return null;}
        catch(ReflectiveOperationException|RuntimeException|LinkageError e){failed(key);LOG.warn("Cannot prepare recipe {}",key,e);return null;}
    }
    private static java.lang.reflect.Field field(Class<?> owner,String name)throws ReflectiveOperationException{
        var f=owner.getDeclaredField(name);f.setAccessible(true);return f;
    }
    private Skin skin(Class<?> type){
        try{
            Class<?> slot=Class.forName("dev.emi.emi.api.widget.SlotWidget"),texture=Class.forName("dev.emi.emi.api.widget.TextureWidget");
            // Only standard EMI slots are re-skinned; specialised provider slots keep their own renderer.
            if(type==slot||type.getName().equals("dev.emi.emi.api.widget.GeneratedSlotWidget")){
                var back=field(slot,"drawBack");var output=field(slot,"output");var custom=field(slot,"textureId");
                Method bounds=slot.getMethod("getBounds"),stack=slot.getMethod("getStack");
                Class<?> b=Class.forName("dev.emi.emi.api.widget.Bounds"),ingredient=Class.forName("dev.emi.emi.api.stack.EmiIngredient");
                Method bx=b.getMethod("x"),by=b.getMethod("y"),bw=b.getMethod("width"),bh=b.getMethod("height"),chance=ingredient.getMethod("getChance");
                return (o,g,mx,my,d)->{
                    if(custom.get(o)!=null){render.invoke(o,g,mx,my,d);return;}
                    Object r=bounds.invoke(o);int x=(int)bx.invoke(r),y=(int)by.invoke(r),w=(int)bw.invoke(r),h=(int)bh.invoke(r);
                    boolean original=back.getBoolean(o);
                    if(original)BookSkin.recipeSlot(g,x,y,w,h,output.getBoolean(o),((Number)chance.invoke(stack.invoke(o))).floatValue()!=1f);
                    // Use EMI's complete renderer, suppressing only the native background for this call.
                    g.flush();try{back.setBoolean(o,false);render.invoke(o,g,mx,my,d);}finally{back.setBoolean(o,original);}
                };
            }
            if(type==texture){
                var tex=field(texture,"texture");var u=field(texture,"u");var v=field(texture,"v");var x=field(texture,"x");var y=field(texture,"y");var w=field(texture,"width");var h=field(texture,"height");
                return (o,g,mx,my,d)->{
                    if("emi:textures/gui/widgets.png".equals(String.valueOf(tex.get(o)))&&u.getInt(o)==44&&v.getInt(o)==0&&w.getInt(o)==24&&h.getInt(o)==17){BookSkin.recipeArrow(g,x.getInt(o),y.getInt(o),24,17);}
                    else render.invoke(o,g,mx,my,d);
                };
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){ }
        return (o,g,mx,my,d)->render.invoke(o,g,mx,my,d);
    }
    /** Caller supplies the graph's already transformed pose and clipped viewport. */
    boolean draw(GuiGraphics g,RecipeCatalog catalog,Node n,int x,int y,int w,int h,double mouseX,double mouseY,float delta){
        if(drawNative(g,catalog,n,x,y,w,h,mouseX,mouseY,delta))return true;
        return RecipeFallback.draw(g,catalog,n,x,y,w,h,mouseX,mouseY,tip->hovered=tip);
    }
    private boolean drawNative(GuiGraphics g,RecipeCatalog catalog,Node n,int x,int y,int w,int h,double mouseX,double mouseY,float delta){
        Panel p=panel(catalog,n);if(p==null)return false;
        double s=Math.min(2.5,Math.min((w-8.0)/p.width,(h-8.0)/p.height));if(s<=0)return false;
        double dx=x+(w-p.width*s)/2,dy=y+(h-p.height*s)/2;
        var pose=g.pose();var anchor=pose.last();
        try{
            g.flush();pose.pushPose();pose.translate(dx,dy,0);pose.scale((float)s,(float)s,1);
            int mx=(int)Math.floor((mouseX-dx)/s),my=(int)Math.floor((mouseY-dy)/s);
            for(Object widget:p.widgets){skins.computeIfAbsent(widget.getClass(),this::skin).draw(widget,g,mx,my,delta);if(mx>=0&&my>=0&&mx<p.width&&my<p.height)capture(widget,mx,my,catalog,n);}
            g.flush();return true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){
            failed(new Key(n.method.id(),n.material));LOG.warn("Cannot draw recipe {}",n.method.id(),e);return false;
        }finally{
            // Restore nested poses even if an external renderer threw before popping its own transform.
            for(int i=0;i<64&&pose.last()!=anchor&&!pose.clear();i++)pose.popPose();
            RenderSystem.setShaderColor(1,1,1,1);
        }
    }
}
