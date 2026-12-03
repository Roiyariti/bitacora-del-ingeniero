package io.github.engineeringlogbook.core;
/** Geometry and selection policy shared by both player skin types. */
public final class BeltBookPose {
 public record Mount(double x,double y,double z,float yaw,float scale){}
 public static Mount mount(boolean armor){return new Mount(-.31,.70,armor?-.40:-.34,72f,.78f);}
 /** Cosmetic occupies the same slot and wins even if its functional item is hidden. */
 public static int choose(boolean active,boolean visible,boolean cosmetic,boolean cosmeticBook,boolean realBook){if(!active)return 0;if(cosmetic)return cosmeticBook?2:0;return visible&&realBook?1:0;}
 private BeltBookPose(){}
}
