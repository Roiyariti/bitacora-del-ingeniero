package io.github.engineeringlogbook.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.engineeringlogbook.core.Planner.Node;
import net.minecraft.client.gui.GuiGraphics;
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
    private Object manager;
    private Method render;
    private final Map<Class<?>,Skin> skins=new HashMap<>();
    private interface Skin { void draw(Object widget,GuiGraphics g,int mx,int my,float delta)throws ReflectiveOperationException; }
    private boolean absent;
    void clear(){cache.clear();manager=null;}
    /** Never substitute an arbitrary recipe just because it produces the same item. */
    static Object resolve(RecipeCatalog catalog,Node n,Object manager)throws ReflectiveOperationException{
        if(n.method==null)return null;
        Class<?> mt=Class.forName("dev.emi.emi.api.recipe.EmiRecipeManager"),rt=Class.forName("dev.emi.emi.api.recipe.EmiRecipe"),st=Class.forName("dev.emi.emi.api.stack.EmiStack");
        ResourceLocation id=ResourceLocation.parse(n.method.id());
        Object entry=catalog.emiEntry(n.material);if(entry==null)return null;
        Object exact=mt.getMethod("getRecipe",ResourceLocation.class).invoke(manager,id);
        List<?> candidates=(List<?>)mt.getMethod("getRecipesByOutput",st).invoke(manager,entry);
        // Direct ID plus correct output. The output index can omit hidden recipes, so check their output stacks too.
        if(exact!=null&&hasOutput(exact,entry,rt,st))return exact;
        List<Object> matches=new ArrayList<>();
        for(Object candidate:candidates){
            if(id.equals(rt.getMethod("getId").invoke(candidate)))return candidate;
            boolean same=false;
            try{Object backing=rt.getMethod("getBackingRecipe").invoke(candidate);same=backing instanceof RecipeHolder<?> h&&id.equals(h.id());}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
            if(!same&&candidate.getClass().getName().startsWith("dev.nolij.toomanyrecipeviewers.")){
                try{same=id.equals(candidate.getClass().getField("originalId").get(candidate));}catch(ReflectiveOperationException|RuntimeException ignored){}
            }
            if(same)matches.add(candidate);
        }
        return matches.size()==1?matches.getFirst():null;
    }
    private static boolean hasOutput(Object recipe,Object entry,Class<?> rt,Class<?> st)throws ReflectiveOperationException{
        Method equal=st.getMethod("isEqual",st);
        for(Object output:(List<?>)rt.getMethod("getOutputs").invoke(recipe))if(Boolean.TRUE.equals(equal.invoke(output,entry)))return true;
        return false;
    }
    private Panel panel(RecipeCatalog catalog,Node n){
        if(absent||n.method==null)return null;
        Key key=new Key(n.method.id(),n.material);
        try{
            Class<?> api=Class.forName("dev.emi.emi.api.EmiApi");
            Class<?> reload=Class.forName("dev.emi.emi.runtime.EmiReloadManager");
            if(!Boolean.TRUE.equals(reload.getMethod("isLoaded").invoke(null))){clear();return null;}
            Object current=api.getMethod("getRecipeManager").invoke(null);
            if(current!=manager){cache.clear();manager=current;}
            Optional<Panel> existing=cache.get(key);if(existing!=null)return existing.orElse(null);
            Object recipe=resolve(catalog,n,current);
            if(recipe==null){cache.put(key,Optional.empty());return null;}
            Class<?> rt=Class.forName("dev.emi.emi.api.recipe.EmiRecipe"),holder=Class.forName("dev.emi.emi.api.widget.WidgetHolder"),group=Class.forName("dev.emi.emi.screen.WidgetGroup");
            int w=(int)rt.getMethod("getDisplayWidth").invoke(recipe),h=(int)rt.getMethod("getDisplayHeight").invoke(recipe);
            if(w<=0||h<=0||w>2048||h>2048){cache.put(key,Optional.empty());return null;}
            Object container=group.getConstructor(rt,int.class,int.class,int.class,int.class).newInstance(recipe,0,0,w,h);
            rt.getMethod("addWidgets",holder).invoke(recipe,container);
            List<?> widgets=((List<?>)group.getField("widgets").get(container)).stream().filter(o->!o.getClass().getName().equals("dev.emi.emi.widget.RecipeBackground")).toList();
            if(widgets.isEmpty()){cache.put(key,Optional.empty());return null;}
            render=Class.forName("dev.emi.emi.api.widget.Widget").getMethod("render",GuiGraphics.class,int.class,int.class,float.class);
            Panel p=new Panel(w,h,widgets);cache.put(key,Optional.of(p));return p;
        }catch(ClassNotFoundException e){absent=true;return null;}
        catch(ReflectiveOperationException|RuntimeException|LinkageError e){cache.put(key,Optional.empty());LOG.warn("Cannot prepare recipe {}",key,e);return null;}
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
        Panel p=panel(catalog,n);if(p==null)return false;
        double s=Math.min((w-8.0)/p.width,(h-8.0)/p.height);if(s<=0)return false;
        double dx=x+(w-p.width*s)/2,dy=y+(h-p.height*s)/2;
        var pose=g.pose();var anchor=pose.last();
        try{
            g.flush();pose.pushPose();pose.translate(dx,dy,0);pose.scale((float)s,(float)s,1);
            int mx=(int)Math.floor((mouseX-dx)/s),my=(int)Math.floor((mouseY-dy)/s);
            for(Object widget:p.widgets)skins.computeIfAbsent(widget.getClass(),this::skin).draw(widget,g,mx,my,delta);
            g.flush();return true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){
            cache.put(new Key(n.method.id(),n.material),Optional.empty());LOG.warn("Cannot draw recipe {}",n.method.id(),e);return false;
        }finally{
            // Restore nested poses even if an external renderer threw before popping its own transform.
            for(int i=0;i<64&&pose.last()!=anchor&&!pose.clear();i++)pose.popPose();
            RenderSystem.setShaderColor(1,1,1,1);
        }
    }
}
