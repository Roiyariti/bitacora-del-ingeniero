package io.github.engineeringlogbook.client;
import io.github.engineeringlogbook.UiText;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import java.util.*;
final class RecipeTooltip {
    static List<Component> chance(double chance,long amount){if(!Double.isFinite(chance)||chance<0||chance>1)return List.of(Component.literal(UiText.t("Probabilidad individual no disponible")));if(chance==1)return List.of(Component.literal(UiText.t("Resultado garantizado por operación")).withStyle(ChatFormatting.GREEN));return List.of(Component.literal(UiText.t("Probabilidad: ")+String.format(Locale.ROOT,"%.3f",chance*100).replaceAll("0+$","").replaceAll("\\.$","")+"%").withStyle(ChatFormatting.GOLD),Component.literal(UiText.t("Esperado por operación: ")+String.format(Locale.ROOT,"%.4f",amount*chance)).withStyle(ChatFormatting.GRAY));}
    static List<Component> material(RecipeCatalog c,String key,long amount,double probability,boolean output){List<Component> lines=new ArrayList<>();lines.add(Component.literal(c.name(key)));lines.add(Component.literal(UiText.t("Cantidad por operación: ")+amount+c.unit(key)));if(output)lines.addAll(chance(probability,amount));return List.copyOf(lines);}
    private RecipeTooltip(){}
}
