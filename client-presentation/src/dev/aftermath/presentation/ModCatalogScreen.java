package dev.aftermath.presentation;

import java.awt.Desktop;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModInfo;

/** Two-column mod browser with independent details, search, sorting and native config screens. */
final class ModCatalogScreen extends Screen {
    private static final ResourceLocation BG=new ResourceLocation("aftermath_factions","textures/gui/title_bg.png");
    private static final ResourceLocation LOGO=new ResourceLocation("aftermath_presentation","textures/gui/logo.png");
    private final Screen parent;
    private final List<IModInfo> all=new ArrayList<>(ModList.get().getMods());
    private final List<IModInfo> filtered=new ArrayList<>();
    private final List<Card> cards=new ArrayList<>();
    private EditBox search;
    private IModInfo selected;
    private Action configure,order;
    private int gridX,gridY,gridWidth,detailsX,detailsWidth,rows,firstRow,descriptionScroll;
    private boolean reverse;
    private String query="";

    ModCatalogScreen(Screen parent) { super(HalfLifeMenu.text("Моды сборки"));this.parent=parent; }
    private static Component label(String value) { return HalfLifeMenu.text(value); }
    @Override protected void m_7856_() {
        cards.clear();
        int margin=20;
        detailsWidth=Math.max(165,Math.min(252,f_96543_/3));
        detailsX=f_96543_-margin-detailsWidth;
        gridX=margin;gridY=100;gridWidth=detailsX-gridX-16;
        rows=Math.max(1,(f_96544_-gridY-54)/52);
        search=new EditBox(f_96547_,gridX,64,Math.max(85,gridWidth-91),22,label("Поиск модов"));
        search.m_94144_(query);
        search.m_94151_(value->{query=value;firstRow=0;filter();});
        m_142416_(search);
        order=new Action(gridX+gridWidth-83,64,83,22,"А → Я",button->{reverse=!reverse;order.m_93666_(label(reverse?"Я → А":"А → Я"));filter();});
        m_142416_(order);
        int cardWidth=(gridWidth-10)/2;
        for(int row=0;row<rows;row++) for(int column=0;column<2;column++) {
            Card card=new Card(gridX+column*(cardWidth+10),gridY+row*52,cardWidth,44);
            cards.add(card);m_142416_(card);
        }
        m_142416_(new Action(gridX,f_96544_-34,135,23,"Папка модов",button->openMods()));
        m_142416_(new Action(gridX+145,f_96544_-34,28,23,"↑",button->scrollRows(-1)));
        m_142416_(new Action(gridX+178,f_96544_-34,28,23,"↓",button->scrollRows(1)));
        configure=new Action(detailsX+12,f_96544_-69,detailsWidth-24,23,"Настройки мода",button->configure());
        m_142416_(configure);
        m_142416_(new Action(detailsX,f_96544_-34,detailsWidth,23,"Назад",button->m_7379_()));
        filter();
    }
    private void filter() {
        String needle=query.trim().toLowerCase(Locale.ROOT);
        filtered.clear();
        for(IModInfo info:all) if(needle.isEmpty() || info.getDisplayName().toLowerCase(Locale.ROOT).contains(needle) || info.getModId().toLowerCase(Locale.ROOT).contains(needle))filtered.add(info);
        Comparator<IModInfo> comparator=Comparator.comparing(IModInfo::getDisplayName,String.CASE_INSENSITIVE_ORDER);
        filtered.sort(reverse?comparator.reversed():comparator);
        if(selected==null && !filtered.isEmpty())selected=filtered.get(0);
        firstRow=Math.max(0,Math.min(firstRow,maxRow()));
        updateCards();
    }
    private int maxRow() { return Math.max(0,(filtered.size()+1)/2-rows); }
    private void updateCards() {
        for(int i=0;i<cards.size();i++) {
            int index=firstRow*2+i;
            Card card=cards.get(i);
            card.info=index<filtered.size()?filtered.get(index):null;
            card.f_93624_=card.info!=null;card.f_93623_=card.info!=null;
            card.m_93666_(label(card.info==null?"":card.info.getDisplayName()));
        }
        configure.f_93623_=selected!=null && ModList.get().getModContainerById(selected.getModId())
                .flatMap(container->container.getCustomExtension(ConfigScreenHandler.ConfigScreenFactory.class)).isPresent();
        configure.m_93666_(label(configure.f_93623_?"Настройки мода":"Нет экрана настроек"));
    }
    private void scrollRows(int amount) { firstRow=Math.max(0,Math.min(maxRow(),firstRow+amount));updateCards(); }
    private void choose(IModInfo info) { selected=info;descriptionScroll=0;updateCards(); }
    private void configure() {
        if(selected==null)return;
        ModList.get().getModContainerById(selected.getModId())
            .flatMap(container->container.getCustomExtension(ConfigScreenHandler.ConfigScreenFactory.class))
            .ifPresent(factory->{Screen screen=factory.screenFunction().apply(f_96541_,this);if(screen!=null)f_96541_.m_91152_(screen);});
    }
    private void openMods() {
        try { Desktop.getDesktop().open(FMLPaths.MODSDIR.get().toFile()); }
        catch(Exception failure) { org.slf4j.LoggerFactory.getLogger("ProjectAftermath/Mods").warn("Could not open mods folder",failure); }
    }
    @Override public void m_7379_() { f_96541_.m_91152_(parent); }
    @Override public void m_86600_() { search.m_94120_(); }
    @Override public boolean m_6050_(double mouseX,double mouseY,double delta) {
        if(mouseY>=gridY && mouseY<f_96544_-42) {
            if(mouseX>=detailsX)descriptionScroll=Math.max(0,descriptionScroll+(delta>0?-2:2));
            else scrollRows(delta>0?-1:1);
            return true;
        }
        return super.m_6050_(mouseX,mouseY,delta);
    }
    private void write(GuiGraphics graphics,String value,int x,int y,int color) { graphics.m_280614_(f_96547_,label(value),x,y,color,false); }
    private String fit(String value,int width) {
        if(f_96547_.m_92852_(label(value))<=width)return value;
        while(value.length()>1 && f_96547_.m_92852_(label(value+"…"))>width)value=value.substring(0,value.length()-1);
        return value+"…";
    }
    @Override public void m_88315_(GuiGraphics graphics,int mouseX,int mouseY,float tick) {
        graphics.m_280398_(BG,0,0,0,0f,0f,f_96543_,f_96544_,f_96543_,f_96544_);
        graphics.m_280509_(0,0,f_96543_,f_96544_,0xd00d1011);
        graphics.m_280398_(LOGO,gridX,18,0,0f,0f,27,27,27,27);
        graphics.m_280168_().m_85836_();graphics.m_280168_().m_85837_(gridX+38,20,0);graphics.m_280168_().m_85841_(1.5f,1.5f,1f);
        graphics.m_280614_(f_96547_,label("МОДЫ СБОРКИ"),0,0,0xffe8e3d9,false);graphics.m_280168_().m_85849_();
        write(graphics,"PROJECT AFTERMATH  //  "+all.size()+" компонентов",gridX+38,41,0xff99938a);
        write(graphics,"ПОИСК ПО НАЗВАНИЮ И ID",gridX,53,0xff99938a);
        if(filtered.isEmpty())write(graphics,"Ничего не найдено",gridX+12,gridY+20,0xff99938a);
        int totalRows=(filtered.size()+1)/2;
        if(totalRows>rows) {
            int trackHeight=rows*52-8;
            graphics.m_280509_(gridX+gridWidth+4,gridY,gridX+gridWidth+5,gridY+trackHeight,0xff402d20);
            int thumb=Math.max(18,trackHeight*rows/totalRows);
            int y=gridY+(trackHeight-thumb)*firstRow/Math.max(1,maxRow());
            graphics.m_280509_(gridX+gridWidth+3,y,gridX+gridWidth+6,y+thumb,0xffce7a2e);
        }
        write(graphics,filtered.isEmpty()?"0 модов":(firstRow*2+1)+"–"+Math.min(filtered.size(),firstRow*2+cards.size())+" из "+filtered.size(),gridX,f_96544_-49,0xff99938a);
        details(graphics);
        super.m_88315_(graphics,mouseX,mouseY,tick);
    }
    private void details(GuiGraphics graphics) {
        int x=detailsX,y=64,width=detailsWidth,bottom=f_96544_-42;
        frame(graphics,x,y,width,bottom-y,true);
        write(graphics,"ВЫБРАННЫЙ МОД",x+12,y+13,0xffce7a2e);
        if(selected==null){write(graphics,"Выберите карточку слева",x+12,y+36,0xff99938a);return;}
        int textY=y+34;
        List<FormattedCharSequence> title=f_96547_.m_92923_(label(selected.getDisplayName()),width-24);
        for(int i=0;i<Math.min(2,title.size());i++) {graphics.m_280649_(f_96547_,title.get(i),x+12,textY,0xffe8e3d9,false);textY+=13;}
        textY+=7;
        write(graphics,fit("Версия: "+selected.getVersion(),width-24),x+12,textY,0xffb8b1a6);textY+=16;
        write(graphics,fit(selected.getModId(),width-24),x+12,textY,0xff99938a);textY+=18;
        graphics.m_280509_(x+12,textY,x+width-12,textY+1,0xff69421f);textY+=13;
        String description=selected.getDescription();
        if(description==null || description.trim().isEmpty())description="Описание не указано автором мода.";
        List<FormattedCharSequence> lines=f_96547_.m_92923_(label(description.replace("\r","")),width-24);
        int visible=Math.max(1,(f_96544_-88-textY)/12);
        descriptionScroll=Math.min(descriptionScroll,Math.max(0,lines.size()-visible));
        for(int i=0;i<visible && i+descriptionScroll<lines.size();i++)graphics.m_280649_(f_96547_,lines.get(i+descriptionScroll),x+12,textY+i*12,0xffb8b1a6,false);
    }
    private static void frame(GuiGraphics graphics,int x,int y,int width,int height,boolean selected) {
        graphics.m_280509_(x,y,x+width,y+height,selected?0xe6161919:0xbe101313);
        graphics.m_280509_(x,y,x+2,y+height,selected?0xffce7a2e:0xa169421f);
        for(int step=0;step<24;step++) {
            int start=x+step*width/24,end=x+(step+1)*width/24;
            int alpha=(int)((selected?215:110)*Math.pow(1-step/23f,1.6));
            graphics.m_280509_(start,y,end,y+1,(alpha<<24)|0xce7a2e);
            graphics.m_280509_(start,y+height-1,end,y+height,(alpha<<24)|0xce7a2e);
        }
    }
    private final class Card extends Button {
        private IModInfo info;
        Card(int x,int y,int width,int height) {super(x,y,width,height,label(""),button->{},f_252438_);}
        @Override public void m_5691_() { if(info!=null)choose(info); }
        @Override public void m_87963_(GuiGraphics graphics,int mouseX,int mouseY,float tick) {
            if(info==null)return;
            int x=m_252754_(),y=m_252907_();
            boolean chosen=info==selected;
            frame(graphics,x,y,f_93618_,f_93619_,chosen||m_198029_());
            graphics.m_280509_(x+9,y+10,x+33,y+34,0xff35261b);
            String initials=info.getModId().substring(0,Math.min(2,info.getModId().length())).toUpperCase(Locale.ROOT);
            write(graphics,initials,x+13,y+17,0xffdf9c4b);
            write(graphics,fit(info.getDisplayName(),f_93618_-53),x+43,y+10,chosen?0xffe2a04a:0xffe8e3d9);
            write(graphics,fit(info.getVersion().toString(),f_93618_-53),x+43,y+26,0xff99938a);
        }
    }
    private static final class Action extends Button {
        Action(int x,int y,int width,int height,String name,OnPress action) {super(x,y,width,height,label(name),action,f_252438_);}
        @Override public void m_87963_(GuiGraphics graphics,int mouseX,int mouseY,float tick) {
            int x=m_252754_(),y=m_252907_();frame(graphics,x,y,f_93618_,f_93619_,f_93623_&&m_198029_());
            graphics.m_280614_(Minecraft.m_91087_().f_91062_,m_6035_(),x+9,y+8,!f_93623_?0xff66635c:m_198029_()?0xffe2a04a:0xffe8e3d9,false);
        }
    }
}
