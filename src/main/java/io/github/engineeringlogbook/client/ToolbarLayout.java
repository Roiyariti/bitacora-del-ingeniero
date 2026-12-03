package io.github.engineeringlogbook.client;
/** Compact, grouped toolbar geometry; all coordinates stay inside the page. */
final class ToolbarLayout {
    record Slot(int x,int width){}
    static Slot slot(int width,int inset,int row,int col,int count,int split){
        int gap=2,groupGap=split<count?5:0,inner=width-2*inset-6-(count-1)*gap-groupGap;
        int x=inset+3+col*gap+col*inner/count+(col>=split?groupGap:0);
        return new Slot(x,(col+1)*inner/count-col*inner/count);
    }
    static String shortLabel(String key,int width){
        if(key.equals("Exportar proceso"))return width<95?"Exportar":"Exportar proceso";
        if(key.equals("Compartir plano"))return width<100?"Compartir":"Compartir plano";
        if(width<47)return "";
        return switch(key){case "Copiar guía"->"Copiar";case "Ruta de fabricación"->"Ruta";case "Cargar papel"->"Papel";case "Añadir hojas"->"Hojas";case "Rama +/-"->"Rama";case "Ver todo"->"Todo";case "Actualizar"->"Actualizar";default->key;};
    }
    static String symbol(String key){return switch(key){case "Nuevo"->"+";case "Actualizar"->"↻";case "Copiar guía"->"≡";case "Cargar papel"->"▤";case "Compartir","Compartir plano","Exportar proceso"->"↑";case "Ruta de fabricación","Ruta"->"→";case "Añadir hojas"->"⊕";case "Borrar"->"×";case "Anterior"->"‹";case "Siguiente"->"›";case "Vista"->"◇";case "Técnica"->"#";case "Edición"->"/";case "Rama +/-"->"±";case "Ver todo","Encajar"->"◎";case "Cerrar"->"×";default->"·";};}
    private ToolbarLayout(){}
}
