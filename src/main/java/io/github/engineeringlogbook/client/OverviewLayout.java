package io.github.engineeringlogbook.client;
/** Screen-pixel geometry for distant graph cards. No dependency on Minecraft. */
final class OverviewLayout {
    record Layout(int icon,int rowHeight,int rows,int columns,boolean captions,boolean footer,int capacity) {}
    static Layout of(int w,int h){
        int innerW=Math.max(1,w-4),innerH=Math.max(1,h-4);
        boolean captions=innerH>=16&&innerW>=40;
        boolean footer=captions&&innerH>=35;
        int reserve=footer?10:0;
        int icon=Math.max(3,Math.min(12,Math.min(Math.max(3,innerH-1),innerW/3)));
        if(innerH>=16)icon=Math.min(icon,Math.max(3,(innerH-reserve-2)/2));
        // The header needs room for the normal-sized text, even if icons are smaller.
        int row=icon+1;
        if(captions&&row<10){captions=false;footer=false;reserve=0;}
        int rows=Math.max(1,(innerH-reserve)/row),cols=Math.max(1,innerW/row);
        if(captions&&rows<2){captions=false;footer=false;rows=Math.max(1,innerH/row);}
        return new Layout(icon,row,rows,cols,captions,footer,rows*cols);
    }
    private OverviewLayout(){}
}
