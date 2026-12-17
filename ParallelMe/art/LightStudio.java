import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/**
 * Original still-life renderer for the Android light exercise. Units are approximately 5 cm.
 * Invoke with JDK 21+, e.g. java art/LightStudio.java app/src/main/res/drawable-nodpi 1024 48
 * Tessellation, visibility and tone mapping happen offline, never on the phone.
 */
class LightStudio {
    record V(double x,double y,double z) {
        V add(V a) {return new V(x+a.x,y+a.y,z+a.z);}
        V sub(V a) {return new V(x-a.x,y-a.y,z-a.z);}
        V mul(double f) {return new V(f*x,f*y,f*z);}
        V tint(V a) {return new V(x*a.x,y*a.y,z*a.z);}
        double dot(V a) {return x*a.x+y*a.y+z*a.z;}
        double len() {return sqrt(dot(this));}
        V unit() {return mul(1/len());}
    }
    static final int WOOD=1, GLAZE=2, RIM=3, ESPRESSO=4, BEAN=5, CLOTH=6;
    static final V AMBER=new V(1,.85,.62), SKY=new V(.49,.60,.7), WARM=new V(.98,.94,.8);
    static final V[] LIGHTS={new V(-.16,.72,1).unit(),new V(-1,.58,.1).unit(),new V(.16,.66,-1).unit()};
    static final String[] NAMES={"front","side","back"};
    static double limit(double x){return min(1,max(0,x));}
    static double sq(double x){return x*x;}
    static double hash(int x,int y) {
        int a=x*713451+y*879347819;
        a=(a^(a>>>15))*147163;
        return ((a^(a>>>13))&65535)/65536.;
    }
    static double noise(double x,double y){
        int i=(int)floor(x),j=(int)floor(y);
        x-=i; y-=j;
        x=x*x*(3-2*x); y=y*y*(3-2*y);
        return (hash(i,j)*(1-x)+hash(i+1,j)*x)*(1-y)+(hash(i,j+1)*(1-x)+hash(i+1,j+1)*x)*y;
    }
    record Ring(double y0,double y1,double slope,double r,double rmax,int mat,int sign){}
    static final List<Ring> rings=new ArrayList<>();
    static final V[] handle=new V[70];
    static final double[][] beans={{-1.46,1.14,-.42},{-1.83,1.02,.3},{-1.70,.8,1.92},{1.66,-1.38,.8}};
    static void profile(int mat,int sign,double... p){
        for(int i=2;i<p.length;i+=2){
            double y=p[i-2],r=p[i-1],h=p[i],s=p[i+1];
            rings.add(new Ring(y,h,(s-r)/(h-y),r,max(r,s),mat,sign));
        }
    }
    static {
        profile(GLAZE,1,.015,.89,.03,1.11,.055,1.24,.105,1.37,.132,1.395,.15,1.397,.163,1.38);
        profile(GLAZE,-1,.074,.001,.08,.63,.092,.79,.163,1.38);
        profile(GLAZE,1,.08,.50,.087,.547,.12,.56,.155,.55,.195,.59,.26,.678,.33,.732,.44,.787,
            .56,.823,.72,.856,.87,.873,1.04,.877,1.22,.867,1.30,.858);
        profile(RIM,1,1.30,.858,1.316,.856,1.33,.843,1.335,.825);
        profile(RIM,-1,1.296,.793,1.315,.795,1.33,.805,1.335,.825);
        profile(GLAZE,-1,.32,.54,.77,.781,1,.808,1.296,.793);
        for(int i=0;i<handle.length;i++){
            double a=-1.735+3.53*i/(handle.length-1.);
            handle[i]=new V(.851+.504*cos(a),.82+.351*sin(a)+.061*cos(a),0);
        }
    }
    static final class Hit {
        double t=999;
        V n;
        int mat;
        void set(double d,V normal,int m){t=d;n=normal;mat=m;}
    }
    static boolean valid(double t,Hit h){return t>.00012&&t<h.t;}
    static boolean trace(V o,V d,Hit hit,boolean shadow){
        double t0=-o.y/d.y;
        if(valid(t0,hit)&&!shadow) {
            double x=o.x+t0*d.x,z=o.z+t0*d.z;
            boolean cloth=(x+.38*z)<-1.59 && z-.38*x<1.52;
            hit.set(t0,new V(0,1,0),cloth?CLOTH:WOOD);
        }
        double a=d.x*d.x+d.z*d.z,b=o.x*d.x+o.z*d.z,c=sq(o.x)+sq(o.z);
        if(o.y<1.336||d.y<0) {
            double disc=b*b-a*(c-1.42*1.42);
            if(disc>=0&&-b+sqrt(disc)>0) {
                for(Ring r:rings){
                    if((d.y>0&&o.y>r.y1)||(d.y<0&&o.y<r.y0))continue;
                    if(b*b<a*(c-sq(r.rmax)))continue;
                    double R=r.r+(o.y-r.y0)*r.slope,K=d.y*r.slope;
                    double A=a-K*K,B=b-K*R,C=c-R*R;
                    double det=B*B-A*C;
                    if(det<0)continue;
                    double k=sqrt(det);
                    for(int q=-1;q<=1;q+=2){
                        double t=(-B+q*k)/A;
                        if(!valid(t,hit))continue;
                        double y=o.y+t*d.y;
                        if(y<r.y0||y>r.y1)continue;
                        if(shadow)return true;
                        V n=new V(o.x+t*d.x,-r.slope*(R+K*t),o.z+t*d.z).unit().mul(r.sign);
                        hit.set(t,n,r.mat);
                    }
                }
                double t=(1.187-o.y)/d.y;
                if(valid(t,hit)&&sq(o.x+t*d.x)+sq(o.z+t*d.z)<sq(.808)){
                    if(shadow)return true;
                    hit.set(t,new V(0,1,0),ESPRESSO);
                }
            }
            if(o.x>.65||d.x>0)for(V h:handle) {
                double x=o.x-h.x,y=o.y-h.y,z=o.z;
                double k=x*d.x+y*d.y+z*d.z,det=k*k-(x*x+y*y+z*z-.009);
                if(det<0)continue;
                double t=-k-sqrt(det);
                if(!valid(t,hit))continue;
                if(shadow)return true;
                hit.set(t,o.add(d.mul(t)).sub(h).unit(),GLAZE);
            }
        }
        if(o.y<.127||d.y<0)for(double[] bean:beans) {
            double sn=sin(bean[2]),cs=cos(bean[2]);
            double X=o.x-bean[0],Z=o.z-bean[1],Y=o.y-.053;
            double x=(cs*X+sn*Z)/.151,z=(-sn*X+cs*Z)/.092,y=Y/.067;
            double dx=(cs*d.x+sn*d.z)/.151,dz=(-sn*d.x+cs*d.z)/.092,dy=d.y/.067;
            double A=dx*dx+dy*dy+dz*dz,B=x*dx+y*dy+z*dz,C=x*x+y*y+z*z-1,det=B*B-A*C;
            if(det<0)continue;
            double t=(-B-sqrt(det))/A;
            if(!valid(t,hit))continue;
            if(shadow)return true;
            double xx=(x+t*dx)/.151,zz=(z+t*dz)/.092;
            hit.set(t,new V(cs*xx-sn*zz,(y+t*dy)/.067,sn*xx+cs*zz).unit(),BEAN);
        }
        return hit.mat!=0;
    }
    static V shade(V eye,V ray,V light,SplittableRandom rng,int mode) {
        Hit hit=new Hit();
        trace(eye,ray,hit,false);
        V p=eye.add(ray.mul(hit.t)),n=hit.n;
        if(hit.mat==0)return SKY;
        double r=hypot(p.x,p.z),y=p.y,x=p.x,z=p.z,ao=1,spec=.06,gloss=54;
        V color;
        switch(hit.mat){
            case WOOD: {
                double u=x+.36*z,v=z-.36*x;
                double f=v+.012*sin(u*4+v)+noise(.66*u,v*1.42)*.1;
                double grain=.62+noise(u*1.3,f*43)*.13+noise(u*.3,f*9)*.19+noise(u*8,f*218)*.13;
                double join=abs((v+30)%1.11-.56);
                if(join<.008)grain*=.28+.7*join/.008;
                color=new V(.465,.226,.101).mul(grain);
                spec=.055;gloss=19;
                ao=.21+.79*limit((r-1.01)*2.1);
                for(double[] bean:beans)ao*=.38+.62*limit((hypot(x-bean[0],z-bean[1])-.061)*6);
                break;
            }
            case CLOTH: {
                double u=x+.38*z,v=z-.38*x;
                color=new V(.118,.23,.175).mul(.78+.09*sin(400*u)+.095*sin(339*v)+.12*cos(26*u+3*v));
                if(abs(u+1.78)<.019 || abs(u+1.89)<.008 || abs(v-1.42)<.012)color=WARM.mul(.63);
                spec=.008;
                break;
            }
            case BEAN: {
                color=new V(.079,.027,.011);
                for(double[] bean:beans) {
                    double a=x-bean[0],b=z-bean[1];
                    if(a*a+b*b<.025&&abs(-sin(bean[2])*a+cos(bean[2])*b+.01*sin(36*(a+b)))<.012)
                        color=color.mul(.14);
                }
                ao=.49+.51*limit(10*y);spec=.12;gloss=31;
                break;
            }
            case ESPRESSO: {
                double g=noise(37*x,41*z)*.042;
                color=new V(.052,.012,.004);
                if (r>.722+g || (noise(x*8,z*8)>.74 && r>.57))color=new V(.47,.195,.046).mul(.75+noise(157*x,157*z)*.45);
                ao=.67;gloss=290;spec=.5;
                break;
            }
            default: {
                double u=atan2(x,z);
                boolean inner=n.x*x+n.z*z<0&&y>.18;
                boolean saucer=y<.168&&r>.55;
                color=new V(.81,.719,.578);
                if(saucer) {
                    color=new V(.147,.303,.243);
                    ao=.28+.72*limit((r-.53)*1.9);
                    if(r>1.32&&r<1.355)color=new V(.8,.544,.258);
                } else if(y<.215)color=new V(.45,.277,.155);
                else if(!inner&&r<.899&&y<1.29) {
                    double a=y+.045*sin(4*u+.7)+.018*cos(7*u-.8);
                    if(a<.67)color=new V(.13,.31,.254);
                    else if(a<.695)color=new V(.61,.343,.135);
                    color=color.mul(.96+.07*noise(u*44,y*40));
                    if(noise(u*109,y*100)>.87)color=color.mul(.42);
                }
                ao*=.68+.32*limit((y-.1)*2.7);
                if(inner)ao*=.67;
                spec=.22;gloss=93;
            }
        }
        V l=light.add(new V(rng.nextDouble(-.096,.096),rng.nextDouble(-.077,.077),rng.nextDouble(-.096,.096))).unit();
        double diffuse=max(0,n.dot(l));
        V point=p.add(n.mul(.0007));
        if(diffuse>0 && trace(point,l,new Hit(),true))diffuse=0;
        double sky=.155+.105*max(0,n.y)+.04*max(0,n.x);
        double bounce=(1-max(0,n.y))*(.13-.06*limit(y));
        V direct=AMBER.mul(diffuse*1.53);
        V env=SKY.mul(sky).add(new V(1,.59,.29).mul(bounce)).mul(ao);
        V radiance=color.tint(direct.add(env));
        double dot=max(0,n.dot(l.sub(ray).unit()));
        double rim=pow(1-limit(-ray.dot(n)),4);
        radiance=radiance.add(AMBER.mul(spec*(7*pow(dot,gloss)+rim*1.8)*(diffuse>0?1:0)));
        if(hit.mat==GLAZE||hit.mat==RIM||hit.mat==ESPRESSO){
            V refl=ray.sub(n.mul(2*ray.dot(n)));
            if(refl.dot(light)>.86&&abs(refl.y-light.y)<.25&&abs(refl.x-light.x)>.036)
                radiance=radiance.add(WARM.mul(.18+.27*rim));
            radiance=radiance.add(SKY.mul(.095*rim));
        }
        return radiance;
    }
    static int gamma(double x) {
        x=1.1*x;
        double mapped=(x*(2.51*x+.03))/(x*(2.43*x+.59)+.14);
        return min(255,(int)(255*pow(limit(mapped),.47)+.5));
    }
    public static void main(String[] args)throws Exception {
        File dir=new File(args[0]);dir.mkdirs();
        int w=Integer.parseInt(args[1]),h=3*w/4, samples=Integer.parseInt(args[2]);
        V center=new V(.12,.58,0),eye=new V(.12,4.93,7.34),aim=center.sub(eye).unit();
        V up=new V(0,-aim.z,aim.y);
        for(int m=0;m<3;m++) {
            final int mode=m;
            BufferedImage out=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
            IntStream.range(0,h).parallel().forEach(j->{
                SplittableRandom rand=new SplittableRandom(8912+j);
                for(int i=0;i<w;i++){
                    V sum=new V(0,0,0);
                    for(int s=0;s<samples;s++) {
                        double u=(i+rand.nextDouble()-w*.5)*4.62/w,v=(h*.5-j-rand.nextDouble())*4.62/w;
                        V sensor=center.add(new V(u,0,0)).add(up.mul(v));
                        V origin=eye.add(new V(rand.nextDouble(-.042,.042),0,0)).add(up.mul(rand.nextDouble(-.042,.042)));
                        sum=sum.add(shade(origin,sensor.sub(origin).unit(),LIGHTS[mode],rand,mode));
                    }
                    V col=sum.mul((1-.54*sq(i/(double)w-.5)-.56*sq(j/(double)h-.5))/samples);
                    out.setRGB(i,j,(gamma(col.x)<<16)|(gamma(col.y)<<8)|gamma(col.z));
                }
            });
            ImageIO.write(out,"jpg",new File(dir,"light_"+NAMES[m]+".jpg"));
            System.out.println("Wrote "+NAMES[m]);
        }
    }
}
