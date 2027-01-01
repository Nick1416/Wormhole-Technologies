package com.nick1416.wormholetech.client.gui;

import com.nick1416.wormholetech.knowledge.ClueViewMessage;
import com.nick1416.wormholetech.knowledge.ClueWeb;
import com.nick1416.wormholetech.mode.ModeNetwork;
import com.nick1416.wormholetech.util.TextArgs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import java.util.*;

/** Pannable, zoomable web of discovered clue topics. */
@SideOnly(Side.CLIENT)
final class ClueWebPanel extends Gui {
    private static final int CW=108, CH=32, FOOTER=14, NEW=0xFFFFD45C;
    private NBTTagCompound web=new NBTTagCompound();
    private final Map<String,ItemStack> icons=new HashMap<>();
    private final Set<String> recent=new HashSet<>();
    private int x,y,w,h;
    private double panX,panY;
    private float zoom=1f;
    private boolean initialized,pressed,dragged;
    private int pressX,pressY,lastX,lastY;
    private String selected;
    private int factScroll,factMax;
    private boolean active=true;
    private final NBTTagCompound localViewedNodes=new NBTTagCompound(),localViewedFacts=new NBTTagCompound();

    void setActive(boolean active) {
        this.active=active;
        if(active && selected!=null && ClueWeb.isNew(web,selected)) view(selected);
    }

    void setData(NBTTagCompound data) {
        NBTTagCompound incoming=data.getCompoundTag("ClueWeb");
        web=incoming.copy();
        if(web.hasKey("Nodes")) {
            web.setTag("ViewedNodes",merge(web.getCompoundTag("ViewedNodes"),localViewedNodes));
            web.setTag("ViewedFacts",merge(web.getCompoundTag("ViewedFacts"),localViewedFacts));
        }
        if(selected!=null) {
            if(!known(selected)) close();
            else if(active && ClueWeb.isNew(web,selected)) view(selected);
        }
    }

    private static NBTTagCompound merge(NBTTagCompound a,NBTTagCompound b) {
        NBTTagCompound out=a.copy();
        for(String k:b.getKeySet())out.setBoolean(k,true);
        return out;
    }

    public boolean hasNew() {
        for(ClueWeb.Node n:ClueWeb.NODES) if(ClueWeb.isNew(web,n.id)) return true;
        return false;
    }

    private boolean known(String id) { return id!=null && web.getCompoundTag("Nodes").getBoolean(id); }
    private static boolean inside(int mx,int my,int x,int y,int w,int h) {
        return mx>=x && my>=y && mx<x+w && my<y+h;
    }
    private int panelW() { return selected==null?0:Math.min(Math.max(0,w-3),Math.max(112,Math.min(180,w*42/100))); }
    private int mapW() { return selected==null?w:w-panelW()-3; }
    private int mapH() { return h-FOOTER; }
    private int panelX() { return x+mapW()+3; }
    private double sx(ClueWeb.Node n) { return x+mapW()/2.0+panX+n.x*zoom; }
    private double sy(ClueWeb.Node n) { return y+mapH()/2.0+panY+n.y*zoom; }

    void layout(int x,int y,int w,int h) {
        boolean resized=this.w!=w || this.h!=h;
        this.x=x;this.y=y;this.w=w;this.h=h;
        if(!initialized || resized) {
            initialized=!web.getCompoundTag("Nodes").hasNoTags();
            center();
        }
    }

    private void center() {
        double minX=Double.MAX_VALUE,minY=Double.MAX_VALUE,maxX=-Double.MAX_VALUE,maxY=-Double.MAX_VALUE;
        for(ClueWeb.Node n:ClueWeb.NODES) if(known(n.id)) {
            minX=Math.min(minX,n.x-CW/2);maxX=Math.max(maxX,n.x+CW/2);
            minY=Math.min(minY,n.y-CH/2);maxY=Math.max(maxY,n.y+CH/2);
        }
        if(minX==Double.MAX_VALUE) return;
        NBTTagList links=web.getTagList("Links",10);
        for(int i=0;i<links.tagCount();i++) {
            NBTTagCompound l=links.getCompoundTagAt(i);
            ClueWeb.Node a=ClueWeb.node(l.getString("From"));
            if(a==null || !known(a.id) || !l.getString("To").isEmpty()) continue;
            double[] end=lead(a,l);
            minX=Math.min(minX,end[2]-8);maxX=Math.max(maxX,end[2]+8);
            minY=Math.min(minY,end[3]-8);maxY=Math.max(maxY,end[3]+8);
        }
        double fit=Math.min((mapW()-8)/(maxX-minX),(mapH()-8)/(maxY-minY));
        zoom=(float)Math.max(.7,Math.min(1.15,fit));
        panX=-(minX+maxX)/2*zoom;
        panY=-(minY+maxY)/2*zoom;
        if(fit<.7) {
            // Preserve readable text; begin at the earliest topic and let the player pan onward.
            if(selected!=null && known(selected)) {
                ClueWeb.Node n=ClueWeb.node(selected);
                panX=-n.x*zoom;panY=-n.y*zoom;
            } else {
                ClueWeb.Node first=ClueWeb.NODES[0];
                panX=-mapW()/2.0+CW*zoom/2.0+8-first.x*zoom;
                panY=-first.y*zoom;
                // If newer discoveries exist, show the newest unread one.
                if(ClueWeb.isNew(web,"talvora")) {
                    ClueWeb.Node n=ClueWeb.node("talvora");
                    panX=-n.x*zoom;panY=-n.y*zoom;
                } else for(ClueWeb.Node n:ClueWeb.NODES) if(ClueWeb.isNew(web,n.id)) {
                    panX=-n.x*zoom;panY=-n.y*zoom;
                    break;
                }
            }
        }
    }

    /** World-space endpoints of a short lead; never reveals the destination. */
    private static double[] lead(ClueWeb.Node a,NBTTagCompound l) {
        double dx=l.getInteger("DX")/100.0,dy=l.getInteger("DY")/100.0;
        double[] start=edge(dx,dy);
        return new double[]{a.x+start[0],a.y+start[1],a.x+start[0]+dx*22,a.y+start[1]+dy*22};
    }
    private static double[] edge(double dx,double dy) {
        double tx=Math.abs(dx)<.0001?Double.MAX_VALUE:(CW/2.0+1)/Math.abs(dx);
        double ty=Math.abs(dy)<.0001?Double.MAX_VALUE:(CH/2.0+1)/Math.abs(dy);
        double t=Math.min(tx,ty);
        return new double[]{dx*t,dy*t};
    }

    private ItemStack icon(ClueWeb.Node n) {
        ItemStack s=icons.get(n.id);
        if(s==null) {
            s=ClueWeb.iconStack(n);
            icons.put(n.id,s);
        }
        return s;
    }
    private static String title(ClueWeb.Node n) {
        return I18n.format("gui.wormholetech.tablet.web.node."+n.id);
    }
    private double px(double wx) { return x+mapW()/2.0+panX+wx*zoom; }
    private double py(double wy) { return y+mapH()/2.0+panY+wy*zoom; }

    private void clip(Minecraft mc,int cx,int cy,int cw,int ch) {
        TabletText.clip(mc,cx,cy,cw,ch);
    }

    void draw(Minecraft mc,FontRenderer fr,int mx,int my) {
        int mw=mapW(),mh=mapH();
        drawRect(x,y,x+mw,y+h,0xFF0A1017);
        clip(mc,x,y,mw,mh);
        // Subtle moving grid gives a sense of position while panning.
        int step=Math.max(12,Math.round(24*zoom));
        int ox=(int)Math.floor(px(0)-x)%step,oy=(int)Math.floor(py(0)-y)%step;
        if(ox<0)ox+=step;if(oy<0)oy+=step;
        for(int gx=x+ox;gx<x+mw;gx+=step)
            for(int gy=y+oy;gy<y+mh;gy+=step)
                drawRect(gx,gy,gx+1,gy+1,0xFF1C2B36);

        NBTTagList links=web.getTagList("Links",10);
        List<double[]> questions=new ArrayList<>();
        for(int i=0;i<links.tagCount();i++) {
            NBTTagCompound l=links.getCompoundTagAt(i);
            ClueWeb.Node a=ClueWeb.node(l.getString("From"));
            if(a==null || !known(a.id)) continue;
            String to=l.getString("To");
            if(!to.isEmpty()) {
                ClueWeb.Node b=ClueWeb.node(to);
                if(b!=null && known(to)) line(sx(a),sy(a),sx(b),sy(b),false,0xFF46C8BE);
            } else {
                double[] e=lead(a,l);
                line(px(e[0]),py(e[1]),px(e[2]),py(e[3]),true,0xFFE0B860);
                questions.add(new double[]{px(e[2]+l.getInteger("DX")/100.0*5),
                                           py(e[3]+l.getInteger("DY")/100.0*5)});
            }
        }
        for(double[] q:questions) {
            int qx=(int)Math.round(q[0]),qy=(int)Math.round(q[1]);
            drawRect(qx-4,qy-5,qx+5,qy+5,0xFF0A1017);
            fr.drawString("?",qx-fr.getStringWidth("?")/2+1,qy-4,0xE0B860);
        }

        for(ClueWeb.Node n:ClueWeb.NODES) if(known(n.id)) {
            double cx=sx(n),cy=sy(n);
            double hw=CW*zoom/2.0,hh=CH*zoom/2.0;
            if(cx+hw<x || cx-hw>x+mw || cy+hh<y || cy-hh>y+mh) continue;
            boolean sel=n.id.equals(selected);
            boolean hover=inside(mx,my,x,y,mw,mh) && Math.abs(mx-cx)<=hw && Math.abs(my-cy)<=hh;
            GlStateManager.pushMatrix();
            GlStateManager.translate(cx-hw,cy-hh,0);
            GlStateManager.scale(zoom,zoom,1);
            drawRect(0,0,CW,CH,sel?0xFF7FF0E6:hover?0xFF65AFA9:n.planet>0?0xFF6D5C9B:0xFF345563);
            drawRect(1,1,CW-1,CH-1,sel?0xFF1B4148:hover?0xFF1D303D:0xFF15212C);
            if(web.getCompoundTag("Acquired").hasKey(n.id))
                drawRect(1,1,CW-1,CH-1,0x4D65D8C8); // Soft teal at 30% opacity over the opaque card.
            drawIcon(mc,icon(n),5,8);
            int max=CW-25-8; // leave room for the unread dot and the card border
            List<String> rows=TabletText.wrap(fr,title(n),max);
            float textScale=1f;
            if(rows.size()>3) {
                textScale=3f/rows.size();
            }
            int rowH=Math.max(9,fr.FONT_HEIGHT);
            if(rows.size()*rowH*textScale>CH-4) textScale=(CH-4f)/(rows.size()*rowH);
            GlStateManager.pushMatrix();
            GlStateManager.translate(25,(CH-rows.size()*rowH*textScale)/2f,0);
            GlStateManager.scale(textScale,textScale,1);
            for(int i=0;i<rows.size();i++) fr.drawString(rows.get(i),0,i*rowH,0xE0EAF0);
            GlStateManager.popMatrix();
            if(ClueWeb.isNew(web,n.id)) drawRect(CW-7,3,CW-3,7,NEW);
            GlStateManager.popMatrix();
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        drawRect(x,y+mh,x+mw,y+h,0xFF101B24);
        String center=I18n.format("gui.wormholetech.tablet.web.center");
        int bw=centerW(fr);
        fr.drawString(RepositoryPanel.trim(fr,I18n.format("gui.wormholetech.tablet.web.controls"),Math.max(0,mw-bw-10)),
                x+4,y+mh+3,0x8295A2);
        int bx=x+mw-bw;
        drawRect(bx,y+mh+1,x+mw,y+h,inside(mx,my,bx,y+mh,bw,FOOTER)?0xFF2E3F4E:0xFF1C2C38);
        RepositoryPanel.fitCentered(fr,center,bx+bw/2,y+mh+3,bw-4,0xB4C2CC);

        if(selected!=null && known(selected)) drawDetails(mc,fr,mx,my);
        ClueWeb.Node hovered=at(mx,my);
        if(hovered!=null && !dragged) drawNodeTooltip(mc,fr,hovered,mx,my);
    }

    private void drawNodeTooltip(Minecraft mc,FontRenderer fr,ClueWeb.Node n,int mx,int my) {
        int max=Math.max(1,Math.min(140,mapW()-12));
        List<String> rows=new ArrayList<>(TabletText.wrap(fr,title(n),max));
        String acquired=web.getCompoundTag("Acquired").getString(n.id);
        if(!acquired.isEmpty())
            rows.addAll(TabletText.wrap(fr,net.minecraft.util.text.TextFormatting.AQUA+I18n.format("gui.wormholetech.tablet.web.acquired."+acquired),max));
        int tw=0;
        for(String row:rows)tw=Math.max(tw,fr.getStringWidth(row));
        int lh=Math.max(9,fr.FONT_HEIGHT);
        tw+=8;
        int th=rows.size()*lh+6;
        int tx=mx+10,ty=my+12;
        if(tx+tw>x+mapW()-2)tx=mx-tw-6;
        if(ty+th>y+mapH()-2)ty=my-th-6;
        tx=Math.max(x+2,Math.min(tx,x+mapW()-tw-2));
        ty=Math.max(y+2,Math.min(ty,y+mapH()-th-2));
        GlStateManager.disableDepth();
        drawRect(tx,ty,tx+tw,ty+th,0xFF46C8BE);
        drawRect(tx+1,ty+1,tx+tw-1,ty+th-1,0xFF101B24);
        for(int i=0;i<rows.size();i++)fr.drawString(rows.get(i),tx+4,ty+3+i*lh,0xE0EAF0);
        GlStateManager.enableDepth();
    }

    private int centerW(FontRenderer fr) {
        return fr.getStringWidth(I18n.format("gui.wormholetech.tablet.web.center"))+10;
    }
    private void drawIcon(Minecraft mc,ItemStack stack,int ix,int iy) {
        if(stack.isEmpty()) return;
        GlStateManager.color(1,1,1,1);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack,ix,iy);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableDepth();
    }

    private void line(double x1,double y1,double x2,double y2,boolean dashed,int color) {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770,771,1,0);
        GlStateManager.color(((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f,1f);
        GlStateManager.glLineWidth(Math.max(1f,1.5f*zoom));
        GL11.glBegin(GL11.GL_LINES);
        if(!dashed) {
            GL11.glVertex2d(x1,y1);GL11.glVertex2d(x2,y2);
        } else {
            double len=Math.hypot(x2-x1,y2-y1);
            for(double d=0;d<len;d+=6) {
                double a=d/len,b=Math.min(len,d+3)/len;
                GL11.glVertex2d(x1+(x2-x1)*a,y1+(y2-y1)*a);
                GL11.glVertex2d(x1+(x2-x1)*b,y1+(y2-y1)*b);
            }
        }
        GL11.glEnd();
        GlStateManager.glLineWidth(1f);
        GlStateManager.color(1,1,1,1);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    private void drawDetails(Minecraft mc,FontRenderer fr,int mx,int my) {
        ClueWeb.Node n=ClueWeb.node(selected);
        int dx=panelX(),dw=x+w-dx;
        drawRect(dx,y,x+w,y+h,0xFF345563);
        drawRect(dx+1,y+1,x+w-1,y+h-1,0xFF111D27);
        drawIcon(mc,icon(n),dx+5,5+y);
        List<String> heading=TabletText.wrap(fr,title(n),dw-25-18);
        for(int i=0;i<heading.size();i++) fr.drawString(heading.get(i),dx+25,y+5+i*9,0x7FF0E6);
        fr.drawString("x",x+w-11,y+5,inside(mx,my,x+w-16,y,16,16)?0xFFFFFF:0x8A9AA6);
        int top=y+Math.max(27,10+heading.size()*9);
        drawRect(dx+5,top-3,x+w-5,top-2,0xFF283D49);

        int bottom=y+h-4,viewH=Math.max(0,bottom-top);
        int lh=Math.max(9,fr.FONT_HEIGHT);
        int textW=Math.max(1,dw-13-8);
        int total=2;
        List<String> facts=new ArrayList<>();
        for(ClueWeb.Fact f:ClueWeb.FACTS) {
            if(!f.node.equals(selected) || !web.getCompoundTag("Facts").getBoolean(f.id))continue;
            facts.add(f.id);
            total+=TabletText.wrap(fr,TextArgs.format("gui.wormholetech.tablet.web.fact."+f.id),textW).size()*lh+6;
        }
        factMax=Math.max(0,total-viewH);
        factScroll=Math.max(0,Math.min(factScroll,factMax));
        clip(mc,dx+1,top,dw-2,viewH);
        int ly=top+2-factScroll;
        for(ClueWeb.Fact f:ClueWeb.FACTS) {
            if(!f.node.equals(selected) || !web.getCompoundTag("Facts").getBoolean(f.id)) continue;
            boolean fresh=recent.contains(f.id) || !web.getCompoundTag("ViewedFacts").getBoolean(f.id);
            drawRect(dx+6,ly+2,dx+9,ly+5,fresh?NEW:0xFF46C8BE);
            List<String> rows=TabletText.wrap(fr,TextArgs.format("gui.wormholetech.tablet.web.fact."+f.id),textW);
            for(String row:rows) {fr.drawString(row,dx+13,ly,fresh?0xFFE7A6:0xD4E0E8);ly+=lh;}
            ly+=6;
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        if(factMax>0 && viewH>0) {
            int th=Math.min(viewH,Math.max(10,viewH*viewH/Math.max(1,total)));
            int tp=top+(viewH-th)*factScroll/factMax;
            drawRect(x+w-4,tp,x+w-2,tp+th,0xFF46C8BE);
        }
    }

    private void view(String id) {
        for(ClueWeb.Fact f:ClueWeb.FACTS)
            if(f.node.equals(id) && web.getCompoundTag("Facts").getBoolean(f.id)
                    && !web.getCompoundTag("ViewedFacts").getBoolean(f.id)) recent.add(f.id);
        if(ClueWeb.isNew(web,id)) {
            ClueWeb.markViewed(web,id);
            localViewedNodes.setBoolean(id,true);
            for(ClueWeb.Fact f:ClueWeb.FACTS)
                if(f.node.equals(id) && web.getCompoundTag("ViewedFacts").getBoolean(f.id))
                    localViewedFacts.setBoolean(f.id,true);
            ModeNetwork.CHANNEL.sendToServer(new ClueViewMessage(id));
        }
    }

    private ClueWeb.Node at(int mx,int my) {
        if(!inside(mx,my,x,y,mapW(),mapH())) return null;
        for(int i=ClueWeb.NODES.length-1;i>=0;i--) {
            ClueWeb.Node n=ClueWeb.NODES[i];
            if(known(n.id) && Math.abs(mx-sx(n))<=CW*zoom/2 && Math.abs(my-sy(n))<=CH*zoom/2) return n;
        }
        return null;
    }

    /** Change the map width around a node while keeping that node at the same screen position where possible. */
    private void select(String id) {
        ClueWeb.Node target=ClueWeb.node(id);
        double oldX=target==null?0:sx(target);
        int oldW=mapW();
        selected=id;
        recent.clear();factScroll=0;
        if(target!=null) {
            panX+=oldX-(x+mapW()/2.0+panX+target.x*zoom);
            double hw=CW*zoom/2.0;
            if(sx(target)>x+mapW()-hw-4) panX-=sx(target)-(x+mapW()-hw-4);
            if(sx(target)<x+hw+4) panX+=(x+hw+4)-sx(target);
            view(id);
        } else {
            panX+=(oldW-mapW())/2.0;
        }
    }
    private void close() {
        int old=mapW();
        selected=null;recent.clear();factScroll=0;
        panX+=(old-mapW())/2.0;
    }

    boolean click(Minecraft mc,int mx,int my,int button) {
        if(!inside(mx,my,x,y,w,h)) return false;
        if(button==1) {
            if(selected!=null) close();
            return true;
        }
        if(button!=0) return false;
        if(selected!=null && mx>=panelX()) {
            if(inside(mx,my,x+w-16,y,16,16)) close();
            return true;
        }
        int bw=centerW(mc.fontRenderer);
        if(inside(mx,my,x+mapW()-bw,y+mapH(),bw,FOOTER)) {
            center();return true;
        }
        if(inside(mx,my,x,y,mapW(),mapH())) {
            pressed=true;dragged=false;pressX=lastX=mx;pressY=lastY=my;
        }
        return true;
    }

    void drag(int mx,int my) {
        if(!pressed) return;
        if(!dragged && Math.hypot(mx-pressX,my-pressY)>=3) dragged=true;
        if(dragged) {
            panX+=mx-lastX;panY+=my-lastY;
            clampPan();
        }
        lastX=mx;lastY=my;
    }

    /** Returns true when a node was selected, for the tablet's click sound. */
    boolean release(int mx,int my,int button) {
        if(button!=0 || !pressed) return false;
        pressed=false;
        if(dragged) return false;
        ClueWeb.Node a=at(pressX,pressY),b=at(mx,my);
        if(a!=null && a==b) {select(a.id);return true;}
        if(a==null && selected!=null && inside(mx,my,x,y,mapW(),mapH())) close();
        return false;
    }

    void cancel() {pressed=false;dragged=false;}

    void wheel(int d,int mx,int my) {
        if(selected!=null && inside(mx,my,panelX(),y,x+w-panelX(),h)) {
            factScroll=Math.max(0,Math.min(factMax,factScroll+(d>0?-12:12)));
            return;
        }
        if(!inside(mx,my,x,y,mapW(),mapH())) return;
        float next=Math.max(.5f,Math.min(1.6f,zoom*(d>0?1.15f:1/1.15f)));
        double wx=(mx-(x+mapW()/2.0)-panX)/zoom;
        double wy=(my-(y+mapH()/2.0)-panY)/zoom;
        zoom=next;
        panX=mx-(x+mapW()/2.0)-wx*zoom;
        panY=my-(y+mapH()/2.0)-wy*zoom;
        clampPan();
    }

    private void clampPan() {
        double minX=Double.MAX_VALUE,minY=Double.MAX_VALUE,maxX=-Double.MAX_VALUE,maxY=-Double.MAX_VALUE;
        for(ClueWeb.Node n:ClueWeb.NODES) if(known(n.id)) {
            minX=Math.min(minX,sx(n));maxX=Math.max(maxX,sx(n));
            minY=Math.min(minY,sy(n));maxY=Math.max(maxY,sy(n));
        }
        if(minX==Double.MAX_VALUE)return;
        int margin=20;
        if(maxX<x+margin)panX+=x+margin-maxX;
        if(minX>x+mapW()-margin)panX-=minX-(x+mapW()-margin);
        if(maxY<y+margin)panY+=y+margin-maxY;
        if(minY>y+mapH()-margin)panY-=minY-(y+mapH()-margin);
    }
}
