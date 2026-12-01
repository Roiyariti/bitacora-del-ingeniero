package io.github.engineeringlogbook.client;
public class OverviewLayoutTest {
 public static void main(String[] args){int checks=0;for(int h0:new int[]{88,174,218})for(int z=12;z<=67;z++){
  int w=(int)(218*z/100.0),h=(int)(h0*z/100.0);var l=OverviewLayout.of(w,h);
  if(l.capacity()<1||l.icon()<3||l.icon()>12)throw new AssertionError("no icon at "+z);checks++;
  if(2+(l.columns()-1)*l.rowHeight()+l.icon()>w-1||2+(l.rows()-1)*l.rowHeight()+l.icon()>h-(l.footer()?10:1))throw new AssertionError("overflow "+w+"x"+h+" "+l);checks++;
  if(l.captions()&&l.rows()<2)throw new AssertionError("caption hides equipment");checks++;
 }System.out.println(checks+" overview geometry checks passed");}
}
