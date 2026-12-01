package io.github.engineeringlogbook.client;
public class BookLayoutTest {
 public static void main(String[] args){
  int[][] cases={{320,180},{360,202},{426,240},{480,270},{640,360},{854,480},{1280,720}};
  int tested=0;
  for(int[] a:cases)for(boolean sheet:new boolean[]{false,true}){
   int w=a[0],h=a[1];BookLayout l=BookLayout.of(w,h,sheet);
   if(l.inset()<8||l.left()-l.inset()<46||l.right()-l.left()<80||l.right()+l.detailWidth()!=w-l.inset()||l.bottom()-l.top()<45)throw new AssertionError("page geometry: "+w+"x"+h+" "+l);
   int rows=sheet?1:2;
   int footerTop=h-25-(rows-1)*17;
   if(l.bottom()+(sheet?13:23)>footerTop)throw new AssertionError("footer overlaps status: "+l);
   for(int n:new int[]{5,7,8}){
    int bw=(w-2*l.inset()-(n-1)*3)/n;
    if(bw<20||l.inset()+(n-1)*(bw+3)+bw>w-l.inset())throw new AssertionError("button geometry");
   }
   tested++;
  }
  System.out.println(tested+" book/reader geometry cases passed");
  int folds=0;
  for(int[] a:cases)for(boolean sheet:new boolean[]{false,true})for(int mask=0;mask<8;mask++){
    int w=a[0],h=a[1];boolean index=(mask&1)!=0,detail=(mask&2)!=0,tools=(mask&4)!=0;
    BookLayout l=BookLayout.of(w,h,sheet,index,detail,tools),base=BookLayout.of(w,h,sheet);
    if(l.right()-l.left()<80||l.bottom()-l.top()<45||l.right()+l.detailWidth()!=w-l.inset())throw new AssertionError("fold geometry "+l);
    if(!index&&l.left()>=base.left()||!detail&&l.right()<=base.right()||!tools&&l.bottom()<=base.bottom())throw new AssertionError("no expansion "+l);
    if(!sheet){int nw=detail?l.detailWidth():Math.min(115,(l.right()-l.left())/3);int nx=detail?l.right()+5:l.right()-nw;
      int x=l.left()+5,fw=Math.max(16,((detail?l.right():nx)-x-10)/3);
      if(x+3*fw+6>nx||nx+nw-10>w-l.inset())throw new AssertionError("fields overlap "+l);
    }
    folds++;
  }
  System.out.println(folds+" independent panel combinations passed");
 }
}
