package com.tantalus.marsmodterra.client;
import com.tantalus.marsmodterra.matter.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
public final class ResearchScreen extends AbstractContainerScreen<ResearchMenu> {
    public ResearchScreen(ResearchMenu menu,Inventory inv,Component title) {
        super(menu,inv,title); imageWidth=230; imageHeight=240; inventoryLabelY=145;
    }
    @Override protected void init() {
        super.init();
        button("<",8,45,20,0); button(">",202,45,20,1);
        button("Start",8,75,48,2); button("Seal / vent",62,75,94,3); button("Abort",162,75,60,4);
    }
    private void button(String label,int x,int y,int width,int action) {
        addRenderableWidget(Button.builder(Component.literal(label),b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,action))
            .bounds(leftPos+x,topPos+y,width,18).build());
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY) {
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xFF182632);
        g.fill(leftPos+5,topPos+5,leftPos+225,topPos+28,0xFF304757);
        for(var slot:menu.slots) g.fill(leftPos+slot.x-1,topPos+slot.y-1,leftPos+slot.x+17,topPos+slot.y+17,0xFF71818A);
    }
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY) {
        var p=menu.program();
        g.drawString(font,Component.literal("Research Fabricator"),8,8,0xFFF0CD80,false);
        g.drawString(font,font.plainSubstrByWidth(p.label(),215),8,32,0xFFFFFFFF,false);
        g.drawString(font,p.fe()+" FE | "+(p.beam()?"Beam core":"Refining"),33,49,0xFFE0E9EE,false);
        g.drawString(font,menu.energy()+" FE | "+(menu.sealed()?"SEALED":"UNSEALED")+" | "+menu.progress()+"/"+p.ticks(),8,65,0xFFA5E7D0,false);
        g.drawString(font,"Feeds",18,91,0xFFE0E9EE,false);
        g.drawString(font,"Core",188,91,0xFFE0E9EE,false);
        g.drawString(font,"Output",136,109,0xFFE0E9EE,false);
        g.drawString(font,"Return",185,139,0xFFE0E9EE,false);
        g.drawString(font,"Inventory",32,146,0xFFE0E9EE,false);
        if(mouseX>=leftPos+8 && mouseX<leftPos+222 && mouseY>=topPos+29 && mouseY<topPos+74) {
            var lines=new java.util.ArrayList<Component>(); lines.add(Component.literal(p.inputs()));
            lines.add(Component.literal(p.notes())); if(p.direct()) lines.add(Component.literal("Attach and prepare the matching receiver before completion."));
            g.renderComponentTooltip(font,lines,mouseX-leftPos,mouseY-topPos);
        }
    }
    @Override public void render(GuiGraphics g,int x,int y,float partial) { renderBackground(g); super.render(g,x,y,partial); renderTooltip(g,x,y); }
    @Mod.EventBusSubscriber(modid="marsmodterra",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void setup(FMLClientSetupEvent event) { event.enqueueWork(()->MenuScreens.register(ResearchContent.MENU.get(),ResearchScreen::new)); }
    }
}
