package net.alan.gui.widget;

import net.alan.gui.util.GuiCompat;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import net.alan.gui.context.RenderContext;
import net.alan.gui.context.WidgetDimensionRegistry;
import net.alan.gui.data.DynamicListData;
import net.alan.gui.data.Action;
import net.alan.gui.data.widget.DynamicListStyleConfig;
import net.alan.gui.data.widget.LayoutProps;
import net.alan.gui.widget.WidgetFactory;
import net.alan.gui.render.ActionExecutor;
import net.alan.gui.render.screen.BackgroundRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class DynamicListWidget extends BaseWidget {
    private static final Logger LOGGER = LoggerFactory.getLogger(DynamicListWidget.class);
    private final Supplier<List<DynamicListData>> dataSource;
    private final ActionExecutor executor;
    private final int rowHeight;
    private final int gap;
    private final String backgroundColor;
    private final String backgroundTexture;
    private final JsonObject rowTemplate;
    private final DynamicListStyleConfig styleConfig;
    private final JsonObject editBtnTemplate;
    private final JsonObject joinBtnTemplate;
    private final JsonObject deleteBtnTemplate;
    private final JsonObject recreateBtnTemplate;
    private List<DynamicListData> rows;
    private double scrollAmount;
    private boolean scrolling;
    private double lastMouseY;
    private int hoveredRowIndex = -1;
    private int selectedIndex = -1;
    private final Map<String, Identifier> iconCache = new HashMap<>();

    private final Map<Integer, ButtonWidget> joinButtons = new HashMap<>();
    private final Map<Integer, ButtonWidget> deleteButtons = new HashMap<>();
    private final Map<Integer, ButtonWidget> editButtons = new HashMap<>();
    private final Map<Integer, ButtonWidget> recreateButtons = new HashMap<>();

    // Favorite-world stars drawn this frame: x, y and the world's id, for clicks
    private static final int STAR_SIZE = 10;
    private final List<Object[]> starHits = new ArrayList<>();

    private EditBox searchBox;
    private String filterText = "";
    private boolean searchEnabled = false;
    private int searchBoxX;
    private int searchBoxY;
    private int searchBoxW;
    private int searchBoxH;

    public DynamicListWidget(String id, LayoutProps layout, Map<String, String> variables,
                             Map<String, String> member, Supplier<List<DynamicListData>> dataSource,
                             ActionExecutor executor, int rowHeight, int gap,
                             String backgroundColor, String backgroundTexture,
                             JsonObject rowTemplate, DynamicListStyleConfig styleConfig,
                             JsonObject editBtnTemplate, JsonObject joinBtnTemplate,
                             JsonObject deleteBtnTemplate, JsonObject recreateBtnTemplate) {
        super(id, layout, variables, member);
        this.dataSource = dataSource;
        this.executor = executor;
        this.rowHeight = rowHeight;
        this.gap = gap;
        this.backgroundColor = backgroundColor;
        this.backgroundTexture = backgroundTexture;
        this.rowTemplate = rowTemplate;
        this.styleConfig = styleConfig;
        this.editBtnTemplate = editBtnTemplate;
        this.joinBtnTemplate = joinBtnTemplate;
        this.deleteBtnTemplate = deleteBtnTemplate;
        this.recreateBtnTemplate = recreateBtnTemplate;
        this.rows = new ArrayList<>();
        registerButtonTemplateDimensions();
        executor.addRefreshCallback(this::reload);
        reload();
    }

    /** Reloads the rows; the scroll position is kept (and clamped when drawn) so toggling a row doesn't jump to the top. */
    public void reload() {
        rows = dataSource.get();
        selectedIndex = -1;
        iconCache.clear();
        rebuildButtons();
    }

    /** Width reserved on the right of each row for its join/edit/delete/recreate buttons. */
    private int rowButtonsWidth() {
        int width = 0;
        for (JsonObject template : new JsonObject[]{joinBtnTemplate, editBtnTemplate, deleteBtnTemplate, recreateBtnTemplate}) {
            if (template != null) {
                width += 16 + 4;
                if (template.has("size") && template.get("size").isJsonObject()
                        && template.getAsJsonObject("size").has("width")) {
                    try {
                        width += template.getAsJsonObject("size").get("width").getAsInt() - 16;
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        return width > 0 ? width + 8 : 0;
    }

    /** Refreshes row data (e.g. server pings) without resetting scroll position or selection. */
    public void softReload() {
        rows = dataSource.get();
        if (selectedIndex >= rows.size()) {
            selectedIndex = -1;
        }
        rebuildButtons();
    }

    public void enableSearch(int x, int y, int w, int h, String hint, String initialValue,
                              int maxLength, boolean bordered, String textColor, String hintColor) {
        this.searchEnabled = true;
        this.searchBoxX = x;
        this.searchBoxY = y;
        this.searchBoxW = w;
        this.searchBoxH = h;
        Minecraft mc = Minecraft.getInstance();
        Component hintComponent = hint != null && !hint.isEmpty()
                ? Component.translatable(hint) : Component.empty();
        int textCol = BackgroundRenderer.parseColor(textColor);
        this.searchBox = new EditBox(mc.font, 0, 0, w, h, Component.empty());
        this.searchBox.setMaxLength(maxLength);
        this.searchBox.setBordered(bordered);
        this.searchBox.setHint(hintComponent);
        this.searchBox.setValue(initialValue != null ? initialValue : "");
        this.searchBox.setTextColor(textCol);
        this.searchBox.setResponder(text -> {
            this.filterText = text != null ? text.toLowerCase() : "";
            this.scrollAmount = 0;
            this.selectedIndex = -1;
        });
    }

    private int sourceIndex(DynamicListData row) {
        for (int k = 0; k < rows.size(); k++) {
            if (rows.get(k) == row) return k;
        }
        return -1;
    }

    private List<DynamicListData> getVisibleRows() {
        if (filterText.isEmpty()) return rows;
        return rows.stream()
                .filter(r -> r.getName().toLowerCase().contains(filterText)
                        || (r.getDescription() != null && r.getDescription().toLowerCase().contains(filterText))
                        || (r.getMotd() != null && r.getMotd().toLowerCase().contains(filterText)))
                .collect(Collectors.toList());
    }

    private void rebuildButtons() {
        joinButtons.clear();
        deleteButtons.clear();
        editButtons.clear();
        recreateButtons.clear();
        for (int i = 0; i < rows.size(); i++) {
            DynamicListData data = rows.get(i);
            if (joinBtnTemplate != null && data.isJoinable() && !data.isLocked()) {
                ButtonWidget btn = createButtonForRow(joinBtnTemplate, data, i, "join");
                if (btn != null) joinButtons.put(i, btn);
            }
            if (deleteBtnTemplate != null && data.canDelete()) {
                ButtonWidget btn = createButtonForRow(deleteBtnTemplate, data, i, "delete");
                if (btn != null) deleteButtons.put(i, btn);
            }
            if (editBtnTemplate != null && data.canEdit()) {
                ButtonWidget btn = createButtonForRow(editBtnTemplate, data, i, "edit");
                if (btn != null) editButtons.put(i, btn);
            }
            if (recreateBtnTemplate != null && data.canRecreate()) {
                ButtonWidget btn = createButtonForRow(recreateBtnTemplate, data, i, "recreate");
                if (btn != null) recreateButtons.put(i, btn);
            }
        }
    }

    private ButtonWidget createButtonForRow(JsonObject template, DynamicListData data, int rowIndex,
                                            String btnType) {
        try {
            com.google.gson.Gson gson = new com.google.gson.Gson();

            JsonObject btnJson = template.deepCopy();

            btnJson.addProperty("id", id + "_" + btnType + "_" + rowIndex);

            Action templateAction = template.has("action")
                    ? gson.fromJson(template.get("action"), Action.class)
                    : new Action();
            Action rowAction = buildAction(templateAction, data, btnType);
            btnJson.add("action", gson.toJsonTree(rowAction).getAsJsonObject());

            Widget widget = WidgetFactory.create(btnJson, null, executor);
            if (widget instanceof ButtonWidget btn) {
                return btn;
            }
            LOGGER.warn("Created widget is not a ButtonWidget: {}",
                    widget != null ? widget.getClass().getName() : "null");
            return null;
        } catch (Exception e) {
            LOGGER.warn("Failed to create {} button for row {}: {}", btnType, rowIndex, e.getMessage());
            return null;
        }
    }

    private void registerButtonTemplateDimensions() {
        registerTemplateDim("join_button", joinBtnTemplate, 16, 16);
        registerTemplateDim("delete_button", deleteBtnTemplate, 16, 16);
        registerTemplateDim("edit_button", editBtnTemplate, 16, 16);
        registerTemplateDim("recreate_button", recreateBtnTemplate, 16, 16);
    }

    private void registerTemplateDim(String name, JsonObject template, int defaultW, int defaultH) {
        if (template == null) return;
        int w = defaultW;
        int h = defaultH;
        if (template.has("size") && template.get("size").isJsonObject()) {
            JsonObject sizeObj = template.get("size").getAsJsonObject();
            if (sizeObj.has("width")) {
                try { w = sizeObj.get("width").getAsInt(); } catch (Exception ignored) {}
            }
            if (sizeObj.has("height")) {
                try { h = sizeObj.get("height").getAsInt(); } catch (Exception ignored) {}
            }
        }
        WidgetDimensionRegistry.registerTemplate(name, new WidgetDimension(0, 0, w, h));
    }

    private Action buildAction(Action templateAction, DynamicListData data, String btnType) {
        Action action = new Action();
        action.setTarget(data.getId());

        switch (btnType) {
            case "join":
                action.setType(data.getActionType());
                break;
            case "delete":
                action.setType("delete_" + data.getActionType().replace("join_", ""));
                action.setContent(data.getName());
                break;
            case "edit":
                action.setType("edit_" + data.getActionType().replace("join_", ""));
                break;
            case "recreate":
                action.setType("recreate_" + data.getActionType().replace("join_", ""));
                break;
            default:
                action.setType(templateAction.getType());
                break;
        }

        action.setScreenId(templateAction.getScreenId());
        action.setUrl(templateAction.getUrl());
        action.setVarName(templateAction.getVarName());
        action.setVarValue(templateAction.getVarValue());
        action.setBoxId(templateAction.getBoxId());
        action.setTargetId(templateAction.getTargetId());
        action.setConfirmWith(templateAction.getConfirmWith());
        return action;
    }

    private int getTotalContentHeight() {
        List<DynamicListData> visible = getVisibleRows();
        if (visible.isEmpty()) return 0;
        int dividerH = (styleConfig != null && styleConfig.divider() != null)
                ? styleConfig.divider().height : 0;
        return visible.size() * rowHeight + (visible.size() - 1) * (gap + dividerH);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                       RenderContext context, int mouseX, int mouseY, float delta) {
        if (!layout.visible()) return;

        RenderContext mergedCtx = mergeContext(context);
        WidgetDimension dim = computeLayout(mergedCtx, width, height);
        Map<String, Integer> vars = buildNumericVars(mergedCtx, width, height, dim.w, dim.h);
        if (!checkCondition(vars)) {
            // A hidden list (e.g. on another tab) must not keep receiving typed text
            if (searchBox != null) searchBox.setFocused(false);
            return;
        }
        int listX = x + dim.x;
        int listY = y + dim.y;

        if (backgroundColor != null) {
            try {
                int color = (int) Long.parseLong(backgroundColor.replace("0x", ""), 16);
                graphics.fill(listX, listY, listX + dim.w, listY + dim.h, color);
            } catch (NumberFormatException ignored) {}
        }

        if (backgroundTexture != null) {
            Identifier tex = Identifier.tryParse(backgroundTexture);
            if (tex != null) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, tex, listX, listY, dim.w, dim.h);
            }
        }

        int searchOffset = 0;
        if (searchEnabled && searchBox != null) {
            int searchGap = styleConfig != null ? styleConfig.searchGap() : 4;
            searchOffset = searchBoxH + searchGap;
            int effectiveW = searchBoxW > 0 ? searchBoxW : Math.max(1, dim.w - searchBoxX * 2);
            searchBox.setRectangle(effectiveW, Math.max(1, searchBoxH),
                    listX + searchBoxX, listY + searchBoxY);
            searchBox.extractRenderState(graphics, mouseX, mouseY, delta);
        }

        int listContentY = listY + searchOffset;
        int listContentH = dim.h - searchOffset;

        List<DynamicListData> visibleRows = getVisibleRows();
        int totalH = getTotalContentHeight();
        double maxScroll = Math.max(0, totalH - listContentH);
        scrollAmount = Math.max(0, Math.min(scrollAmount, maxScroll));

        graphics.enableScissor(listX, listContentY, listX + dim.w, listContentY + listContentH);

        Minecraft mc = Minecraft.getInstance();
        int currentY = listContentY - (int) scrollAmount;
        hoveredRowIndex = -1;
        starHits.clear();
        var favorites = net.alan.gui.hud.module.FavoriteWorldsModule.active();

        DynamicListStyleConfig.RowStyleConfig rowStyle = styleConfig != null
                ? styleConfig.rowStyle() : null;
        DynamicListStyleConfig.DividerConfig dividerCfg = styleConfig != null
                ? styleConfig.divider() : null;
        int dividerH = dividerCfg != null ? dividerCfg.height : 0;
        int dividerColor = dividerCfg != null ? parseColor(dividerCfg.color) : 0;

        for (int i = 0; i < visibleRows.size(); i++) {
            // Row buttons are stored by position in the unfiltered list
            int src = sourceIndex(visibleRows.get(i));
            int rowTop = currentY;
            int rowBottom = currentY + rowHeight;

            if (rowBottom > listContentY && rowTop < listContentY + listContentH) {
                DynamicListData data = visibleRows.get(i);

                boolean mouseOnRow = mouseX >= listX && mouseX <= listX + dim.w
                        && mouseY >= rowTop && mouseY <= rowBottom;
                if (mouseOnRow) hoveredRowIndex = i;

                int rowBgColor;
                if (mouseOnRow && rowStyle != null && rowStyle.hover_background_color != null) {
                    rowBgColor = parseColor(rowStyle.hover_background_color);
                } else if (i == selectedIndex && rowStyle != null
                        && rowStyle.selected_background_color != null) {
                    rowBgColor = parseColor(rowStyle.selected_background_color);
                } else if (rowStyle != null) {
                    rowBgColor = (i % 2 == 0)
                            ? parseColor(rowStyle.background_color)
                            : parseColor(rowStyle.background_color_alt);
                } else {
                    rowBgColor = (i % 2 == 0) ? 0x10000000 : 0x00000000;
                }
                if (rowBgColor != 0) {
                    graphics.fill(listX, rowTop, listX + dim.w, rowBottom, rowBgColor);
                }

                if (rowStyle != null && rowStyle.background_texture != null) {
                    Identifier tex = Identifier.tryParse(rowStyle.background_texture);
                    if (tex != null) {
                        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, tex, listX, rowTop, dim.w, rowHeight);
                    }
                }

                if (dividerH > 0 && dividerColor != 0 && i < visibleRows.size() - 1) {
                    graphics.fill(listX, rowBottom, listX + dim.w, rowBottom + dividerH, dividerColor);
                }

                // Rows without an icon in their template (e.g. game rules) draw no placeholder
                if (rowTemplate != null && rowTemplate.has("icon")) {
                    int iconX = getJsonInt(rowTemplate, "icon", "x", 4);
                    int iconY = getJsonInt(rowTemplate, "icon", "y", 4);
                    int iconW = getJsonInt(rowTemplate, "icon", "w", 32);
                    int iconH = getJsonInt(rowTemplate, "icon", "h", 32);
                    String iconPlaceholder = getJsonString(rowTemplate, "icon", "placeholder_color", "0xFF555555");

                    Identifier iconTex = getIconTexture(data.getIconPath());
                    if (iconTex != null) {
                        graphics.blit(RenderPipelines.GUI_TEXTURED, iconTex, listX + iconX, rowTop + iconY,
                                0, 0, iconW, iconH, iconW, iconH);
                    } else {
                        int pc = parseColor(iconPlaceholder);
                        graphics.fill(listX + iconX, rowTop + iconY,
                                listX + iconX + iconW, rowTop + iconY + iconH, pc);
                    }
                }

                int nameX = getJsonInt(rowTemplate, "name", "x", 40);
                int nameY = getJsonInt(rowTemplate, "name", "y", 4);
                String nameColorStr = getJsonString(rowTemplate, "name", "color", null);
                int nameColor;
                if (nameColorStr != null) {
                    nameColor = parseColor(nameColorStr);
                } else if (rowStyle != null) {
                    nameColor = (i % 2 == 0)
                            ? parseColor(rowStyle.text_color)
                            : parseColor(rowStyle.text_color_alt);
                } else {
                    nameColor = 0xFFFFFFFF;
                }
                // Keep text clear of the row buttons and of a description drawn on the same line
                int textRight = listX + dim.w - rowButtonsWidth() - 6;
                int nameRight = textRight;
                int descXForName = getJsonInt(rowTemplate, "description", "x", 40);
                int descYForName = getJsonInt(rowTemplate, "description", "y", 20);
                if (data.getDescription() != null && Math.abs(descYForName - nameY) < mc.font.lineHeight
                        && descXForName > nameX) {
                    nameRight = Math.min(nameRight, listX + descXForName - 6);
                }
                boolean star = favorites != null && "join_world".equals(data.getActionType());
                if (star) nameRight -= STAR_SIZE + 4;
                String shownName = GuiCompat.ellipsize(mc.font, data.getName(), nameRight - (listX + nameX));
                GuiCompat.drawString(graphics, mc.font, shownName, listX + nameX, rowTop + nameY, nameColor);
                if (star) {
                    // Favorite star right after the world name: gold when starred, faint until hovered otherwise
                    int sx = listX + nameX + mc.font.width(shownName) + 4;
                    int sy = rowTop + nameY - 1;
                    boolean fav = favorites.isFavorite(data.getId());
                    boolean starHover = mouseX >= sx && mouseX < sx + STAR_SIZE && mouseY >= sy && mouseY < sy + STAR_SIZE
                            && mouseY >= listContentY && mouseY < listContentY + listContentH;
                    int starColor = fav ? (starHover ? 0xFFFFE27A : 0xFFFFC83D) : (starHover ? 0xFFE0E4EA : 0xFF4A515E);
                    GuiCompat.drawString(graphics, mc.font, fav ? "\u2605" : "\u2606", sx + 1, sy + 1, starColor);
                    starHits.add(new Object[]{sx, sy, data.getId()});
                    if (starHover) {
                        graphics.setTooltipForNextFrame(mc.font, net.minecraft.network.chat.Component.translatable(
                                fav ? "sirius_ui.favorite_worlds.remove" : "sirius_ui.favorite_worlds.add"), mouseX, mouseY);
                    }
                }

                if (data.getDescription() != null) {
                    int descX = getJsonInt(rowTemplate, "description", "x", 40);
                    int descY = getJsonInt(rowTemplate, "description", "y", 20);
                    String descColorStr = getJsonString(rowTemplate, "description", "color", null);
                    int descColor;
                    if (descColorStr != null) {
                        descColor = parseColor(descColorStr);
                    } else if (rowStyle != null) {
                        descColor = (i % 2 == 0)
                                ? parseColor(rowStyle.text_color_alt)
                                : parseColor(rowStyle.text_color);
                    } else {
                        descColor = 0xFFAAAAAA;
                    }
                    GuiCompat.drawString(graphics, mc.font,
                            GuiCompat.ellipsize(mc.font, data.getDescription(), textRight - (listX + descX)),
                            listX + descX, rowTop + descY, descColor);
                }

                ButtonWidget joinBtn = joinButtons.get(src);
                if (joinBtn != null) {
                    joinBtn.render(graphics, listX, rowTop, dim.w, rowHeight,
                            mergedCtx, mouseX, mouseY, delta);
                }
                ButtonWidget deleteBtn = deleteButtons.get(src);
                if (deleteBtn != null) {
                    deleteBtn.render(graphics, listX, rowTop, dim.w, rowHeight,
                            mergedCtx, mouseX, mouseY, delta);
                }
                ButtonWidget editBtn = editButtons.get(src);
                if (editBtn != null) {
                    editBtn.render(graphics, listX, rowTop, dim.w, rowHeight,
                            mergedCtx, mouseX, mouseY, delta);
                }
            }
            currentY += rowHeight + gap + dividerH;
        }

        graphics.disableScissor();

        if (maxScroll > 0) {
            DynamicListStyleConfig.ScrollbarConfig sb = styleConfig != null
                    ? styleConfig.scrollbar() : null;
            int sbW = sb != null ? sb.width : 4;
            int sbX = listX + dim.w - sbW;
            int sbTrackColor = sb != null ? parseColor(sb.track_color) : 0x33000000;
            int sbThumbColor = sb != null ? parseColor(sb.thumb_color) : 0xAAFFFFFF;
            int sbMinH = styleConfig != null ? styleConfig.scrollbarMinHeight() : 16;
            int sbPad = styleConfig != null ? styleConfig.scrollbarPadding() : 8;
            int barH = (int) (listContentH * listContentH / (double)(listContentH + maxScroll));
            barH = Math.max(sbMinH, Math.min(barH, listContentH - sbPad));
            int barY = listContentY + (int) (scrollAmount * (listContentH - barH) / maxScroll);
            graphics.fill(sbX, listContentY, sbX + sbW, listContentY + listContentH, sbTrackColor);
            graphics.fill(sbX, barY, sbX + sbW, barY + barH, sbThumbColor);
        }
    }

    private static int parseColor(String colorStr) {
        try {
            return (int) Long.parseLong(colorStr.replace("0x", ""), 16);
        } catch (NumberFormatException e) {
            return 0xFFFFFFFF;
        }
    }

    private Identifier getIconTexture(String iconPath) {
        if (iconPath == null || iconPath.isEmpty()) {
            return null;
        }
        return iconCache.computeIfAbsent(iconPath, path -> {
            try {
                java.nio.file.Path iconFile = java.nio.file.Path.of(path);
                if (!java.nio.file.Files.exists(iconFile)) {
                    return null;
                }
                NativeImage iconImage = NativeImage.read(
                        java.nio.file.Files.newInputStream(iconFile));
                TextureManager textureManager = Minecraft.getInstance().getTextureManager();
                String hash = Integer.toHexString(path.hashCode());
                Identifier loc = Identifier.withDefaultNamespace(
                        "dynamic_list_icon/" + hash);
                textureManager.register(loc, new DynamicTexture(loc::toString, iconImage));
                return loc;
            } catch (Exception e) {
                return null;
            }
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button,
                                RenderContext context, int x, int y, int width, int height) {
        if (!layout.visible() || !layout.enabled()) return false;
        RenderContext mergedCtx = mergeContext(context);
        WidgetDimension dim = computeLayout(mergedCtx, width, height);
        Map<String, Integer> vars = buildNumericVars(mergedCtx, width, height, dim.w, dim.h);
        if (!checkCondition(vars)) return false;
        int screenX = x + dim.x;
        int screenY = y + dim.y;

        if (searchEnabled && searchBox != null) {
            int effectiveW = searchBoxW > 0 ? searchBoxW : Math.max(1, dim.w - searchBoxX * 2);
            if (mouseX >= screenX + searchBoxX && mouseX <= screenX + searchBoxX + effectiveW
                    && mouseY >= screenY + searchBoxY && mouseY <= screenY + searchBoxY + searchBoxH) {
                searchBox.setFocused(true);
                return true;
            }
        }

        int searchOffset = searchEnabled ? searchBoxH + 4 : 0;
        int listContentY = screenY + searchOffset;

        if (mouseX < screenX || mouseX > screenX + dim.w
                || mouseY < listContentY || mouseY > screenY + dim.h) {
            selectedIndex = -1;
            return false;
        }

        // Favorite stars, as drawn in the last frame
        if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
            var favorites = net.alan.gui.hud.module.FavoriteWorldsModule.active();
            for (Object[] hit : starHits) {
                int sx = (int) hit[0], sy = (int) hit[1];
                if (favorites != null && mouseX >= sx && mouseX < sx + STAR_SIZE && mouseY >= sy && mouseY < sy + STAR_SIZE
                        && mouseY >= listContentY) {
                    favorites.toggle((String) hit[2]);
                    net.alan.gui.hud.screen.ClientSettingsScreen.click();
                    reload();
                    return true;
                }
            }
        }

        List<DynamicListData> visibleRows = getVisibleRows();
        int currentY = listContentY - (int) scrollAmount;
        int dividerH = (styleConfig != null && styleConfig.divider() != null)
                ? styleConfig.divider().height : 0;

        for (int i = 0; i < visibleRows.size(); i++) {
            // Row buttons are stored by position in the unfiltered list
            int src = sourceIndex(visibleRows.get(i));
            int rowTop = currentY;
            int rowBottom = currentY + rowHeight;

            if (rowBottom > listContentY && rowTop < screenY + dim.h) {
                ButtonWidget joinBtn = joinButtons.get(src);
                if (joinBtn != null && joinBtn.mouseClicked(mouseX, mouseY, button,
                        mergedCtx, screenX, rowTop, dim.w, rowHeight)) {
                    return true;
                }
                ButtonWidget deleteBtn = deleteButtons.get(src);
                if (deleteBtn != null && deleteBtn.mouseClicked(mouseX, mouseY, button,
                        mergedCtx, screenX, rowTop, dim.w, rowHeight)) {
                    return true;
                }
                ButtonWidget editBtn = editButtons.get(src);
                if (editBtn != null && editBtn.mouseClicked(mouseX, mouseY, button,
                        mergedCtx, screenX, rowTop, dim.w, rowHeight)) {
                    return true;
                }
                ButtonWidget recreateBtn = recreateButtons.get(src);
                if (recreateBtn != null && recreateBtn.mouseClicked(mouseX, mouseY, button,
                        mergedCtx, screenX, rowTop, dim.w, rowHeight)) {
                    return true;
                }

                if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && mouseX >= screenX && mouseX <= screenX + dim.w
                        && mouseY >= rowTop && mouseY <= rowBottom) {
                    selectedIndex = i;
                }
            }
            currentY += rowHeight + gap + dividerH;
        }

        if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
            scrolling = true;
            lastMouseY = mouseY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button,
                                 RenderContext context, int x, int y, int width, int height) {
        scrolling = false;
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY,
                                 RenderContext context, int x, int y, int width, int height) {
        if (!layout.visible()) return false;
        int scrollSpeed = styleConfig != null ? styleConfig.scrollSpeed() : 36;
        scrollAmount -= scrollY * scrollSpeed;
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button,
                                double dragX, double dragY,
                                RenderContext context, int x, int y, int width, int height) {
        if (scrolling) {
            scrollAmount -= (mouseY - lastMouseY);
            lastMouseY = mouseY;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers,
                              RenderContext context, int x, int y, int width, int height) {
        if (!layout.visible() || !layout.enabled()) return false;
        if (searchEnabled && searchBox != null && searchBox.isFocused()) {
            return GuiCompat.keyPressed(searchBox, keyCode, scanCode, modifiers);
        }
        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers,
                             RenderContext context, int x, int y, int width, int height) {
        if (!layout.visible() || !layout.enabled()) return false;
        if (searchEnabled && searchBox != null && searchBox.isFocused()) {
            return GuiCompat.charTyped(searchBox, codePoint, modifiers);
        }
        return false;
    }

    @Override
    public void setFocused(boolean focused) {
        if (!focused && searchBox != null) {
            searchBox.setFocused(false);
        }
    }

    private static int getJsonInt(JsonObject parent, String key, String subKey, int defaultValue) {
        if (parent == null || !parent.has(key)) return defaultValue;
        JsonObject obj = parent.getAsJsonObject(key);
        if (obj == null || !obj.has(subKey)) return defaultValue;
        return obj.get(subKey).getAsInt();
    }

    private static String getJsonString(JsonObject parent, String key, String subKey,
                                        String defaultValue) {
        if (parent == null || !parent.has(key)) return defaultValue;
        JsonObject obj = parent.getAsJsonObject(key);
        if (obj == null || !obj.has(subKey)) return defaultValue;
        return obj.get(subKey).getAsString();
    }

    private static boolean getJsonBool(JsonObject parent, String key, String subKey,
                                       boolean defaultValue) {
        if (parent == null || !parent.has(key)) return defaultValue;
        JsonObject obj = parent.getAsJsonObject(key);
        if (obj == null || !obj.has(subKey)) return defaultValue;
        return obj.get(subKey).getAsBoolean();
    }
}