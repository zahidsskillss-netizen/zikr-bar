// Ray-marched 3D icons for the home page of Zikr Yad. gcc -O3 -march=native -ffast-math icons.c -lm ; ./a.out <icon 0-5> out.raw
#include <stdio.h>
#include <stdlib.h>
#include <math.h>
typedef struct{float x,y,z;}V; typedef struct{float d;int m;}H;
static V v(float x,float y,float z){V a={x,y,z};return a;} static V add(V a,V b){return v(a.x+b.x,a.y+b.y,a.z+b.z);} static V sub(V a,V b){return v(a.x-b.x,a.y-b.y,a.z-b.z);}
static V mul(V a,float s){return v(a.x*s,a.y*s,a.z*s);} static float dot(V a,V b){return a.x*b.x+a.y*b.y+a.z*b.z;} static float len(V a){return sqrtf(dot(a,a));} static V nrm(V a){return mul(a,1/len(a));}
static float mx(float a,float b){return a>b?a:b;} static float mn(float a,float b){return a<b?a:b;} static float cl(float a){return mn(1,mx(0,a));} static float ss(float a,float b,float x){x=cl((x-a)/(b-a));return x*x*(3-2*x);}
static V mixv(V a,V b,float t){return add(mul(a,1-t),mul(b,t));}
static float smin(float a,float b,float k){float h=cl(.5f+.5f*(b-a)/k);return b*(1-h)+a*h-k*h*(1-h);}
static float box(V p,V b,float r){V q=v(fabsf(p.x)-b.x+r,fabsf(p.y)-b.y+r,fabsf(p.z)-b.z+r);return len(v(mx(q.x,0),mx(q.y,0),mx(q.z,0)))+mn(mx(q.x,mx(q.y,q.z)),0)-r;}
static float rbox2(float x,float y,float bx,float by,float r){float a=fabsf(x)-bx+r,b=fabsf(y)-by+r;return hypotf(mx(a,0),mx(b,0))+mn(mx(a,b),0)-r;}
static float ext(float d2,float z,float h,float r){float a=d2+r,b=fabsf(z)-h+r;return mn(mx(a,b),0)+hypotf(mx(a,0),mx(b,0))-r;}
static float cap(V p,V a,V b,float r1,float r2){V pa=sub(p,a),ba=sub(b,a);float h=cl(dot(pa,ba)/dot(ba,ba));return len(sub(pa,mul(ba,h)))-(r1+(r2-r1)*h);}
static float ell(V p,V r){float k0=len(v(p.x/r.x,p.y/r.y,p.z/r.z)),k1=len(v(p.x/(r.x*r.x),p.y/(r.y*r.y),p.z/(r.z*r.z)));return k1<1e-6f?-mn(r.x,mn(r.y,r.z)):k0*(k0-1)/k1;}
enum{GOLD,BLACK,PAGE,INKC,WHITE,SKIN,GREEN,SUN,RED,HOLE};
static H U(H a,float d,int m){if(d<a.d){a.d=d;a.m=m;}return a;}
static int icon;
static H map(V p){H h={9,0};
 switch(icon){
 case 0:{ // lock
  V q=v(p.x,p.y+.36f,p.z);
  h=U(h,box(q,v(.70f,.54f,.30f),.17f),GOLD);
  float pl=ext(rbox2(q.x,q.y,.56f,.40f,.13f),q.z-.27f,.07f,.03f); h=U(h,pl,BLACK);
  float kx=q.x,ky=q.y; float disc=ext(hypotf(kx,ky)-.27f,q.z-.32f,.07f,.03f); h=U(h,disc,GOLD);
  float hole=mn(hypotf(kx,ky-.07f)-.085f,mx(fabsf(kx)-.035f-(.0f-ky)*.12f,mx(-ky-.17f,ky-.05f)));
  h=U(h,ext(hole,q.z-.34f,.065f,.01f),HOLE);
  float x=p.x,y=p.y-.36f; float a=hypotf(x,mx(y,0)); float rr=fabsf(a-.40f); float t=y>0?hypotf(rr,p.z):hypotf(fabsf(fabsf(x)-.40f),p.z);
  t-=.125f; t=mx(t,-(p.y+.1f)); h=U(h,t,GOLD); break;}
 case 1:{ // bell
  float r=hypotf(p.x,p.z),y=p.y; float R= y>.12f? .40f*sqrtf(mx(0,1-powf((y-.12f)/.52f,2))): .40f+.36f*powf(cl((.12f-y)/.72f),2.1f);
  float d=(r-R)*.62f; d=mx(d,-(y+.60f)); d=mx(d,y-.64f); h=U(h,d,GOLD);
  float lip=hypotf(mx(fabsf(r-.74f)-.02f,0),y+.60f)-.075f; h=U(h,lip,GOLD);
  h=U(h,mx(mx((r-R-.018f)*.62f,fabsf(y+.36f)-.055f),-(r-R+.05f)),BLACK);
  h=U(h,mx(mx((r-R-.018f)*.62f,fabsf(y-.10f)-.03f),-(r-R+.05f)),BLACK);
  h=U(h,len(sub(p,v(0,-.74f,0)))-.17f,BLACK);
  V q=v(p.x,p.y-.76f,p.z); h=U(h,hypotf(hypotf(q.x,q.y)-.125f,q.z)-.055f,GOLD); break;}
 case 2:{ // open book
  float x=fabsf(p.x),y=p.y,z=p.z; float s=cl(x/.92f);
  float top=.06f+.25f*powf(sinf(3.14159f*powf(s,.62f)*.93f+.0f),.9f)*(1-.35f*s)+.02f; float bot=-.06f+.05f*s;
  float pg=mx(mx(fabsf(y)-.66f,x-.92f),mx((z-top)*.55f,bot-z)); h=U(h,pg,PAGE);
  if(h.m==PAGE&&z>top-.02f&&fabsf(y)<.5f&&x>.14f&&x<.80f){float f=fmodf(y+.5f,.145f);if(f>.045f&&f<.085f&&!(y<-.36f&&x>.5f))h.m=INKC;}
  if(h.m==PAGE&&z<=top-.02f&&(fmodf((z+1)*22,1)<.4f))h.m=GOLD;
  float cz=z-(-.12f+.05f*s); float cv=ext(rbox2(p.x,y,1.02f,.76f,.10f),cz,.055f,.03f)*.9f; h=U(h,cv,BLACK);
  float ed=mx(fabsf(rbox2(p.x,y,1.0f,.74f,.10f))-.035f,fabsf(cz)-.075f)*.9f; h=U(h,ed,GOLD);
  float rb=mx(fabsf(p.x-.0f)-.05f,mx(fabsf(z-top-.0f)-.02f,mx(-y-.95f,y-.66f)))*.55f; h=U(h,rb,RED); break;}
 case 3:{ // sun
  h=U(h,len(p)-.50f,SUN); float a=atan2f(p.y,p.x),n=6.28318f/8; a=fmodf(a+6.28318f+n/2,n)-n/2; float r=hypotf(p.x,p.y); V q=v(r*cosf(a),r*sinf(a),p.z);
  h=U(h,cap(q,v(.74f,0,0),v(.96f,0,0),.135f,.055f),GOLD); break;}
 case 4:{ // crescent
  float d2=mx(hypotf(p.x,p.y)-.90f,.70f-hypotf(p.x-.40f,p.y-.22f)); h=U(h,ext(d2,p.z,.20f,.17f),GOLD);
  float x=p.x-.46f,y=p.y-.26f; float a=atan2f(x,y),n=6.28318f/5; a=fabsf(fmodf(a+6.28318f*2+n/2,n)-n/2); float r=hypotf(x,y); float sx=r*sinf(a),sy=r*cosf(a);
  float nx=.8f,ny=.36f; float st=(sx*nx+sy*ny)-.27f*ny; h=U(h,ext(st*.95f,p.z,.09f,.03f)*.9f,GOLD); break;}
 case 5:{ // a person sitting in prayer
  V q=v(p.x,p.y+.80f,p.z); int m=GREEN; float e=rbox2(p.x,p.z+.02f,.66f,.72f,.05f); if(e>-.13f&&e<-.06f)m=GOLD; h=U(h,box(v(q.x,q.y,q.z+.02f),v(.66f,.055f,.72f),.05f),m);
  float x=fabsf(p.x);
  float b=cap(p,v(0,-.42f,-.30f),v(0,.16f,-.24f),.36f,.26f);
  b=smin(b,cap(v(x,p.y,p.z),v(.20f,-.55f,-.35f),v(.24f,-.54f,.36f),.20f,.19f),.10f);
  b=smin(b,cap(v(x,p.y,p.z),v(.24f,.20f,-.24f),v(.42f,-.12f,-.12f),.135f,.12f),.09f);
  b=smin(b,cap(v(x,p.y,p.z),v(.42f,-.12f,-.12f),v(.27f,-.30f,.26f),.12f,.095f),.04f); h=U(h,b,WHITE);
  h=U(h,ell(sub(v(x,p.y,p.z),v(.25f,-.325f,.38f)),v(.075f,.05f,.13f)),SKIN);
  h=U(h,cap(p,v(0,.36f,-.24f),v(0,.55f,-.20f),.11f,.11f),SKIN); V c=v(0,.68f,-.17f);
  h=U(h,ell(sub(p,c),v(.205f,.235f,.225f)),SKIN);
  V k=sub(p,v(0,.76f,-.19f)); float cp=mx(ell(k,v(.232f,.21f,.25f)),-(k.y+.0f)); h=U(h,cp,BLACK);
  h=U(h,mx(ell(k,v(.243f,.22f,.262f)),fabsf(k.y-.025f)-.03f),GOLD); break;}
 } return h;}
static V normal(V p){float e=.0012f;return nrm(v(map(v(p.x+e,p.y,p.z)).d-map(v(p.x-e,p.y,p.z)).d,map(v(p.x,p.y+e,p.z)).d-map(v(p.x,p.y-e,p.z)).d,map(v(p.x,p.y,p.z+e)).d-map(v(p.x,p.y,p.z-e)).d));}
static float cyaw,syaw,cp_,sp_; // object -> world rotation
static V toW(V a){float x=a.x*cyaw+a.z*syaw,z=-a.x*syaw+a.z*cyaw;float y=a.y*cp_-z*sp_;z=a.y*sp_+z*cp_;return v(x,y,z);}
static V toO(V a){float y=a.y*cp_+a.z*sp_,z=-a.y*sp_+a.z*cp_;float x=a.x*cyaw-z*syaw;z=a.x*syaw+z*cyaw;return v(x,y,z);}
static float env(V d,float r){ // a photo studio: soft boxes above, left and right, dark floor and dark band
  float e=.10f+.30f*ss(-.6f,.9f,d.y); e+=.95f*ss(.45f-r,.72f+r,d.y)*ss(-.9f,.2f,d.z+.6f);
  e+=1.05f*ss(.50f-r,.74f+r,-d.x)*ss(-.65f,-.2f,d.y)*(1-ss(.35f,.65f,d.y)); e+=.55f*ss(.72f-r,.88f+r,d.x)*ss(-.8f,-.3f,d.y);
  e-=.16f*(1-ss(.0f,.22f+r,fabsf(d.y+.12f))); e+=.22f*ss(-.55f,-.95f,d.y); e+=.42f*ss(.55f,.98f,d.z)*(.75f+.5f*d.y+.35f*-d.x); return mx(e,0);}
static V ramp(float e,V a,V b,V c){return e<.62f?mixv(a,b,ss(0,.62f,e)):mixv(b,c,cl((e-.62f)/.75f));}
static float march(V o,V d,float tm){float t=.02f;for(int i=0;i<90&&t<tm;i++){float x=map(add(o,mul(d,t))).d;if(x<.0015f)return t;t+=x*.9f;}return -1;}
static float shadow(V o,V d){float r=1,t=.04f;for(int i=0;i<40&&t<2.5f;i++){float x=map(add(o,mul(d,t))).d;if(x<.001f)return 0;r=mn(r,9*x/t);t+=mx(x,.02f);}return cl(r);}
static V shade(V p,V d,int depth){ H h=map(p); V n=normal(p),nw=toW(n),dw=toW(d); V L=nrm(v(-.45f,.8f,.65f)); V Lo=toO(L);
  float ao=cl(.35f+.65f*cl(map(add(p,mul(n,.12f))).d/.12f)); float sh=shadow(add(p,mul(n,.004f)),Lo); float di=mx(0,dot(nw,L));
  V rw=sub(dw,mul(nw,2*dot(dw,nw))); float fr=powf(1-cl(-dot(dw,nw)),5); float hl=powf(mx(0,dot(rw,L)),60);
  V ro=toO(rw);
  if(h.m==GOLD||h.m==SUN){ float e=env(rw,h.m==SUN?.16f:.05f)*(.45f+.55f*ao)+.12f*di*sh; if(!depth&&march(add(p,mul(n,.01f)),ro,1.2f)>0)e*=.55f;
    if(h.m==SUN)return add(ramp(e+.18f+.25f*di,v(.55f,.16f,.01f),v(1.0f,.60f,.06f),v(1.f,.90f,.45f)),mul(v(1,.9f,.6f),hl*.6f));
    return add(ramp(e,v(.24f,.10f,.015f),v(.93f,.60f,.13f),v(1.f,.93f,.62f)),mul(v(1,.95f,.75f),hl*.7f)); }
  if(h.m==BLACK||h.m==HOLE){ float e=env(rw,.03f); float g=h.m==HOLE?.0f:(.05f+.95f*fr)*e*ao; return add(v(.022f+.05f*di*sh,.024f+.05f*di*sh,.028f+.055f*di*sh),add(v(g,g,g),mul(v(1,1,1),h.m==HOLE?0:hl*.5f))); }
  V al= h.m==PAGE?v(1.f,.955f,.84f):h.m==INKC?v(.45f,.33f,.16f):h.m==WHITE?v(.95f,.965f,.97f):h.m==SKIN?v(.86f,.62f,.45f):h.m==GREEN?v(.03f,.43f,.27f):v(.78f,.10f,.10f);
  float am=(.40f+.22f*nw.y)*ao; if(h.m==SKIN)am=am*.6f+.38f; float l=am+.78f*di*(.25f+.75f*sh); float sp=(.035f+.6f*fr)*env(rw,.2f)*ao; V c=mul(al,l); return add(c,v(sp,sp,sp)); }
int main(int c,char**a){ icon=atoi(a[1]); int N=288,A=4; float yaw[]={-.42f,.35f,.0f,.42f,.38f,.62f},pit[]={.22f,.16f,-.78f,.12f,.10f,.42f},sc[]={1.12f,1.03f,1.14f,1.08f,1.02f,1.17f},oy[]={-.02f,-.02f,-.02f,0,0,-.13f};
  cyaw=cosf(yaw[icon]);syaw=sinf(yaw[icon]);cp_=cosf(pit[icon]);sp_=sinf(pit[icon]);
  unsigned char*o=malloc(N*N*4);
  #pragma omp parallel for schedule(dynamic)
  for(int j=0;j<N;j++)for(int i=0;i<N;i++){float R=0,G=0,B=0,W=0;for(int s=0;s<A*A;s++){float x=((i+(s%A+.5f)/A)/N*2-1)*sc[icon],y=(1-(j+(s/A+.5f)/A)/N*2)*sc[icon]+oy[icon];
    V eye=v(0,0,7),d=nrm(sub(v(x,y,0),eye)); V eo=toO(eye),dd=toO(d); float t=4.5f; int hit=0;for(int q=0;q<220&&t<10;q++){float k=map(add(eo,mul(dd,t))).d;if(k<.0012f){hit=1;break;}t+=k*.85f;}
    if(hit){V z=shade(add(eo,mul(dd,t)),dd,0);R+=cl(z.x);G+=cl(z.y);B+=cl(z.z);W++;}}
    unsigned char*q=o+(j*N+i)*4; if(W){q[0]=255*powf(R/W,.80f);q[1]=255*powf(G/W,.80f);q[2]=255*powf(B/W,.80f);}else q[0]=q[1]=q[2]=0; q[3]=255*W/(A*A);}
  FILE*f=fopen(a[2],"wb");fwrite(o,4,N*N,f);fclose(f);return 0;}
