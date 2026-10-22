package dev.silent.devourer.client;

import dev.silent.devourer.*;
import dev.silent.devourer.entity.DevourerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Finite title/taunt cards, with per-glyph reveal and a cyan-to-violet gradient. */
@EventBusSubscriber(modid=DevourerMod.ID,value=Dist.CLIENT)
public final class BossQuotes {
    @SubscribeEvent public static void render(RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        for(var e:mc.level.entitiesForRendering())if(e instanceof DevourerEntity boss&&boss.isAlive()&&mc.player.distanceToSqr(boss)<384*384){
            int quote=boss.quote();float t=(boss.quoteAge()+mc.getDeltaTracker().getGameTimeDeltaPartialTick(false))/20F;
            if(quote==0||t>8)return;
            float fade=Mth.clamp((8-t)/1.2F,0,1);
            String first=Component.translatable("quote.wsdog."+quote+".first").getString();
            String second=Component.translatable("quote.wsdog."+quote+".second").getString();
            var g=event.getGuiGraphics();float y=g.guiHeight()*.32F;
            line(g,first,y,t,0,fade,quote==1?1.2F:1.1F,false);
            line(g,second,y+25,t,1.2F,fade,quote==1?1.7F:1.4F,quote==4);
            return;
        }
    }
    private static void line(GuiGraphicsExtractor g,String text,float y,float time,float delay,float fade,float wantedScale,boolean impact){
        var font=Minecraft.getInstance().font;if(text.isBlank()||time<delay)return;
        int[] glyphs=text.codePoints().toArray();float scale=Math.min(wantedScale,(g.guiWidth()-48F)/Math.max(1,font.width(text)));
        float x=(g.guiWidth()-font.width(text)*scale)/2;
        for(int i=0;i<glyphs.length;i++){
            String ch=new String(Character.toChars(glyphs[i]));float age=time-delay-i*.04F;
            float alpha=Mth.clamp(age/.22F,0,1)*fade;int a=(int)(alpha*255);
            float mix=glyphs.length<=1?.5F:(float)i/(glyphs.length-1);
            int color=blend(impact?0xFF4A5A:0x66FFE8,0xD95BFF,mix);
            if(!ClientConfig.LOW_FLASH.get())color=blend(color,0xFFFFFF,(float)Math.pow(Math.max(0,Math.cos((mix-time*.32)*Math.PI*2)),18)*.4F);
            if(a>8){
                float punch=ClientConfig.LOW_FLASH.get()?1:1+.3F*(float)Math.exp(-14*Math.max(0,age));
                g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale*punch,scale*punch);
                g.text(font,ch,0,0,(a<<24)|color,true);g.pose().popMatrix();
            }
            x+=font.width(ch)*scale;
        }
    }
    private static int blend(int a,int b,float t){int rgb=0;for(int s:new int[]{0,8,16})rgb|=(int)Mth.lerp(t,(a>>>s)&255,(b>>>s)&255)<<s;return rgb;}
}
