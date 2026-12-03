package net.minecraft.world.level.block.state;
import java.util.Map;
public record BlockState(String id,Map<String,String> props){public String getBlock(){return id;}}
