package io.github.engineeringlogbook.client;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import io.github.engineeringlogbook.mixin.client.FontAccessor;
/** One font for labels, measurements, editable text, selection and caret. Never replaces global fonts. */
final class BookTypography {
    private static final ResourceLocation FACE=ResourceLocation.withDefaultNamespace("uniform");
    static Font create(Font vanilla){
        if(!((Object)vanilla instanceof FontAccessor accessor))return vanilla;
        var lookup=accessor.engineeringlogbook$fonts();
        return new Font(id->lookup.apply(id.equals(ResourceLocation.withDefaultNamespace("default"))||id.equals(ResourceLocation.withDefaultNamespace("uniform"))?FACE:id),true);
    }
    private BookTypography(){}
}
