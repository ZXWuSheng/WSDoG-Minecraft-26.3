package dev.silent.devourer.client;
import dev.silent.devourer.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.*;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
@EventBusSubscriber(modid=DevourerMod.ID,value=Dist.CLIENT)
public final class CosmicNames {
    private static int tick;
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(Minecraft.getInstance().isPaused()||++tick%2!=0)return;
        float t=tick/20F;
        ModNames.tab=gradient(Component.translatable("itemGroup."+DevourerMod.ID).getString(),t);
        ModNames.trophy=gradient(Component.translatable("item."+DevourerMod.ID+".devourer_trophy").getString(),t);
    }
    public static MutableComponent gradient(String text,float time){
        int[] letters=text.codePoints().toArray();var result=Component.empty();
        for(int i=0;i<letters.length;i++){
            float u=letters.length<2?.5F:i/(float)(letters.length-1);
            float shine=ClientConfig.LOW_FLASH.get()?0:(float)Math.pow(Math.max(0,Math.cos(u*5-time*1.3)),12)*.4F;
            int color=mix(mix(0x66FFE8,0xD95BFF,u),0xFFFFFF,shine);
            result.append(Component.literal(new String(Character.toChars(letters[i]))).withColor(color));
        }return result;
    }
    private static int mix(int a,int b,float t){return ((int)Mth.lerp(t,a>>16&255,b>>16&255)<<16)|((int)Mth.lerp(t,a>>8&255,b>>8&255)<<8)|(int)Mth.lerp(t,a&255,b&255);}
}
