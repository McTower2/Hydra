import processing.core.*;
import java.awt.*;
import java.awt.image.*;
import java.util.Locale;

final class Renderer {
    final PApplet app;
    final int mapWidth,h;
    final double cellW,cellH;
    final BufferedImage terrain;
    final int[] pixels;
    final ConfigLoader c;
    final Color ink=new Color(0x081519), paper=new Color(0xe6efe2),
        muted=new Color(0x91aaa8), accent=new Color(0xc9f585);
    final Font mono=new Font("Monospaced",Font.PLAIN,12);
    final Font title=new Font("SansSerif",Font.BOLD,22);
    Graphics2D g;
    BufferedImage base;
    WorldGrid cached;
    int lastTick,sourceRevision;
    boolean vectors;
    Renderer(PApplet app,ConfigLoader c){
        this.app=app;this.c=c;
        mapWidth=c.width-264; h=c.height;
        cellW=(double)mapWidth/c.cols; cellH=(double)h/c.rows;
        terrain=new BufferedImage(mapWidth,h,BufferedImage.TYPE_INT_RGB);
        pixels=((DataBufferInt)terrain.getRaster().getDataBuffer()).getData();
    }
    int revision=-1;
    void render(SimulationEngine e,DesktopInputAdapter pointer,InputSystem input,SoundLens lens){
        paint((Graphics2D)app.g.getNative(),e,pointer,input,lens);
    }
    void paint(Graphics2D target,SimulationEngine e,DesktopInputAdapter pointer,InputSystem input,SoundLens lens){
        boolean hud=input.hud,paused=input.paused;
        Action tool=pointer.tool;
        g=(Graphics2D)target.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setFont(mono);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if(!hud)g.scale((double)c.width/mapWidth,1);
        g.clipRect(0,0,mapWidth,h);
        if(base==null || sourceRevision!=e.grid.revision || vectors!=input.vectors || cached!=e.grid || revision!=e.walls.revision || e.tick-lastTick>=4){
            if(base==null)base=new BufferedImage(mapWidth,h,BufferedImage.TYPE_INT_RGB);
            Graphics2D layer=g;
            g=base.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            vectors=input.vectors;
            sourceRevision=e.grid.revision;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            land(e.grid);
            for(Walls.StrokePath path:e.walls.items)drawWall(path,new Color(0xe4ddbb),2.1);
            g.dispose(); g=layer;
            revision=e.walls.revision; cached=e.grid; lastTick=e.tick;
        }
        g.drawImage(base,0,0,null);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        sources(e);
        auras(e);
        transitions(e);
        population(e,hud);
        interaction(e,pointer,lens,hud);
        if(hud)feedback(e,pointer.u,pointer.v,tool);
        g.dispose();
        if(!hud)return;
        g=(Graphics2D)target.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        panel(e,tool,hud,paused,lens,input.speed);
        g.dispose();
    }
    // A continuous copper / deep blue / turquoise scale with subtle contours.
    final int[] ramp=palette();
    static int[] palette(){
        int[] stops={0x9c422b,0x552c27,0x211e2c,0x102e40,0x115261,0x117d85,0x39a9ae,0x79d9cc,0xb6f4de};
        int[] rgb=new int[4097];
        for(int i=0;i<rgb.length;i++){
            int k=Math.min(7,i/512);
            double t=i/512.0-k;
            t=t*t*(3-2*t);
            double contour=9*Math.pow(Math.max(0,Math.cos(i*Math.PI/128)),10);
            for(int bit=0;bit<=16;bit+=8){
                int a=(stops[k]>>bit)&255,b=(stops[k+1]>>bit)&255;
                rgb[i]|=(int)(a+(b-a)*t+contour)<<bit;
            }
        }
        return rgb;
    }
    void land(WorldGrid w){
        int p=0;
        for(int y=0;y<h;y++){
            double gy=Math.max(0,(y+.5)/cellH-.5);
            int row=(int)gy*w.w, below=Math.min(row+w.w,w.n-w.w);
            double b=gy-(int)gy;
            for(int x=0;x<mapWidth;x++){
                double gx=Math.max(0,(x+.5)/cellW-.5);
                int i=(int)gx,j=Math.min(i+1,w.w-1);
                double a=gx-i;
                double z=(w.water[row+i]*(1-a)+w.water[row+j]*a)*(1-b)
                        +(w.water[below+i]*(1-a)+w.water[below+j]*a)*b;
                double wear=(w.damage[row+i]*(1-a)+w.damage[row+j]*a)*(1-b)
                        +(w.damage[below+i]*(1-a)+w.damage[below+j]*a)*b;
                pixels[p++]=ramp[(int)(4096*z)]+((int)(37*wear*(1-z))<<16);
            }
        }
        g.drawImage(terrain,0,0,null);
        if(!vectors)return;
        for(int i=0;i<w.n;i++){
            int x=(int)((i%w.w+.5)*cellW),y=(int)((i/w.w+.5)*cellH);
            if(!w.wall[i] && i%w.w%6==2 && i/w.w%6==2 && i+1<w.n && i+w.w<w.n){
                g.setColor(new Color(220,255,255,42));
                double angle=Math.atan2(w.water[i]-w.water[i+w.w],w.water[i]-w.water[i+1]);
                g.drawLine(x,y,x+(int)(6*Math.cos(angle)),y+(int)(6*Math.sin(angle)));
                g.fillRect(x-1,y-1,2,2);
            }
        }
    }
    void drawWall(Walls.StrokePath wall,Color color,double width){
        if(wall==null||wall.points.isEmpty())return;
        Stroke old=g.getStroke();
        java.awt.geom.Path2D.Double curve=new java.awt.geom.Path2D.Double();
        curve.moveTo(wall.points.get(0).x*cellW,wall.points.get(0).y*cellH);
        for(int i=0;i<wall.points.size();i++){
            java.awt.geom.Point2D.Double pt=wall.points.get(i);
            if(i==0||i==wall.points.size()-1){curve.lineTo(pt.x*cellW,pt.y*cellH);continue;}
            java.awt.geom.Point2D.Double prev=wall.points.get(i-1),next=wall.points.get(i+1);
            double pre=Math.min(.48,.65/pt.distance(prev)),post=Math.min(.48,.65/pt.distance(next));
            curve.lineTo((pt.x+(prev.x-pt.x)*pre)*cellW,(pt.y+(prev.y-pt.y)*pre)*cellH);
            curve.quadTo(pt.x*cellW,pt.y*cellH,(pt.x+(next.x-pt.x)*post)*cellW,(pt.y+(next.y-pt.y)*post)*cellH);
        }
        // Layered embankment: soft shade, dark bed, sandstone rim and a fine crest.
        float size=(float)(width*Math.min(cellW,cellH));
        boolean solid=color.getAlpha()==255;
        if(solid){
            g.translate(0,size*.14);
            strokeWall(curve,size*1.48f,new Color(2,10,19,55));
            strokeWall(curve,size*1.22f,new Color(1,8,16,104));
            g.translate(0,-size*.14);
        }
        strokeWall(curve,size,new Color(10,26,32,solid?238:115));
        strokeWall(curve,size*.78f,color);
        if(solid){
            strokeWall(curve,size*.56f,new Color(0x958975));
            strokeWall(curve,size*.38f,new Color(0x524e4b));
            strokeWall(curve,size*.10f,new Color(0xe6bf82));
        }
        g.setStroke(old);
    }
    void strokeWall(Shape path,float width,Color color){
        g.setStroke(new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(color);g.draw(path);
    }
    void sources(SimulationEngine e){
        for(WorldGrid.Pulse s:e.grid.pulses){
            boolean spring=s.amount>0;
            double phase=((e.tick-s.start)%120)/120.;
            int x=(int)((s.x+.5)*cellW),y=(int)((s.y+.5)*cellH);
            Color tint=spring?new Color(0x9dffff):new Color(0xffad6b);
            double opacity=s.envelope(e.tick);
            for(int i=0;i<2;i++){
                double t=(phase+.5*i)%1;
                double r=c.radius*(spring?t:1-t);
                int dx=(int)(cellW*r),dy=(int)(cellH*r);
                g.setColor(new Color(tint.getRed(),tint.getGreen(),tint.getBlue(),(int)(165*opacity*(1-t))));
                g.drawOval(x-dx,y-dy,2*dx,2*dy);
            }
            int size=(int)(5+3*Math.sin(phase*Math.PI*4));
            g.setColor(new Color(tint.getRed(),tint.getGreen(),tint.getBlue(),(int)(220*opacity)));
            g.fillOval(x-size,y-size,size*2,size*2);
        }
    }
    final Color[] auraColors={new Color(0xff2247),new Color(0x00ff68),new Color(0xffb526)};
    final BufferedImage[] halos=new BufferedImage[3];
    void halo(int kind,double x,double y,double radius,double strength){
        if(halos[kind]==null){
            BufferedImage img=halos[kind]=new BufferedImage(160,160,BufferedImage.TYPE_INT_ARGB);
            for(int j=0;j<160;j++)for(int i=0;i<160;i++){
                double angle=Math.atan2(j-79.5,i-79.5);
                double edge=.928+.044*Math.sin(3*angle+kind)+.025*Math.cos(5*angle);
                double d=Math.hypot(i-79.5,j-79.5)/(80*edge);
                double fall=Math.max(0,1-d*d);
                int alpha=(int)(178*fall*fall+21*Math.exp(-420*(d-.72)*(d-.72)));
                img.setRGB(i,j,(alpha<<24)|(auraColors[kind].getRGB()&0xffffff));
            }
        }
        int r=(int)(radius+2*Math.sin(.07*lastTick+x));
        g.setComposite(AlphaComposite.SrcOver.derive((float)strength));
        int ry=(int)(r*(.94+.045*Math.cos(.055*lastTick+y)));
        g.drawImage(halos[kind],(int)(x*cellW)-r,(int)(y*cellH)-ry,2*r,2*ry,null);
    }
    void auras(SimulationEngine e){
        Composite previous=g.getComposite();
        for(Faction f:e.groups)if(f.patron!=null)
            halo(2,f.x,f.y,56+5*Math.sin(e.tick*.06),.76);
        for(Signal s:e.glows){
            double t=(e.tick-s.tick)/105.0;
            boolean raid=s.type.equals("raid");
            halo(raid?0:1,s.x,s.y,(raid?49:55)+24*t,1-t*t);
        }
        g.setComposite(previous);
    }
    Color tone(Faction f){
        int original=Union.baseColor(f);
        Union.Link l=f.link;
        if(l==null||l.fraction()<=.5)return new Color(original);
        int target=l.debtor==null?Union.blend(original,Union.baseColor(l.other(f)),.5)
            :Union.baseColor(l.other(l.debtor));
        return new Color(Union.blend(original,target,2*l.fraction()-1));
    }
    void transitions(SimulationEngine e){
        Stroke old=g.getStroke();
        Composite composite=g.getComposite();
        for(Faction f:e.groups){
            Union.Link l=f.link;
            if(l==null||f!=l.a||l.fraction()<.25)continue;
            double t=l.fraction(), breath=Math.sin(e.tick*.075);
            int kind=l.debtor==null?1:2;
            Color tint=auraColors[kind];
            int x=(int)(l.a.x*cellW),y=(int)(l.a.y*cellH);
            int u=(int)(l.b.x*cellW),v=(int)(l.b.y*cellH);
            g.setStroke(new BasicStroke((float)(1+2*t),BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            if(kind==1){
                g.setColor(new Color(38,255,162,165));
                g.drawLine(x,y,u,v);
            }
            for(Faction member:new Faction[]{l.a,l.b}){
                if(kind==2 && member!=l.debtor)continue;
                double r=42+19*t+4*breath;
                halo(kind,member.x,member.y,r*1.35,t*.52);
                g.setComposite(composite);
                int cx=(int)(member.x*cellW),cy=(int)(member.y*cellH),size=(int)r;
                g.setColor(new Color(6,23,26,135));
                g.drawOval(cx-size,cy-size,2*size,2*size);
                g.setColor(l.eligible?tint:new Color(0xc8d7ce));
                g.drawArc(cx-size,cy-size,2*size,2*size,90,-(int)(360*t));
            }
        }
        g.setStroke(old);
    }
    void transitionPanel(SimulationEngine e){
        if(h<660)return;
        Union.Link best=null;
        for(Faction f:e.groups)
            if(f.link!=null && (best==null || f.link.fraction()>best.fraction()))best=f.link;
        int y=h-320;
        g.setColor(new Color(0x102729));g.fillRoundRect(16,y-22,232,60,12,12);
        if(e.tick-e.union.lastChange<150){
            g.setColor(auraColors[e.union.lastWasMerge?1:2]);
            g.drawString(e.union.lastLabel,25,y);
            g.setColor(muted);g.drawString("INDIVIDUAL ENERGY RETAINED",25,y+22);
        }else if(best!=null){
            boolean merge=best.debtor==null;
            Faction from=merge?best.a:best.debtor;
            g.setColor(auraColors[merge?1:2]);
            g.drawString(best.name()+"   "+(from.id+1)+(merge?" + ":" > ")+(best.other(from).id+1),25,y);
            g.drawString((int)(best.fraction()*100)+"%",201,y);
            g.fillRoundRect(25,y+9,(int)(212*best.fraction()),4,4,4);
            g.setColor(muted);
            g.drawString(!best.eligible?"RECEDING":merge?"RECIPROCAL AID":"PERSISTENT DEFICIT",25,y+30);
        }else{
            g.setColor(muted);g.drawString("COMMUNITY TRANSITIONS",25,y);
            g.setColor(paper);g.drawString("No active union",25,y+22);
        }
    }
    void population(SimulationEngine e,boolean hud){
        for(Faction f:e.groups)if(f.patron!=null){
            int x=(int)(f.x*cellW),y=(int)(f.y*cellH);
            int dx=(int)(f.patron.x*cellW)-x,dy=(int)(f.patron.y*cellH)-y;
            g.setColor(new Color(255,215,145,115)); g.drawLine(x,y,x+dx,y+dy);
            double t=(e.tick%90)/90.0;
            g.setColor(tone(f.patron));g.fillRect(x+(int)(dx*t)-2,y+(int)(dy*t)-2,5,5);
        }
        for(Faction f:e.groups){
            Color col=tone(f);
            Color glow=new Color(col.getRed(),col.getGreen(),col.getBlue(),48);
            Color[] fade=new Color[4];
            for(int j=0;j<4;j++)fade[j]=new Color(col.getRed(),col.getGreen(),col.getBlue(),150-39*j);
            java.awt.geom.Path2D.Double tail=new java.awt.geom.Path2D.Double();
            for(Agent a:f.members){
                double x=a.x*cellW,y=a.y*cellH;
                for(int t=0;t<48;t+=12){
                    tail.reset();tail.moveTo(x,y);
                    for(int step=3;step<=12;step+=3){
                        int j=(a.head+48-t-step)%48;
                        int k=(j+1)%48;
                        x=a.tx[j]*cellW;y=a.ty[j]*cellH;
                        tail.quadTo(a.tx[k]*cellW,a.ty[k]*cellH,x,y);
                    }
                    g.setColor(fade[t/12]);g.draw(tail);
                }
            }
            // Short kinship links only, with bounded sampling per member.
            int n=f.members.size();
            for(int i=0;i<n;i++){
                Agent a=f.members.get(i);
                int x=(int)(a.x*cellW),y=(int)(a.y*cellH);
                for(int j=i+1;j<Math.min(n,i+8);j++){
                    Agent b=f.members.get(j);
                    if(Math.hypot(a.x-b.x,a.y-b.y)<5){
                        g.setColor(new Color((col.getRGB()&0xffffff)|0x47000000,true));
                        g.drawLine(x,y,(int)(b.x*cellW),(int)(b.y*cellH));break;
                    }
                }
                if(a.remaining>0){
                    g.setColor(paper);
                    g.drawLine(x,y,x+(int)(12*Math.cos(a.angle)),y+(int)(12*Math.sin(a.angle)));
                }
                int r=2+(int)Math.min(4,a.energy);
                g.setColor(glow);
                g.fillOval(x-r-6,y-r-6,2*r+12,2*r+12);
                g.fillOval(x-r-3,y-r-3,2*r+6,2*r+6);
                g.setColor(ink);g.fillOval(x-r-1,y-r-1,2*r+2,2*r+2);
                g.setColor(col);g.fillOval(x-r,y-r,2*r,2*r);
                g.setColor(paper);g.fillRect(x-1,y-1,2,2);
            }
            if(!hud)continue;
            int x=(int)(f.x*cellW),y=(int)(f.y*cellH)-22;
            g.setColor(ink);g.fillRect(x-25,y-13,51,18);
            g.setColor(col);g.drawString(String.format(Locale.ROOT,"%02d /%02d",f.id+1,n),x-24,y);
        }
    }
    void interaction(SimulationEngine e,DesktopInputAdapter p,SoundLens lens,boolean hud){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        Stroke saved=g.getStroke();
        int flashes=0;
        java.util.Iterator<Signal> recent=e.impacts.descendingIterator();
        while(recent.hasNext()){
            Signal s=recent.next();
            int age=e.tick-s.tick;
            boolean raid=s.type.equals("raid");
            if(age>36 || (raid && flashes++>=12))continue;
            int x=(int)(s.x*mapWidth), y=(int)(s.y*h);
            int alpha=(int)((1-age/37.0)*(raid?235:155));
            Color hue=raid?new Color(255,87,53,alpha):s.type.equals("add")?
                new Color(86,238,255,alpha):new Color(255,178,70,alpha);
            g.setColor(hue);
            int r=raid?5+age/2:(int)((s.type.equals("add")?age:36-age)*cellW*c.radius/27);
            g.setStroke(new BasicStroke(raid?2.4f:1.6f));
            g.drawOval(x-r,y-r,2*r,2*r);
            if(raid){
                g.drawLine(x-4,y-4,x+4,y+4);g.drawLine(x-4,y+4,x+4,y-4);
            }
        }
        if(lens.active && hud){
            int x=(int)(lens.x*cellW),y=(int)(lens.y*cellH);
            int rx=(int)(lens.radius*cellW),ry=(int)(lens.radius*cellH);
            g.setColor(new Color(195,252,174,16));g.fillOval(x-rx,y-ry,2*rx,2*ry);
            g.setColor(accent);
            g.setStroke(new BasicStroke(1.3f,0,0,10,new float[]{3,6},0));
            g.drawOval(x-rx,y-ry,2*rx,2*ry);
        }
        if(p.dragging){
            drawWall(p.path,new Color(255,225,164,188),2.1);
        }else if(p.tool==Action.ERASE && p.inside()){
            drawWall(e.walls.nearest(p.u*c.cols,p.v*c.rows),new Color(255,76,61,230),2.6);
        }
        if(p.tool==Action.BUILD && p.inside()){
            int r=(int)Math.min(cellW,cellH);
            g.setStroke(new BasicStroke(1.6f));g.setColor(paper);
            g.drawOval((int)(p.u*mapWidth)-r,(int)(p.v*h)-r,2*r,2*r);
        }
        g.setStroke(saved);
    }
    void feedback(SimulationEngine e,double u,double v,Action tool){
        for(Signal s:e.signals.values()){
            if(s.type.equals("add")||s.type.equals("drain")||s.type.equals("raid"))continue;
            int age=e.tick-s.tick;
            if(age>36)continue;
            int x=(int)(s.x*mapWidth),y=(int)(s.y*h),r=8+age;
            g.setColor(new Color(255,215,164,210-age*5));
            g.drawOval(x-r,y-r,2*r,2*r);g.drawString(s.type,x+r,y);
        }
        if(tool!=Action.BUILD && u>=0&&u<1&&v>=0&&v<1){
            int x=(int)(u*mapWidth),y=(int)(v*h);
            int r=tool.ordinal()<2?c.radius:tool==Action.SPAWN?3:1;
            int rx=(int)(cellW*r),ry=(int)(cellH*r);
            g.setColor(paper);g.drawOval(x-rx,y-ry,2*rx,2*ry);
            g.drawLine(x-5,y,x+5,y);g.drawLine(x,y-5,x,y+5);
        }
    }
    void panel(SimulationEngine e,Action tool,boolean hud,boolean paused,SoundLens lens,double speed){
        g.translate(mapWidth,0);
        g.setColor(ink);g.fillRect(0,0,264,h);
        g.setFont(title);g.setColor(paper);g.drawString("STAGNAZIONE",20,38);
        g.setFont(mono);g.setColor(accent);g.drawString(String.format(Locale.ROOT,"IDRA 05   %ds    [-/+] %.2fx",e.tick/60,speed),21,61);
        MacroMetrics m=e.metrics;
        g.drawString(paused?"PAUSED":m.regime,21,99);
        g.setColor(paper);
        g.drawString("[1-8] "+(e.scenario.ordinal()+1)+" / "+e.scenario.name().replace('_',' '),21,80);
        g.setColor(muted);
        g.drawString((lens.active?"[L] LOCAL "+lens.population+" AGENTS":"[L] GLOBAL")+String.format(Locale.ROOT,"  R %.1f",lens.radius==0?(double)c.listenRadius:lens.radius),21,118);
        if(hud){
            String[] labels={"SCARCITY","INEQUALITY","FRICTION","MONOPOLY","HARMONY","MIGRATING","SOIL STRESS"};
            double[] values={m.scarcityIndex,m.inequalityIndex,m.frictionRate,m.monopolyIndex,m.harmonyIndex,m.migrationShare,m.soilStress};
            for(int i=0;i<labels.length;i++){
                int y=144+i*Math.min(40,(h-(h>=660?510:410))/7);
                g.setColor(muted);g.drawString(labels[i],21,y);
                g.setColor(paper);g.drawString(String.format(Locale.ROOT,"%3.0f%%",100*values[i]),210,y);
                g.setColor(new Color(0x20383a));g.fillRect(21,y+7,221,3);
                g.setColor(accent);g.fillRect(21,y+7,(int)(221*values[i]),3);
            }
            transitionPanel(e);
            g.setColor(muted);
            g.drawString("DRY",21,h-231);g.drawString("WET",221,h-231);
            for(int j=0;j<160;j++){
                g.setColor(new Color(ramp[j*4096/159]));
                g.drawLine(51+j,h-239,51+j,h-232);
            }
            g.drawString(e.groups.size()+" GROUPS   "+e.agents.size()+" AGENTS   "+(app==null?"--":(int)app.frameRate)+" FPS",21,h-206);
            double total=0;
            for(Faction f:e.groups)total+=f.wealth;
            double pos=0;
            for(Faction f:e.groups){
                int start=(int)pos;
                pos+=221*f.wealth/Math.max(.000001,total);
                g.setColor(tone(f));g.fillRect(21+start,h-193,(int)pos-start,8);
            }
        }
        String[] legend={"RAID","AID","TRIBUTE"};
        for(int i=0;i<3;i++){
            g.setColor(auraColors[i]);g.fillOval(22+i*73,h-177,8,8);
            g.setColor(paper);g.drawString(legend[i],36+i*73,h-169);
        }
        g.setColor(muted);g.drawString("[V] FLOW",135,h-24);
        g.setColor(accent);g.drawString("+ "+tool+(e.tick<e.rainUntil?"      / RAIN":""),21,h-147);
        for(int i=0;i<9;i++){
            g.setColor(i==tool.ordinal()?paper:muted);
            g.drawString("["+Character.toUpperCase(c.keys.charAt(i))+"] "+Action.values()[i],21+114*(i%2),h-116+23*(i/2));
        }
    }
}



