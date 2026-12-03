package io.github.engineeringlogbook.client;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import io.github.engineeringlogbook.mixin.client.FontAccessor;
/** One font for labels, measurements, editable text, selection and caret. Never replaces global fonts. */
final class BookTypography {
    private static final ResourceLocation FACE=ResourceLocation.withDefaultNamespace("default");
    private static Font lastVanilla,lastBook;
    static Font create(Font vanilla){
        if(vanilla==lastVanilla&&lastBook!=null)return lastBook;
        if(!((Object)vanilla instanceof FontAccessor accessor))return vanilla;
        var lookup=accessor.engineeringlogbook$fonts();
        lastVanilla=vanilla;return lastBook=new Font(id->lookup.apply(id.equals(ResourceLocation.withDefaultNamespace("default"))||id.equals(ResourceLocation.withDefaultNamespace("uniform"))?FACE:id),true);
    }
    private BookTypography(){}
}
