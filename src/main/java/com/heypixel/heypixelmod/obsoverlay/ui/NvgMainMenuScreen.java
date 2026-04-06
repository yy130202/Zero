package com.heypixel.heypixelmod.obsoverlay.ui;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.utils.MenuMusicPlayer;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.context.SkiaContext;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.font.Fonts;
import io.github.humbleui.skija.Font;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.network.chat.Component;
import net.quepierts.endfieldpanorama.forge.EndfieldPanoramaRenderer;
import org.lwjgl.glfw.GLFW;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Skia 主菜单 - 带动画过渡和子菜单支持
 */
public class NvgMainMenuScreen extends Screen {

    private static final Minecraft mc = Minecraft.getInstance();

    // 面板状态
    private enum MenuState {
        MAIN,           // 主菜单
        MULTIPLAYER,    // 多人游戏
        SETTINGS        // 设置
    }

    // 颜色主题
    private static final Color PANEL_BG = new Color(20, 20, 25, 200);
    private static final Color BUTTON_NORMAL = new Color(40, 40, 50, 220);
    private static final Color BUTTON_HOVER = new Color(60, 60, 75, 240);
    private static final Color BUTTON_ACCENT = new Color(255, 193, 7, 255);
    private static final Color TEXT_PRIMARY = new Color(255, 255, 255, 240);
    private static final Color TEXT_SECONDARY = new Color(180, 180, 180, 200);
    private static final Color SCROLLBAR = new Color(100, 100, 120, 180);
    private static final Color SERVER_ITEM_BG = new Color(30, 30, 40, 180);
    private static final Color SERVER_ITEM_HOVER = new Color(50, 50, 65, 200);
    private static final Color SERVER_ITEM_SELECTED = new Color(255, 193, 7, 60);

    // 布局常量
    private static final float PANEL_WIDTH = 400;
    private static final float PANEL_RADIUS = 12;
    private static final float BUTTON_HEIGHT = 42;
    private static final float BUTTON_GAP = 8;
    private static final float PADDING = 20;
    private static final float SERVER_ITEM_HEIGHT = 36;

    // 底部 Logo PNG 图片
    private static final String LOGO_IMAGE = "mainmenu/MCT.png";
    private static final float LOGO_WIDTH = 120.0f;
    private static final float LOGO_HEIGHT = 38.5f;
    private static final float LOGO_BOTTOM_MARGIN = 15.0f; // 距离底部的距离

    // 左上角图片
    private static final String CORNER_IMAGE = "mainmenu/cadra12.png";
    private static final float CORNER_IMAGE_WIDTH = 75.0f;   // 保持 3:4 比例
    private static final float CORNER_IMAGE_HEIGHT = 100.0f;  // 75 * 4/3 = 100
    private static final float CORNER_IMAGE_MARGIN = 10.0f; // 距离左上角的边距

    // 状态
    private MenuState currentState = MenuState.MAIN;
    private float panelHeight = 300;
    private float panelY;
    private float panelX;

    // 动画
    private float animationProgress = 1.0f;
    private float targetPanelHeight = 300;
    private long lastFrameTime = System.currentTimeMillis();

    // 多人游戏
    private final List<ServerData> serverList = new ArrayList<>();
    private int selectedServer = -1;
    private float scrollOffset = 0;
    private long lastClickTime = 0;

    // 按钮
    private final List<MenuButton> mainButtons = new ArrayList<>();
    private final List<MenuButton> subButtons = new ArrayList<>();
    
    // 动画触发标记
    private boolean panoramaTriggered = false;

    // 音乐路径
    private static final String MUSIC_DF2 = "/Zero/miangui/muisc/df2.mp3";

    public NvgMainMenuScreen() {
        super(Component.literal(Naven.CLIENT_DISPLAY_NAME));
    }

    @Override
    protected void init() {
        mc.getMusicManager().stopPlaying();

        // 如果主菜单音乐没有播放，重新启动
        if (!MenuMusicPlayer.getInstance().isPlaying()) {
            MenuMusicPlayer.getInstance().play(MUSIC_DF2, 0.6f, true);
        }

        calculateLayout();
        loadServerList();
        initButtons();
    }

    private void calculateLayout() {
        this.panelX = (this.width - PANEL_WIDTH) / 2.0f;
        updatePanelHeight();
        this.panelY = (this.height - panelHeight) / 2.0f;
    }

    private void updatePanelHeight() {
        switch (currentState) {
            case MAIN -> targetPanelHeight = PADDING * 2 + BUTTON_HEIGHT * 5 + BUTTON_GAP * 4 + 60;
            case MULTIPLAYER -> targetPanelHeight = PADDING * 2 + 40 + 200 + BUTTON_HEIGHT + PADDING;
            case SETTINGS -> targetPanelHeight = PADDING * 2 + 40 + BUTTON_HEIGHT * 2 + BUTTON_GAP;
        }
    }

    private void initButtons() {
        mainButtons.clear();
        subButtons.clear();

        // 主菜单按钮
        mainButtons.add(new MenuButton("Singleplayer", () -> mc.setScreen(new SelectWorldScreen(this))));
        mainButtons.add(new MenuButton("Multiplayer", () -> transitionTo(MenuState.MULTIPLAYER)));
        mainButtons.add(new MenuButton("Settings", () -> transitionTo(MenuState.SETTINGS)));
        mainButtons.add(new MenuButton("Language", () -> 
                mc.setScreen(new net.minecraft.client.gui.screens.LanguageSelectScreen(this, mc.options, mc.getLanguageManager()))));
        mainButtons.add(new MenuButton("Exit", mc::stop));

        // 多人游戏按钮
        float btnWidth = (PANEL_WIDTH - PADDING * 2 - BUTTON_GAP * 3) / 4;
        subButtons.add(new MenuButton("Join", btnWidth, this::joinSelectedServer));
        subButtons.add(new MenuButton("Add", btnWidth, this::openMultiplayerScreen));
        subButtons.add(new MenuButton("Direct", btnWidth, this::openMultiplayerScreen));
        subButtons.add(new MenuButton("Back", btnWidth, () -> transitionTo(MenuState.MAIN)));
    }

    private void transitionTo(MenuState state) {
        currentState = state;
        updatePanelHeight();
        animationProgress = 0;
        selectedServer = -1;
        scrollOffset = 0;
    }

    private void loadServerList() {
        serverList.clear();
        ServerList list = new ServerList(mc);
        list.load();
        for (int i = 0; i < list.size(); i++) {
            serverList.add(list.get(i));
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 触发全景背景动画（从蹲着到走路）
        if (!panoramaTriggered && EndfieldPanoramaRenderer.setuped()) {
            EndfieldPanoramaRenderer.getInstance().trigger();
            panoramaTriggered = true;
        }
        
        // 更新动画
        long currentTime = System.currentTimeMillis();
        float delta = (currentTime - lastFrameTime) / 1000.0f;
        lastFrameTime = currentTime;

        if (animationProgress < 1.0f) {
            animationProgress += delta * 4.0f;
            if (animationProgress > 1.0f) animationProgress = 1.0f;
            
            // 平滑插值面板高度
            panelHeight = panelHeight + (targetPanelHeight - panelHeight) * animationProgress;
            panelY = (this.height - panelHeight) / 2.0f;
        } else {
            panelHeight = targetPanelHeight;
        }

        // 渲染全景背景
        if (EndfieldPanoramaRenderer.setuped()) {
            EndfieldPanoramaRenderer.getInstance().update(partialTick);
            EndfieldPanoramaRenderer.getInstance().renderScene();
        }

        // 使用 Skia 渲染 UI
        SkiaContext.draw(context -> {
            Skia.save();
            Skia.scale((float) mc.getWindow().getGuiScale());

            // 绘制面板阴影
            Skia.drawShadow(panelX, panelY, PANEL_WIDTH, panelHeight, PANEL_RADIUS, new Color(0, 0, 0, 80));

            // 绘制面板背景（毛玻璃效果）
            Skia.drawRoundedRect(panelX, panelY, PANEL_WIDTH, panelHeight, PANEL_RADIUS, PANEL_BG);

            // 绘制顶部装饰线
            Skia.drawRoundedRect(panelX, panelY, PANEL_WIDTH, 3, 2, BUTTON_ACCENT);

            // 根据状态绘制内容
            switch (currentState) {
                case MAIN -> drawMainMenu(mouseX, mouseY);
                case MULTIPLAYER -> drawMultiplayerMenu(mouseX, mouseY);
                case SETTINGS -> drawSettingsMenu(mouseX, mouseY);
            }

            // 绘制底部 Logo
            drawBottomLogo();

            // 绘制左上角图片
            drawCornerImage();

            // 绘制左下角文本
            drawBottomLeftText();

            Skia.restore();
        });

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }
    
    /**
     * 在屏幕底部中间绘制 Logo PNG 图片
     */
    private void drawBottomLogo() {
        float logoX = (this.width - LOGO_WIDTH) / 2.0f;
        float logoY = this.height - LOGO_HEIGHT - LOGO_BOTTOM_MARGIN;
        Skia.drawImage(LOGO_IMAGE, logoX, logoY, LOGO_WIDTH, LOGO_HEIGHT);
    }

    /**
     * 在屏幕左上角绘制图片
     */
    private void drawCornerImage() {
        float cornerX = CORNER_IMAGE_MARGIN;
        float cornerY = CORNER_IMAGE_MARGIN;
        Skia.drawImage(CORNER_IMAGE, cornerX, cornerY, CORNER_IMAGE_WIDTH, CORNER_IMAGE_HEIGHT);
    }

    /**
     * 在屏幕左下角显示 "win - " + CLIENT_DISPLAY_NAME
     */
    private void drawBottomLeftText() {
        Font textFont = Fonts.getMiSans(12.0f);
        String text = "win - " + Naven.CLIENT_DISPLAY_NAME;
        
        float textX = 10.0f;
        float textY = this.height - 12.0f; // 距离底部 12 像素
        
        Color textColor = new Color(150, 150, 150, 180);
        Skia.drawText(text, textX, textY, textColor, textFont);
    }

    private void drawMainMenu(int mouseX, int mouseY) {
        Font titleFont = Fonts.getMiSans(28.0f);
        Font buttonFont = Fonts.getMiSans(16.0f);

        // 标题
        String title = Naven.CLIENT_DISPLAY_NAME;
        float titleWidth = titleFont.measureTextWidth(title);
        float titleX = panelX + (PANEL_WIDTH - titleWidth) / 2;
        float titleY = panelY + PADDING + 10;

        Skia.drawText(title, titleX, titleY, BUTTON_ACCENT, titleFont);

        // 按钮
        float btnWidth = PANEL_WIDTH - PADDING * 2;
        float startY = titleY + 50;

        for (int i = 0; i < mainButtons.size(); i++) {
            MenuButton btn = mainButtons.get(i);
            btn.x = panelX + PADDING;
            btn.y = startY + i * (BUTTON_HEIGHT + BUTTON_GAP);
            btn.width = btnWidth;
            btn.height = BUTTON_HEIGHT;
            drawButton(btn, mouseX, mouseY, buttonFont);
        }
    }

    private void drawMultiplayerMenu(int mouseX, int mouseY) {
        Font titleFont = Fonts.getMiSans(22.0f);
        Font itemFont = Fonts.getMiSans(14.0f);
        Font btnFont = Fonts.getMiSans(13.0f);

        // 标题
        String title = "Multiplayer";
        float titleWidth = titleFont.measureTextWidth(title);
        Skia.drawText(title, panelX + (PANEL_WIDTH - titleWidth) / 2, panelY + PADDING + 5, TEXT_PRIMARY, titleFont);

        // 服务器列表
        float listY = panelY + PADDING + 45;
        float listHeight = 180;
        float listWidth = PANEL_WIDTH - PADDING * 2;

        // 列表背景
        Skia.drawRoundedRect(panelX + PADDING, listY, listWidth, listHeight, 8, new Color(15, 15, 20, 200));

        // 绘制服务器项
        int visibleItems = (int) (listHeight / SERVER_ITEM_HEIGHT);
        int startIndex = (int) (scrollOffset / SERVER_ITEM_HEIGHT);
        
        for (int i = 0; i < Math.min(visibleItems + 1, serverList.size() - startIndex); i++) {
            int index = startIndex + i;
            if (index < 0 || index >= serverList.size()) continue;

            ServerData server = serverList.get(index);
            float itemY = listY + i * SERVER_ITEM_HEIGHT - (scrollOffset % SERVER_ITEM_HEIGHT);

            if (itemY < listY - SERVER_ITEM_HEIGHT || itemY > listY + listHeight) continue;

            boolean hovered = mouseX >= panelX + PADDING && mouseX <= panelX + PADDING + listWidth &&
                    mouseY >= itemY && mouseY <= itemY + SERVER_ITEM_HEIGHT - 2;
            boolean selected = index == selectedServer;

            Color bgColor = selected ? SERVER_ITEM_SELECTED : (hovered ? SERVER_ITEM_HOVER : SERVER_ITEM_BG);
            Skia.drawRoundedRect(panelX + PADDING + 4, itemY + 2, listWidth - 8, SERVER_ITEM_HEIGHT - 4, 6, bgColor);

            // 服务器名称
            String name = server.name;
            if (name.length() > 30) name = name.substring(0, 27) + "...";
            Skia.drawText(name, panelX + PADDING + 16, itemY + 12, TEXT_PRIMARY, itemFont);

            // 服务器地址
            Skia.drawText(server.ip, panelX + PADDING + 16, itemY + 26, TEXT_SECONDARY, Fonts.getMiSans(11.0f));
        }

        // 滚动条
        if (serverList.size() > visibleItems) {
            float scrollbarHeight = Math.max(30, listHeight * visibleItems / (float) serverList.size());
            float maxScroll = serverList.size() * SERVER_ITEM_HEIGHT - listHeight;
            float scrollbarY = listY + (scrollOffset / maxScroll) * (listHeight - scrollbarHeight);
            Skia.drawRoundedRect(panelX + PANEL_WIDTH - PADDING - 10, scrollbarY, 6, scrollbarHeight, 3, SCROLLBAR);
        }

        // 底部按钮
        float btnAreaY = listY + listHeight + 10;
        float btnStartX = panelX + PADDING;
        for (int i = 0; i < subButtons.size(); i++) {
            MenuButton btn = subButtons.get(i);
            btn.x = btnStartX + i * (btn.width + BUTTON_GAP);
            btn.y = btnAreaY;
            btn.height = 36;
            drawButton(btn, mouseX, mouseY, btnFont);
        }
    }

    private void drawSettingsMenu(int mouseX, int mouseY) {
        Font titleFont = Fonts.getMiSans(22.0f);
        Font btnFont = Fonts.getMiSans(15.0f);

        // 标题
        String title = "Settings";
        float titleWidth = titleFont.measureTextWidth(title);
        Skia.drawText(title, panelX + (PANEL_WIDTH - titleWidth) / 2, panelY + PADDING + 5, TEXT_PRIMARY, titleFont);

        // 打开设置按钮
        float btnWidth = 200;
        float btnY = panelY + PADDING + 50;

        MenuButton settingsBtn = new MenuButton("Open Minecraft Settings", btnWidth, () -> mc.setScreen(new OptionsScreen(this, mc.options)));
        settingsBtn.x = panelX + (PANEL_WIDTH - btnWidth) / 2;
        settingsBtn.y = btnY;
        settingsBtn.height = BUTTON_HEIGHT;
        drawButton(settingsBtn, mouseX, mouseY, btnFont);

        // 返回按钮
        MenuButton backBtn = new MenuButton("Back", btnWidth, () -> transitionTo(MenuState.MAIN));
        backBtn.x = panelX + (PANEL_WIDTH - btnWidth) / 2;
        backBtn.y = btnY + BUTTON_HEIGHT + BUTTON_GAP;
        backBtn.height = BUTTON_HEIGHT;
        drawButton(backBtn, mouseX, mouseY, btnFont);
    }

    private void drawButton(MenuButton btn, int mouseX, int mouseY, Font font) {
        boolean hovered = mouseX >= btn.x && mouseX <= btn.x + btn.width &&
                mouseY >= btn.y && mouseY <= btn.y + btn.height;

        Color bgColor = hovered ? BUTTON_HOVER : BUTTON_NORMAL;
        Skia.drawRoundedRect(btn.x, btn.y, btn.width, btn.height, 8, bgColor);

        // 文字
        float textWidth = font.measureTextWidth(btn.text);
        float textX = btn.x + (btn.width - textWidth) / 2;
        float textY = btn.y + btn.height / 2 - font.getMetrics().getCapHeight() / 2 + 4;

        Skia.drawText(btn.text, textX, textY, hovered ? BUTTON_ACCENT : TEXT_PRIMARY, font);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return false;

        if (currentState == MenuState.MAIN) {
            for (MenuButton btn : mainButtons) {
                if (btn.isHovered((int) mouseX, (int) mouseY)) {
                    btn.onClick.run();
                    return true;
                }
            }
        } else if (currentState == MenuState.MULTIPLAYER) {
            // 检查服务器列表点击
            float listY = panelY + PADDING + 45;
            float listHeight = 180;

            if (mouseX >= panelX + PADDING && mouseX <= panelX + PANEL_WIDTH - PADDING &&
                    mouseY >= listY && mouseY <= listY + listHeight) {
                int index = (int) ((mouseY - listY + scrollOffset) / SERVER_ITEM_HEIGHT);
                if (index >= 0 && index < serverList.size()) {
                    selectedServer = index;
                    
                    // 双击加入服务器
                    if (System.currentTimeMillis() - lastClickTime < 300) {
                        joinSelectedServer();
                    }
                    lastClickTime = System.currentTimeMillis();
                    return true;
                }
            }

            // 检查按钮
            for (MenuButton btn : subButtons) {
                if (btn.isHovered((int) mouseX, (int) mouseY)) {
                    btn.onClick.run();
                    return true;
                }
            }
        } else if (currentState == MenuState.SETTINGS) {
            float btnWidth = 200;
            float btnY = panelY + PADDING + 50;

            MenuButton settingsBtn = new MenuButton("Open Minecraft Settings", btnWidth, () -> mc.setScreen(new OptionsScreen(this, mc.options)));
            settingsBtn.x = panelX + (PANEL_WIDTH - btnWidth) / 2;
            settingsBtn.y = btnY;
            settingsBtn.height = BUTTON_HEIGHT;
            if (settingsBtn.isHovered((int) mouseX, (int) mouseY)) {
                mc.setScreen(new OptionsScreen(this, mc.options));
                return true;
            }

            MenuButton backBtn = new MenuButton("Back", btnWidth, () -> transitionTo(MenuState.MAIN));
            backBtn.x = panelX + (PANEL_WIDTH - btnWidth) / 2;
            backBtn.y = btnY + BUTTON_HEIGHT + BUTTON_GAP;
            backBtn.height = BUTTON_HEIGHT;
            if (backBtn.isHovered((int) mouseX, (int) mouseY)) {
                transitionTo(MenuState.MAIN);
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (currentState == MenuState.MULTIPLAYER) {
            float listHeight = 180;
            float maxScroll = Math.max(0, serverList.size() * SERVER_ITEM_HEIGHT - listHeight);
            scrollOffset = scrollOffset - (float) (amount * 20);
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    private void joinSelectedServer() {
        if (selectedServer >= 0 && selectedServer < serverList.size()) {
            openMultiplayerScreen();
        }
    }

    private void openMultiplayerScreen() {
        mc.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(this));
    }

    @Override
    public void onClose() {
        MenuMusicPlayer.getInstance().stop();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (currentState != MenuState.MAIN) {
                transitionTo(MenuState.MAIN);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // 按钮类
    private static class MenuButton {
        float x, y, width, height;
        final String text;
        final Runnable onClick;

        MenuButton(String text, Runnable onClick) {
            this.text = text;
            this.onClick = onClick;
            this.width = PANEL_WIDTH - PADDING * 2;
        }

        MenuButton(String text, float width, Runnable onClick) {
            this.text = text;
            this.width = width;
            this.onClick = onClick;
        }

        boolean isHovered(int mouseX, int mouseY) {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        }
    }
}
