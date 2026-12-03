package io.github.engineeringlogbook.client;
public final class BookHeaderLayoutTest {
 public static void main(String[] args){int cases=0;for(int w:new int[]{320,360,426,480,640,854,1280})for(int type=0;type<3;type++){
  int inset=w>=400?16:w>=320?12:8;var h=BookHeaderLayout.of(w,inset,type!=0,type==2);int prev=inset+4+h.titleWidth();
  if(h.titleWidth()<50||h.tabs().size()!=(type==0?5:type==1?3:4))throw new AssertionError(h);
  if(w>=854&&h.tabs().getFirst().width()<90)throw new AssertionError("large tabs should use available room");
  for(var tab:h.tabs()){if(tab.x()<prev||tab.width()<20||tab.x()+tab.width()>w-inset)throw new AssertionError(tab);prev=tab.x()+tab.width();}cases++;
 }System.out.println(cases+" book header geometry cases passed");}
}
