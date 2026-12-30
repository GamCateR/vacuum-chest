package com.vacuumchest.client.screen;

import com.vacuumchest.network.RequestFilterSyncPayload;
import com.vacuumchest.network.UpdateFilterPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class BlockExclusionScreen extends Screen {
    private final Screen parent;
    private final BlockPos pos;
    private final Set<ResourceLocation> excluded = new HashSet<>();
    private EditBox search;
    private int page;
    private List<Block> results = List.of();
    private final List<AbstractWidget> resultWidgets = new ArrayList<>();

    public BlockExclusionScreen(Screen parent, BlockPos pos) {
        super(Component.translatable("screen.vacuumchest.filter_title"));
        this.parent = parent;
        this.pos = pos;
    }

    @Override protected void init() {
        search = new EditBox(font, width / 2 - 140, 38, 280, 20, Component.translatable("screen.vacuumchest.search"));
        search.setHint(Component.translatable("screen.vacuumchest.search_hint"));
        search.setResponder(value -> { page = 0; rebuildResults(); });
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> Minecraft.getInstance().setScreen(parent))
                .bounds(width / 2 - 140, height - 30, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("<"), b -> { page = Math.max(0, page - 1); rebuildResults(); })
                .bounds(width / 2 - 62, height - 30, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> {
                    int maxPage = Math.max(0, (results.size() - 1) / 8);
                    page = Math.min(maxPage, page + 1);
                    rebuildResults();
                })
                .bounds(width / 2 + 38, height - 30, 24, 20).build());
        rebuildResults();
        ClientPlayNetworking.send(new RequestFilterSyncPayload(pos));
    }

    public void applyServerSelection(List<ResourceLocation> ids) {
        excluded.clear(); excluded.addAll(ids); rebuildResults();
    }

    private void rebuildResults() {
        if (search == null) return;
        String query = search.getValue().toLowerCase(Locale.ROOT).trim();
        results = BuiltInRegistries.BLOCK.stream()
                .filter(block -> {
                    ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                    String translated = block.getName().getString().toLowerCase(Locale.ROOT);
                    String key = id.toString().toLowerCase(Locale.ROOT);
                    return query.isEmpty() || translated.contains(query) || key.contains(query);
                })
                .sorted(Comparator.comparing(block -> block.getName().getString(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        clearResultButtons();
        int start = page * 8;
        for (int i = 0; i < 8 && start + i < results.size(); i++) {
            Block block = results.get(start + i);
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            int y = 68 + i * 27;
            AbstractWidget widget = Button.builder(Component.literal((excluded.contains(id) ? "[x] " : "[ ] ") + block.getName().getString()), b -> {
                boolean next = !excluded.contains(id);
                if (next && excluded.size() >= 10) return;
                if (next) excluded.add(id); else excluded.remove(id);
                ClientPlayNetworking.send(new UpdateFilterPayload(pos, id, next));
                rebuildResults();
            }).bounds(width / 2 - 140, y, 280, 23).build();
            resultWidgets.add(widget);
            addRenderableWidget(widget);
        }
    }

    private void clearResultButtons() {
        // Keep search and navigation controls; remove only the eight result buttons.
        for (AbstractWidget widget : resultWidgets) removeWidget(widget);
        resultWidgets.clear();
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        graphics.drawString(font, Component.translatable("screen.vacuumchest.selected", excluded.size(), 10), width / 2 - 140, 61, 0xFFFFFF);
        graphics.drawCenteredString(font,
                Component.literal((page + 1) + " / " + Math.max(1, (results.size() + 7) / 8)),
                width / 2, height - 24, 0xFFFFFF);
    }
}
