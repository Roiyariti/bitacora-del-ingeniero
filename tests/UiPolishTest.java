package io.github.engineeringlogbook.client;
public class UiPolishTest {
 public static void main(String[] args){
  int checks=0;
  for(int w:new int[]{320,360,426,480,640,854,1280})for(int n:new int[]{5,7,8}){
    int inset=w>=400?16:w>=320?12:8,prev=inset;
    for(int i=0;i<n;i++){var b=ToolbarLayout.slot(w,inset,0,i,n,n==8?5:n==7?3:5);if(b.x()<prev||b.width()<20||b.x()+b.width()>w-inset)throw new AssertionError("Toolbar overlap "+b);prev=b.x()+b.width();checks++;}
  }
  for(double z:new double[]{.1,.2,.33,.5,.76,1,1.35,2,3})for(double step:new double[]{-12,-1,-.25,0,.25,1,12})for(double cursor:new double[]{0,73,250}){
    double next=GraphZoom.wheel(z,step),pan=-125.5,p2=GraphZoom.anchor(cursor,pan,z,next);
    if(next<GraphZoom.MIN||next>GraphZoom.MAX||Math.abs((cursor-pan)/z-(cursor-p2)/next)>1e-8)throw new AssertionError("Zoom anchor");checks++;
  }
  if(!GraphZoom.detail(.90)||GraphZoom.detail(.5)||GraphZoom.textScale(.76)<.95||GraphZoom.textScale(3)>1.55)throw new AssertionError("LOD");checks++;
  System.out.println(checks+" UI polish geometry and zoom checks passed");
 }
}
