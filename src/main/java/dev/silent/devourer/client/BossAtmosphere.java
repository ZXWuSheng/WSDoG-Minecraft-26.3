package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.Vector3f;

/** Client-only presentation. No server time, weather or player aim is changed. */
@EventBusSubscriber(modid=DevourerMod.ID,value=Dist.CLIENT)
public final class BossAtmosphere {
    private static final ContextKey<Sky> SKY=new ContextKey<>(DevourerMod.id("cosmos"));
    private static float intensity,r=.015F,g=.055F,b=.105F,far=160,crackStage,hole;
    private static int nebula=0x3FC2FF;
    private static Object world;
    private static DevourerEntity boss;
    private static final Vec3[] STARS=new Vec3[180],STAR_SIDE=new Vec3[180],STAR_UP=new Vec3[180];
    private static final Vec3 CENTER=new Vec3(-80,125,95), RIGHT=CENTER.normalize().cross(new Vec3(0,1,0)).normalize(), UP=RIGHT.cross(CENTER).normalize();
    static {
        var rng=RandomSource.create(6527163);
        for(int i=0;i<STARS.length;i++){double y=.04+rng.nextDouble()*.96,a=rng.nextDouble()*Math.PI*2,h=Math.sqrt(1-y*y);STARS[i]=new Vec3(Math.cos(a)*h,y,Math.sin(a)*h).scale(220);float size=i%11==0?.55F:.18F;STAR_SIDE[i]=STARS[i].cross(new Vec3(0,1,0)).normalize().scale(size);STAR_UP[i]=STAR_SIDE[i].cross(STARS[i]).normalize().scale(size);}
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e) {
        var mc=Minecraft.getInstance();
        if(mc.level!=world){world=mc.level;intensity=0;crackStage=0;hole=0;boss=null;}
        if(mc.level==null||mc.player==null||mc.isPaused())return;
        boss=null;
        SummoningRitual ritual=null;
        for(var entity:mc.level.entitiesForRendering())if(entity instanceof DevourerEntity head&&head.isAlive()&&mc.player.distanceToSqr(head)<256*256){boss=head;break;}
        for(var entity:mc.level.entitiesForRendering())if(entity instanceof SummoningRitual active&&mc.player.distanceToSqr(active)<256*256){ritual=active;break;}
        float presence=boss!=null?1:ritual!=null?ritual.crackStage()/5F:0;
        float target=!mc.player.isAlive()?0:presence*ClientConfig.ATMOSPHERE.get().floatValue();
        crackStage=Mth.approach(crackStage,boss!=null?5:ritual!=null?ritual.crackStage():0,.12F);
        hole=Mth.approach(hole,boss!=null?1:ritual!=null?ritual.hole():0,.04F);
        intensity=Mth.approach(intensity,target,.016F);
        float red=.015F,green=.055F,blue=.105F,depth=160;int color=0x3FC2FF;
        if(boss!=null)switch(boss.phase()) {
            case AGGRESSIVE,MAELSTROM -> {red=.095F;green=.012F;blue=.075F;depth=135;color=0xF241D4;}
            case LASERS -> {red=.04F;green=.008F;blue=.08F;depth=100;color=0x7A22E0;}
            case TRANSITION -> {red=.008F;green=.004F;blue=.018F;depth=80;color=0xD9CAFF;}
            default -> {}
        }
        if(boss!=null&&boss.phaseTwo()){red=Mth.lerp(.55F,red,.102F);green=Mth.lerp(.55F,green,.02F);blue=Mth.lerp(.55F,blue,.071F);color=blend(color,0xFF35B8,.45F);depth*=.85F;}
        r=Mth.lerp(.11F,r,red);g=Mth.lerp(.11F,g,green);b=Mth.lerp(.11F,b,blue);nebula=blend(nebula,color,.11F);far=Mth.lerp(.04F,far,depth);
    }
    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor e) {
        if(intensity<=0)return;e.setRed(Mth.lerp(intensity,e.getRed(),r));e.setGreen(Mth.lerp(intensity,e.getGreen(),g));e.setBlue(Mth.lerp(intensity,e.getBlue(),b));
    }
    @SubscribeEvent public static void fogDepth(ViewportEvent.RenderFog e) {
        if(intensity<=0||e.getType()!=net.minecraft.world.level.material.FogType.NONE)return;
        e.setFarPlaneDistance(Mth.lerp(intensity,e.getFarPlaneDistance(),far));e.setNearPlaneDistance(Mth.lerp(intensity,e.getNearPlaneDistance(),far*.18F));
    }
    @SubscribeEvent public static void extract(ExtractLevelRenderStateEvent e) {
        if(intensity<=0)return;
        var state=e.getRenderState();var sky=state.skyRenderState;
        if(sky.skyColor!=null)sky.skyColor=new Vector3f(sky.skyColor).lerp(new Vector3f(r,g,b),intensity);
        sky.starBrightness=Math.max(sky.starBrightness,intensity*.8F);
        if(sky.sunriseAndSunsetColor!=null) {
            var sunset=new org.joml.Vector4f(sky.sunriseAndSunsetColor);sunset.w*=1-intensity;
            sky.sunriseAndSunsetColor=sunset;
        }
        // Preserve the real sun/moon positions as well as the server clock.
        // The cosmic backdrop is an overlay, never an artificial night-time jump.
        state.cloudColor=(Math.round(((state.cloudColor>>>24)&255)*(1-intensity))<<24)|(state.cloudColor&0xffffff);
        state.setRenderData(SKY,new Sky(intensity,nebula,state.gameTime+state.worldPartialTicks,crackStage,hole));
    }
    @SubscribeEvent public static void sky(SubmitCustomGeometryEvent e) {
        Sky s=e.getLevelRenderState().getRenderData(SKY);if(s==null)return;
        e.getSubmitNodeCollector().order(-4).submitCustomGeometry(e.getPoseStack(),CosmicRenderTypes.SURFACE_TYPE,(p,v)->SkyRift.draw(p,v,s.cracks,s.hole,s.intensity,s.time,false));
        e.getSubmitNodeCollector().order(-3).submitCustomGeometry(e.getPoseStack(),CosmicRenderTypes.ADDITIVE,(p,v)->SkyRift.draw(p,v,s.cracks,s.hole,s.intensity,s.time,true));
        e.getSubmitNodeCollector().order(-5).submitCustomGeometry(e.getPoseStack(),CosmicRenderTypes.ADDITIVE,(p,v)->{
            for(int i=0;i<STARS.length;i++) {
                Vec3 pos=STARS[i];
                float size=i%11==0?.55F:.18F,alpha=s.intensity*(ClientConfig.LOW_FLASH.get()?.85F:.7F+.3F*(float)Math.sin(s.time*.035+i*3.1));
                quad(p,v,pos,STAR_SIDE[i],STAR_UP[i],i%3==0?s.color:0xDEEAFF,(int)(alpha*220));
            }
            Vec3 center=CENTER,right=RIGHT,up=UP;
            // Broad, softly layered nebula clouds behind the brighter spiral.
            for(int cloud=0;cloud<30;cloud++) {
                double phase=cloud*2.399963,radius=9+cloud*1.6;
                Vec3 pos=center.add(right.scale(Math.cos(phase)*radius)).add(up.scale(Math.sin(phase)*radius*.48));
                for(int layer=3;layer>=1;layer--){float size=layer*(3+(cloud%5));quad(p,v,pos,right.scale(size),up.scale(size*.65),blend(s.color,0x6840AA,.35F),(int)(s.intensity*3));}
            }
            for(int arm=0;arm<4;arm++)for(int j=0;j<40;j++) {
                float t=j/40F;double angle=arm*Math.PI/2+t*7-s.time*.0008,radius=3+55*t;
                Vec3 pos=center.add(right.scale(Math.cos(angle)*radius)).add(up.scale(Math.sin(angle)*radius*.55));
                float width=1.8F+2.8F*(1-t);int alpha=(int)(s.intensity*70*(1-t));
                quad(p,v,pos,right.scale(width*2),up.scale(width),s.color,alpha/3);
                quad(p,v,pos,right.scale(width),up.scale(width*.45),blend(s.color,0xEBD9FF,1-t),alpha);
            }
        });
    }
    private static float shock(float partial,boolean fov) {
        var mc=Minecraft.getInstance();if(ClientConfig.LOW_FLASH.get()||mc.level==null||mc.player==null||mc.isPaused())return 0;
        float result=0;
        for(var entity:mc.level.entitiesForRendering()) {
            float range=(float)entity.distanceTo(mc.player);if(range>160)continue;
            if(entity instanceof LaserVolleyEntity volley&&!fov&&range<90) {
                for(int group=0;group<volley.groups().size();group++){float age=volley.age()+partial-volley.start(group);if(age>0&&age<6)result=Math.max(result,.9F*(1-range/90)*(1-age/6));}
            } else if(entity instanceof CosmicHazard fx) {
                float age=fx.age()+partial;float amplitude=switch(fx.kind()){case CosmicHazard.UNLEASH -> 3;case CosmicHazard.CRACK -> .4F*(float)fx.direction().x;case CosmicHazard.CHARGE_BURST -> .75F;default -> 0;};
                float duration=fov?30:fx.kind()==CosmicHazard.UNLEASH?25:8;
                if(amplitude>0&&age<duration){float decay=1-age/duration;result=Math.max(result,(fov?9:amplitude)*decay*decay*(fov?decay:1)*(1-range/160));}
            }
        }return result;
    }
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles e) {
        var mc=Minecraft.getInstance();if(mc.level==null)return;float strength=shock(e.getPartialTick(),false),time=mc.level.getGameTime()+e.getPartialTick();
        e.setYaw(e.getYaw()+strength*(float)Math.sin(time*2.7));e.setPitch(e.getPitch()+strength*(float)Math.sin(time*4.1+1.3));e.setRoll(e.getRoll()+strength*.6F*(float)Math.sin(time*5.5));
    }
    @SubscribeEvent public static void fov(ViewportEvent.ComputeFov e) {e.setFOV(Mth.clamp(e.getFOV()+shock(e.getPartialTick(),true),10,170));}
    @SubscribeEvent public static void screen(RenderGuiEvent.Pre e) {
        var mc=Minecraft.getInstance();if(mc.level==null||intensity<=0)return;var gui=e.getGuiGraphics();int w=gui.guiWidth(),h=gui.guiHeight();
        int edge=((int)(intensity*65)<<24)|0x160629;
        gui.fillGradient(0,0,w,h/6,edge,0);gui.fillGradient(0,h*5/6,w,h,0,edge);
        if(ClientConfig.LOW_FLASH.get())return;
        float crack=0,fade=0,flash=0;
        for(var entity:mc.level.entitiesForRendering())if(entity instanceof CosmicHazard fx) {
            if(fx.kind()==CosmicHazard.CRACK&&(float)fx.direction().x>crack){
                crack=(float)fx.direction().x;
                float duration=Math.min(35,fx.lifetime());
                float age=fx.age()+mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                fade=Mth.clamp((age-(fx.lifetime()-duration))/duration,0,1);
            }
            if(fx.kind()==CosmicHazard.UNLEASH)flash=Math.max(flash,Math.max(0,1-fx.age()/7F));
        }
        if(flash>0)gui.fill(0,0,w,h,((int)(flash*100)<<24)|0xE9D8FF);
        if(crack>0)ScreenFracture.submit(gui,crack,fade);
    }
    private static int blend(int a,int z,float t){int result=0;for(int shift:new int[]{0,8,16})result|=(int)Mth.lerp(t,(a>>shift)&255,(z>>shift)&255)<<shift;return result;}
    private static void quad(PoseStack.Pose p,VertexConsumer v,Vec3 c,Vec3 s,Vec3 u,int color,int alpha){
        int argb=(alpha<<24)|color;
        v.addVertex(p,(float)(c.x-s.x-u.x),(float)(c.y-s.y-u.y),(float)(c.z-s.z-u.z)).setColor(argb);
        v.addVertex(p,(float)(c.x+s.x-u.x),(float)(c.y+s.y-u.y),(float)(c.z+s.z-u.z)).setColor(argb);
        v.addVertex(p,(float)(c.x+s.x+u.x),(float)(c.y+s.y+u.y),(float)(c.z+s.z+u.z)).setColor(argb);
        v.addVertex(p,(float)(c.x-s.x+u.x),(float)(c.y-s.y+u.y),(float)(c.z-s.z+u.z)).setColor(argb);
    }
    private record Sky(float intensity,int color,float time,float cracks,float hole){}
}
