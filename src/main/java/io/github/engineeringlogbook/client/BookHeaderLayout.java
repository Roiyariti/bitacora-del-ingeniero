package io.github.engineeringlogbook.client;

import java.util.ArrayList;
import java.util.List;

/** Title and navigation never occupy the same pixels, including small GUI scales. */
record BookHeaderLayout(int titleWidth,List<Tab> tabs) {
    record Tab(String key,int x,int width){}
    static BookHeaderLayout of(int width,int inset,boolean sheet,boolean progressive){
        String[] keys=progressive?new String[]{"Ruta de fabricación","Nodos","Detalle","Útiles"}:sheet?new String[]{"Índice","Detalle","Útiles"}:new String[]{"Recursos","Taller","Índice","Detalle","Útiles"};
        int inner=width-2*inset,gap=2,n=keys.length;
        int reserve=Math.min(150,Math.max(70,inner/3));
        int tabWidth=Math.max(20,Math.min(105,(inner-reserve-(n-1)*gap)/n));
        int first=width-inset-n*tabWidth-(n-1)*gap;
        List<Tab> tabs=new ArrayList<>();for(int i=0;i<n;i++)tabs.add(new Tab(keys[i],first+i*(tabWidth+gap),tabWidth));
        return new BookHeaderLayout(Math.max(0,first-inset-9),List.copyOf(tabs));
    }
}
