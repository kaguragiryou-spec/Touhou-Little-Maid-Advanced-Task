package com.github.kaguriyou.arestock.client;

import com.github.kaguriyou.arestock.data.RestockTargets;
import com.github.kaguriyou.arestock.data.RestockTaskData;
import com.github.kaguriyou.arestock.inventory.ARestockConfigContainer;
import com.github.kaguriyou.arestock.network.SetRestockTargetsPayload;
import com.github.tartaricacid.touhoulittlemaid.client.gui.entity.maid.task.MaidTaskConfigGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ARestockConfigScreen extends MaidTaskConfigGui<ARestockConfigContainer> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            "touhou_little_maid", "textures/gui/default_task_config.png"
    );
    private final List<ResourceLocation> targets = new ArrayList<>();
    private EditBox input;
    private int page;

    public ARestockConfigScreen(ARestockConfigContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        RestockTargets saved = Objects.requireNonNullElse(
                this.getMaid().getData(RestockTaskData.TARGETS), RestockTargets.empty()
        );
        this.targets.addAll(saved.items());
    }

    @Override
    protected void initAdditionWidgets() {
        int x = this.leftPos + 88;
        int y = this.topPos + 36;
        this.input = new EditBox(this.font, x, y, 150, 16, Component.translatable("gui.arestock.item_id"));
        this.input.setMaxLength(256);
        this.addWidget(this.input);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.arestock.add"), button -> addTarget())
                .pos(x + 154, y - 1).size(42, 18).build());

        this.page = Math.max(0, Math.min(this.page, (this.targets.size() - 1) / 7));
        this.addRenderableWidget(Button.builder(Component.literal("‹"), button -> changePage(-1))
                .pos(x + 152, y + 23).size(18, 14).build());
        this.addRenderableWidget(Button.builder(Component.literal("›"), button -> changePage(1))
                .pos(x + 174, y + 23).size(18, 14).build());
        int start = this.page * 7;
        int end = Math.min(this.targets.size(), start + 7);
        for (int index = start; index < end; index++) {
            ResourceLocation id = this.targets.get(index);
            int rowY = y + 27 + (index - start) * 15;
            this.addRenderableWidget(Button.builder(Component.literal("×"), button -> removeTarget(id))
                    .pos(x + 177, rowY - 1).size(18, 14).build());
        }
    }

    private void addTarget() {
        String raw = this.input.getValue().trim();
        if (raw.isEmpty()) return;
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id) || this.targets.contains(id) || this.targets.size() >= 32) {
            return;
        }
        this.targets.add(id);
        this.page = (this.targets.size() - 1) / 7;
        this.init();
    }

    private void removeTarget(ResourceLocation id) {
        this.targets.remove(id);
        this.page = Math.max(0, Math.min(this.page, (this.targets.size() - 1) / 7));
        this.init();
    }

    private void changePage(int direction) {
        int maxPage = Math.max(0, (this.targets.size() - 1) / 7);
        this.page = Math.max(0, Math.min(maxPage, this.page + direction));
        this.init();
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        String value = this.input == null ? "" : this.input.getValue();
        super.resize(minecraft, width, height);
        if (this.input != null) this.input.setValue(value);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTicks, mouseX, mouseY);
        graphics.blit(BACKGROUND, this.leftPos + 80, this.topPos + 28, 0, 0, this.imageWidth, 137);
    }

    @Override
    protected void renderAddition(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.input.render(graphics, mouseX, mouseY, partialTicks);
        graphics.drawString(this.font, Component.translatable("gui.arestock.targets"), this.leftPos + 88, this.topPos + 62, 0x404040, false);
        int start = this.page * 7;
        int end = Math.min(this.targets.size(), start + 7);
        for (int index = start; index < end; index++) {
            ResourceLocation id = this.targets.get(index);
            String label = BuiltInRegistries.ITEM.containsKey(id)
                    ? BuiltInRegistries.ITEM.get(id).getDescription().getString()
                    : id.toString();
            graphics.drawString(this.font, label, this.leftPos + 90, this.topPos + 75 + (index - start) * 15, 0x404040, false);
        }
        graphics.drawString(this.font, (this.page + 1) + "/" + Math.max(1, (this.targets.size() + 6) / 7),
                this.leftPos + 244, this.topPos + 59, 0x606060, false);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && this.getMinecraft().player != null) {
            this.getMinecraft().player.closeContainer();
        }
        return this.input.keyPressed(keyCode, scanCode, modifiers) || this.input.canConsumeInput()
                || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        PacketDistributor.sendToServer(new SetRestockTargetsPayload(this.getMaid().getId(), this.targets));
        super.onClose();
    }
}
