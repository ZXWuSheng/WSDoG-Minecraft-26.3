package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.silent.devourer.ClientConfig;
import dev.silent.devourer.DevourerMod;
import dev.silent.devourer.entity.*;
import net.minecraft.client.Minecraft;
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
    private static float intensity,r=.015F,g=.055F,b=.105F,far=160,nebulaVisibility,phaseTwoSky;
    private static int nebula=0x3FC2FF;
    private static Object world;
    private static DevourerEntity boss;
    private static FirstPersonImpact previousImpact=FirstPersonImpact.STILL, impact=FirstPersonImpact.STILL;
    private static final Vec3[] STARS=new Vec3[180],STAR_SIDE=new Vec3[180],STAR_UP=new Vec3[180];
    private static final Vec3 CENTER=new Vec3(-80,125,95), RIGHT=CENTER.normalize().cross(new Vec3(0,1,0)).normalize(), UP=RIGHT.cross(CENTER).normalize();
    static {
        var rng=RandomSource.create(6527163);
        for(int i=0;i<STARS.length;i++){double y=.04+rng.nextDouble()*.96,a=rng.nextDouble()*Math.PI*2,h=Math.sqrt(1-y*y);STARS[i]=new Vec3(Math.cos(a)*h,y,Math.sin(a)*h).scale(220);float size=i%11==0?.55F:.18F;STAR_SIDE[i]=STARS[i].cross(new Vec3(0,1,0)).normalize().scale(size);STAR_UP[i]=STAR_SIDE[i].cross(STARS[i]).normalize().scale(size);}
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e) {
        var mc=Minecraft.getInstance();
        if(mc.level!=world){world=mc.level;intensity=0;nebulaVisibility=0;phaseTwoSky=0;boss=null;previousImpact=impact=FirstPersonImpact.STILL;}
        if(mc.level==null||mc.player==null||mc.isPaused())return;
        boss=null;
        SummoningRitual ritual=null;
        for(var entity:mc.level.entitiesForRendering())if(entity instanceof DevourerEntity head&&head.isAlive()&&mc.player.distanceToSqr(head)<256*256){boss=head;break;}
        for(var entity:mc.level.entitiesForRendering())if(entity instanceof SummoningRitual active&&mc.player.distanceToSqr(active)<256*256){ritual=active;break;}
        float presence=boss!=null?1:ritual!=null?ritual.crackStage()/5F:0;
        float target=!mc.player.isAlive()?0:presence*ClientConfig.ATMOSPHERE.get().floatValue();
        intensity=Mth.approach(intensity,target,.016F);
        previousImpact=impact;
        impact=ClientConfig.LOW_FLASH.get() ? FirstPersonImpact.STILL : FirstPersonImpact.sample(mc,boss,intensity);
        boolean cinematic = ritual!=null || (boss!=null && (boss.phase()==DevourerEntity.Phase.ARRIVING || boss.phase()==DevourerEntity.Phase.TRANSITION));
        nebulaVisibility=Mth.approach(nebulaVisibility,cinematic ? 0 : 1,.035F);
        phaseTwoSky=Mth.approach(phaseTwoSky,boss!=null && boss.phaseTwo() ? 1 : 0,.055F);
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
        state.setRenderData(SKY,new Sky(intensity,nebula,state.gameTime+state.worldPartialTicks,nebulaVisibility,phaseTwoSky,ClientConfig.LOW_FLASH.get()));
    }
    @SubscribeEvent public static void sky(SubmitCustomGeometryEvent e) {
        Sky s=e.getLevelRenderState().getRenderData(SKY);if(s==null)return;
        e.getSubmitNodeCollector().order(-5).submitCustomGeometry(e.getPoseStack(),CosmicRenderTypes.ADDITIVE,(p,v)->{
            for(int i=0;i<STARS.length;i++) {
                Vec3 pos=STARS[i];
                float alpha=s.intensity*(s.quiet?.85F:.7F+.3F*(float)Math.sin(s.time*.035+i*3.1));
                quad(p,v,pos,STAR_SIDE[i],STAR_UP[i],i%3==0?s.color:0xDEEAFF,(int)(alpha*220));
            }
            float nebulaAlpha=s.intensity*s.nebulaVisibility;
            if(nebulaAlpha<.01F)return;
            if(s.phaseTwo>0)phaseClouds(p,v,s,nebulaAlpha*s.phaseTwo);
            nebulaAlpha*=1-s.phaseTwo;
            if(nebulaAlpha<.01F)return;
            Vec3 center=CENTER,right=RIGHT,up=UP;
            // Broad, softly layered nebula clouds behind the brighter spiral.
            for(int cloud=0;cloud<30;cloud++) {
                double phase=cloud*2.399963,radius=9+cloud*1.6;
                Vec3 pos=center.add(right.scale(Math.cos(phase)*radius)).add(up.scale(Math.sin(phase)*radius*.48));
                for(int layer=3;layer>=1;layer--){float size=layer*(3+(cloud%5));quad(p,v,pos,right.scale(size),up.scale(size*.65),blend(s.color,0x6840AA,.35F),(int)(nebulaAlpha*3));}
            }
            for(int arm=0;arm<4;arm++)for(int j=0;j<40;j++) {
                float t=j/40F;double angle=arm*Math.PI/2+t*7-s.time*.0008,radius=3+55*t;
                Vec3 pos=center.add(right.scale(Math.cos(angle)*radius)).add(up.scale(Math.sin(angle)*radius*.55));
                float width=1.8F+2.8F*(1-t);int alpha=(int)(nebulaAlpha*70*(1-t));
                quad(p,v,pos,right.scale(width*2),up.scale(width),s.color,alpha/3);
                quad(p,v,pos,right.scale(width),up.scale(width*.45),blend(s.color,0xEBD9FF,1-t),alpha);
            }
        });
    }

    // Soft streaks occupy directions in the sky. The light moves along each streak at its own pace.
    private static void phaseClouds(PoseStack.Pose pose, VertexConsumer vertices, Sky sky, float visibility) {
        double time = sky.quiet ? 0 : sky.time;
        for (int band = 0; band < 4; band++) {
            int tint = band == 2 ? blend(sky.color, 0x8ADBEF, .67F) : blend(sky.color, 0xAF79D4, .55F);
            Vec3 prevLow = null, prevCore = null, prevHigh = null;
            int prevLight = 0;
            for (int i = 0; i <= 36; i++) {
                double u = i / 36.0, x = (u-.5)*151 + 6*band;
                double wave = Math.sin(u*5.2 + band*.66);
                double y = (band-1.5)*9 + 17*wave + 4*Math.sin(u*9 + time*.008 + band);
                Vec3 core = CENTER.add(RIGHT.scale(x)).add(UP.scale(y));
                double width = (2.2+band*.8) * Math.sin(Math.PI*u);
                Vec3 low = core.subtract(UP.scale(width)), high = core.add(UP.scale(width*1.9));
                double crest = .5+.5*Math.cos(u*9 - time*(.012+.002*band) + band);
                int light = (int) (visibility*Math.sin(Math.PI*u)*(15+28*crest*crest));
                if (i>0) {
                    bandEdge(pose,vertices,prevLow,prevCore,core,low,tint,prevLight,light);
                    bandEdge(pose,vertices,high,core,prevCore,prevHigh,tint,light,prevLight);
                }
                prevLow=low; prevCore=core; prevHigh=high; prevLight=light;
            }
        }
    }

    private static void bandEdge(PoseStack.Pose pose, VertexConsumer vertices, Vec3 edgeA, Vec3 coreA,
                                 Vec3 coreB, Vec3 edgeB, int tint, int alphaA, int alphaB) {
        vertices.addVertex(pose,(float)edgeA.x,(float)edgeA.y,(float)edgeA.z).setColor(tint);
        vertices.addVertex(pose,(float)coreA.x,(float)coreA.y,(float)coreA.z).setColor(alphaA<<24 | tint);
        vertices.addVertex(pose,(float)coreB.x,(float)coreB.y,(float)coreB.z).setColor(alphaB<<24 | tint);
        vertices.addVertex(pose,(float)edgeB.x,(float)edgeB.y,(float)edgeB.z).setColor(tint);
    }

    private static float shock(float partial,boolean fov) {
        var mc=Minecraft.getInstance();if(ClientConfig.LOW_FLASH.get()||mc.level==null||mc.player==null||mc.isPaused())return 0;
        // Phase two uses its event-timed first-person recoil below.
        if (boss != null && boss.isAlive() && (boss.phaseTwo() || boss.phase()==DevourerEntity.Phase.TRANSITION)) return 0;
        boolean playerView=FirstPersonImpact.isPlayerView(mc);
        float result=0;
        for(var entity:mc.level.entitiesForRendering()) {
            float range=(float)entity.distanceTo(mc.player);if(range>160)continue;
            if(entity instanceof LaserVolleyEntity volley&&boss!=null&&!playerView&&!fov&&range<90) {
                for(int group=0;group<volley.groups().size();group++){float age=volley.age()+partial-volley.start(group);if(age>0&&age<6)result=Math.max(result,.9F*(1-range/90)*(1-age/6));}
            } else if(entity instanceof CosmicHazard fx) {
                if (fx.phaseTwoWake() || (playerView && fx.kind()==CosmicHazard.CHARGE_BURST)) continue;
                float age=fx.age()+partial;float amplitude=switch(fx.kind()){case CosmicHazard.UNLEASH -> 3;case CosmicHazard.CHARGE_BURST -> .75F;default -> 0;};
                float duration=fov?30:fx.kind()==CosmicHazard.UNLEASH?25:8;
                if(amplitude>0&&age<duration){float decay=1-age/duration;result=Math.max(result,(fov?9:amplitude)*decay*decay*(fov?decay:1)*(1-range/160));}
            }
        }return result;
    }
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles e) {
        var mc=Minecraft.getInstance();if(mc.level==null)return;float strength=shock(e.getPartialTick(),false),time=mc.level.getGameTime()+e.getPartialTick();
        e.setYaw(e.getYaw()+strength*(float)Math.sin(time*2.7));e.setPitch(e.getPitch()+strength*(float)Math.sin(time*4.1+1.3));e.setRoll(e.getRoll()+strength*.6F*(float)Math.sin(time*5.5));
        if (hasImpact(mc)) {
            float partial=e.getPartialTick(), scale=mc.options.damageTiltStrength().get().floatValue();
            e.setYaw(e.getYaw()+scale*Mth.lerp(partial,previousImpact.yaw(),impact.yaw()));
            e.setPitch(e.getPitch()+scale*Mth.lerp(partial,previousImpact.pitch(),impact.pitch()));
            e.setRoll(e.getRoll()+scale*Mth.lerp(partial,previousImpact.roll(),impact.roll()));
        }
    }
    @SubscribeEvent public static void fov(ViewportEvent.ComputeFov e) {
        float kick = shock(e.getPartialTick(),true);
        var mc=Minecraft.getInstance();
        if (hasImpact(mc)) {
            float scale=mc.options.fovEffectScale().get().floatValue()*Mth.clamp(e.getFOV()/70F,0,1);
            kick+=scale*Mth.lerp(e.getPartialTick(),previousImpact.fov(),impact.fov());
        }
        if (kick>0 && e.getFOV()<170) e.setFOV(Math.min(170,e.getFOV()+kick));
    }
    private static boolean hasImpact(Minecraft mc) {
        return (impact!=FirstPersonImpact.STILL || previousImpact!=FirstPersonImpact.STILL)
                && mc.level==world && !ClientConfig.LOW_FLASH.get() && FirstPersonImpact.isPlayerView(mc);
    }
    @SubscribeEvent public static void screen(RenderGuiEvent.Pre e) {
        var mc=Minecraft.getInstance();if(mc.level==null||intensity<=0)return;var gui=e.getGuiGraphics();int w=gui.guiWidth(),h=gui.guiHeight();
        int edge=((int)(intensity*65)<<24)|0x160629;
        gui.fillGradient(0,0,w,h/6,edge,0);gui.fillGradient(0,h*5/6,w,h,0,edge);
        if (mc.player!=null && boss!=null)
            ScreenFracture.draw(mc,gui,mc.getDeltaTracker().getGameTimeDeltaPartialTick(false),intensity,boss.phaseTwo(),ClientConfig.LOW_FLASH.get());
        if(ClientConfig.LOW_FLASH.get())return;
        float flash=0;
        for(var entity:mc.level.entitiesForRendering())if(entity instanceof CosmicHazard fx) {
            if(fx.kind()==CosmicHazard.UNLEASH)flash=Math.max(flash,Math.max(0,1-fx.age()/7F));
        }
        if(flash>0)gui.fill(0,0,w,h,((int)(flash*100)<<24)|0xE9D8FF);
    }
    private static int blend(int a,int z,float t){int result=0;for(int shift:new int[]{0,8,16})result|=(int)Mth.lerp(t,(a>>shift)&255,(z>>shift)&255)<<shift;return result;}
    private static void quad(PoseStack.Pose p,VertexConsumer v,Vec3 c,Vec3 s,Vec3 u,int color,int alpha){
        int argb=(alpha<<24)|color;
        v.addVertex(p,(float)(c.x-s.x-u.x),(float)(c.y-s.y-u.y),(float)(c.z-s.z-u.z)).setColor(argb);
        v.addVertex(p,(float)(c.x+s.x-u.x),(float)(c.y+s.y-u.y),(float)(c.z+s.z-u.z)).setColor(argb);
        v.addVertex(p,(float)(c.x+s.x+u.x),(float)(c.y+s.y+u.y),(float)(c.z+s.z+u.z)).setColor(argb);
        v.addVertex(p,(float)(c.x-s.x+u.x),(float)(c.y-s.y+u.y),(float)(c.z-s.z+u.z)).setColor(argb);
    }
    private record Sky(float intensity,int color,float time,float nebulaVisibility,float phaseTwo,boolean quiet){}
}
