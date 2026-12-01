package io.github.engineeringlogbook.client;

/** Book geometry expressed in Minecraft's scaled GUI coordinates. */
record BookLayout(int inset,int left,int right,int detailWidth,int top,int bottom) {
    static BookLayout of(int width,int height,boolean sheet){
        return of(width,height,sheet,true,true,true);
    }
    static BookLayout of(int width,int height,boolean sheet,boolean index,boolean details,boolean tools){
        int inset=width>=400?16:width>=320?12:8;
        int inner=width-2*inset;
        int left=inset+Math.min(165,Math.max(62,inner*23/100));
        int detail=Math.min(210,Math.max(75,inner*29/100));
        int right=width-inset-detail;
        if(right-left<80){left=inset+Math.max(46,inner/5);detail=Math.max(58,inner/4);right=width-inset-detail;}
        if(!index)left=inset+4;
        if(!details){detail=4;right=width-inset-detail;}
        int top=sheet?48:height<260?64:74;
        int bottom=height-(sheet?40:65);
        if(!tools)bottom=height-(sheet?30:48);
        return new BookLayout(inset,left,right,detail,top,bottom);
    }
}
