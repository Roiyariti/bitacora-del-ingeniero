package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import java.util.function.*;
import io.github.engineeringlogbook.core.ItemSearch;
/** Scene-anchored overlay, drawn after the depth buffer of the 3D scene is cleared. */
final class WorkshopInventoryPopup {
 record Row(String item,long amount,String detail,Runnable action){}
 record Action(String label,Runnable run){}
 record Choice(String id,String name,String index){Choice(String id,String name){this(id,name,ItemSearch.normalize(name+" "+id));}}
 final io.github.engineeringlogbook.core.WorkshopDesign.Cell cell;final String title;final Supplier<List<Row>> rows;final Supplier<List<Action>> actions;final Supplier<String> status;final DoubleSupplier progress;final Consumer<String> input;
 String selected="",entry="";int x,y,w,h,scroll;boolean editing;List<Choice> choices=List.of();private boolean browse;private String cachedQuery=null;private List<Choice> results=List.of();private List<Row> displayed=List.of();private List<Action> buttons=List.of();private int visibleRows,buttonY,searchY,rowsY,selectionY;
 WorkshopInventoryPopup(io.github.engineeringlogbook.core.WorkshopDesign.Cell cell,String title,Supplier<List<Row>> rows,Supplier<List<Action>> actions,Supplier<String> status,DoubleSupplier progress,Consumer<String> input){this.cell=cell;this.title=title;this.rows=rows;this.actions=actions;this.status=status;this.progress=progress;this.input=input;}
 private static void txt(GuiGraphics g,Font f,String s,int x,int y,int color,int width){if(width>0)g.drawString(f,f.plainSubstrByWidth(s,width),x,y,color,false);}
 private void updateChoices(){if(!Objects.equals(cachedQuery,entry)){cachedQuery=entry;String query=ItemSearch.normalize(entry);var matches=ItemSearch.compiled(query);results=choices.stream().filter(c->matches.test(c.index())).toList();scroll=0;}}
 void render(GuiGraphics g,Font f,Function<String,ItemStack> icon,int ax,int ay,int left,int right,int top,int bottom,int mx,int my){
  w=Math.min(246,Math.max(90,right-left-6));buttons=actions.get();int buttonRows=(buttons.size()+1)/2;int extra=input==null?0:38;visibleRows=Math.max(1,Math.min(6,(bottom-top-55-buttonRows*16-extra)/19));h=47+visibleRows*19+buttonRows*16+extra;x=Math.max(left+2,Math.min(right-w-2,ax-w/2));y=Math.max(top+2,Math.min(bottom-h-2,ay-h-7));
  if(browse){updateChoices();displayed=results.stream().skip(Math.max(0,Math.min(scroll,Math.max(0,results.size()-visibleRows)))).limit(visibleRows).map(c->new Row(c.id(),0,c.name(),()->{input.accept(c.id());selected=c.id();browse=false;editing=false;scroll=0;})).toList();}else displayed=rows.get();
  int total=browse?results.size():displayed.size();scroll=Math.max(0,Math.min(scroll,Math.max(0,total-visibleRows)));OverlaySkin.frame(g,x,y,w,h,18);txt(g,f,title,x+6,y+5,0xfff1d6a2,w-23);txt(g,f,"×",x+w-13,y+5,0xffefdbb7,10);txt(g,f,status.get(),x+6,y+22,0xffc8ddd4,w-12);OverlaySkin.gauge(g,x+6,y+33,w-12,5,progress.getAsDouble(),OverlaySkin.GREEN);
  rowsY=y+41;searchY=rowsY;selectionY=rowsY+18;if(input!=null){g.fill(x+5,searchY,x+w-5,searchY+16,0xff65503e);txt(g,f,browse?(entry.isEmpty()?UiText.t("Buscar objeto"):entry+(editing?"_":"")):UiText.t("Buscar objeto")+"  >",x+8,searchY+4,0xffe4e7dc,w-16);g.fill(x+5,selectionY,x+w-5,selectionY+16,0xff2d231c);ItemStack sel=icon.apply(selected);txt(g,f,browse?UiText.t("Resultados")+": "+results.size():sel.isEmpty()?UiText.t("Selecciona un objeto"):sel.getHoverName().getString(),x+8,selectionY+4,0xffe4e7dc,w-16);rowsY+=38;}
  int offset=browse?0:scroll;for(int i=0;i<visibleRows&&i+offset<displayed.size();i++){Row r=displayed.get(i+offset);int ry=rowsY+i*19;OverlaySkin.row(g,x+5,ry,w-10,18,mx>=x+5&&mx<x+w-5&&my>=ry&&my<ry+18,r.item().equals(selected),(i&1)!=0);txt(g,f,r.detail(),x+27,ry+5,0xffe4e7dc,w-(browse?34:70));if(!browse)txt(g,f,Long.toString(r.amount()),x+w-40,ry+5,0xffeac68b,36);}
  if(total>visibleRows){int track=visibleRows*19-2;int thumb=Math.max(5,track*visibleRows/total);int pos=(track-thumb)*scroll/Math.max(1,total-visibleRows);g.fill(x+w-4,rowsY,x+w-2,rowsY+track,0xff2c211c);g.fill(x+w-4,rowsY+pos,x+w-2,rowsY+pos+thumb,0xffbfa07a);}
  buttonY=rowsY+visibleRows*19+3;int half=(w-13)/2;for(int i=0;i<buttons.size();i++){int bx=x+5+(i%2)*(half+3),by=buttonY+(i/2)*16;OverlaySkin.button(g,bx,by,half,14,mx>=bx&&mx<bx+half&&my>=by&&my<by+14);txt(g,f,buttons.get(i).label(),bx+3,by+3,0xffeee3cb,half-6);}g.flush();for(int i=0;i<visibleRows&&i+offset<displayed.size();i++){ItemStack item=icon.apply(displayed.get(i+offset).item());if(!item.isEmpty())g.renderItem(item,x+7,rowsY+i*19+1);}g.flush();
 }
 boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
 boolean click(double mx,double my,int button){if(!contains(mx,my))return false;if(button!=0)return true;if(mx>=x+w-19&&my<y+18)return false;if(input!=null&&my>=searchY&&my<searchY+16){browse=true;editing=true;scroll=0;return true;}if(input!=null&&my>=selectionY&&my<selectionY+16&&browse){browse=false;editing=false;scroll=0;return true;}int row=(int)(my-rowsY)/19,offset=browse?0:scroll;if(my>=rowsY&&row<visibleRows&&row+offset<displayed.size()){displayed.get(row+offset).action().run();editing=false;return true;}editing=false;if(my>=buttonY){int i=((int)(my-buttonY)/16)*2+(mx>=x+w/2?1:0);if(i>=0&&i<buttons.size())buttons.get(i).run().run();}return true;}
 boolean scroll(double mx,double my,double dy){if(!contains(mx,my))return false;scroll=Math.max(0,Math.min(Math.max(0,(browse?results.size():displayed.size())-visibleRows),scroll-(int)Math.signum(dy)));return true;}
 boolean key(int k){if(!editing)return false;if(k==259){if(!entry.isEmpty())entry=entry.substring(0,entry.offsetByCodePoints(entry.length(),-1));}else if(k==257||k==335){updateChoices();if(!results.isEmpty()){input.accept(results.getFirst().id());selected=results.getFirst().id();browse=false;editing=false;scroll=0;}}return true;}
 boolean type(char c){if(!editing)return false;if(entry.length()<100&&!Character.isISOControl(c))entry+=c;return true;}
}
