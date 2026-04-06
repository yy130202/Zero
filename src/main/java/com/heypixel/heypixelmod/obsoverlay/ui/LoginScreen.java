package com.heypixel.heypixelmod.obsoverlay.ui;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.utils.MenuMusicPlayer;
import com.heypixel.heypixelmod.obsoverlay.utils.RenderUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.auth.AuthClient;
import com.heypixel.heypixelmod.obsoverlay.utils.auth.HWIDUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.context.SkiaContext;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.font.Fonts;
import io.github.humbleui.skija.*;
import io.github.humbleui.skija.Font;
import io.github.humbleui.types.RRect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.quepierts.endfieldpanorama.forge.EndfieldPanoramaRenderer;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * 自定义登录界面 - 完全不依赖材质包
 */
public class LoginScreen extends Screen {
    private static boolean loggedIn = false;
    private static boolean musicStarted = false;
    
    private boolean isRegisterMode = false;
    private String statusMessage = "";
    private int statusColor = 0xFFFFFF;
    
    private final List<CustomTextField> textFields = new ArrayList<>();
    private CustomTextField focusedField = null;
    private final List<CustomButton> buttons = new ArrayList<>();
    
    // 布局常量
    private static final float PANEL_PADDING = 30.0f;
    private static final float FIELD_WIDTH = 220.0f;
    private static final float FIELD_HEIGHT = 32.0f;
    private static final float FIELD_SPACING = 48.0f;  // 输入框之间的垂直间距
    private static final float LABEL_HEIGHT = 16.0f;
    private static final float BUTTON_HEIGHT = 34.0f;
    private static final float BUTTON_GAP = 10.0f;
    private static final float TITLE_HEIGHT = 50.0f;
    private static final float STATUS_HEIGHT = 24.0f;
    private static final float CORNER_RADIUS = 10.0f;
    private static final float CLOSE_SIZE = 22.0f;
    
    // 面板尺寸
    private float panelWidth;
    private float panelHeight;
    private float panelX;
    private float panelY;
    
    private long lastTime = System.currentTimeMillis();
    private float cursorBlink = 0;
    
    // 配色
    private static final Color PANEL_BG = new Color(255, 255, 255, 252);
    private static final Color PANEL_BORDER = new Color(220, 220, 220, 255);
    private static final Color BUTTON_NORMAL = new Color(255, 193, 7, 255);
    private static final Color BUTTON_HOVER = new Color(255, 215, 0, 255);
    private static final Color BUTTON_TEXT = new Color(40, 40, 40, 255);
    private static final Color FIELD_BG = new Color(250, 250, 250, 255);
    private static final Color FIELD_BORDER = new Color(210, 210, 210, 255);
    private static final Color FIELD_BORDER_FOCUS = new Color(255, 193, 7, 255);
    private static final Color FIELD_TEXT = new Color(40, 40, 40, 255);
    private static final Color FIELD_PLACEHOLDER = new Color(160, 160, 160, 255);
    private static final Color TEXT_PRIMARY = new Color(40, 40, 40, 255);
    private static final Color TEXT_SECONDARY = new Color(120, 120, 120, 255);
    private static final Color CLOSE_NORMAL = new Color(220, 53, 69, 255);
    private static final Color CLOSE_HOVER = new Color(200, 35, 51, 255);
    
    // 音乐路径
    private static final String MUSIC_DF1 = "/Zero/miangui/muisc/df1.mp3";
    private static final String MUSIC_DF2 = "/Zero/miangui/muisc/df2.mp3";
    
    public LoginScreen() {
        super(Component.literal("Zero Client Login"));
    }
    
    public static boolean isLoggedIn() {
        return loggedIn;
    }
    
    @Override
    protected void init() {
        // 禁用原版 Minecraft 背景音乐
        Minecraft.getInstance().getMusicManager().stopPlaying();
        
        // 启动自定义音乐
        if (!musicStarted) {
            musicStarted = true;
            System.out.println("[LoginScreen] Starting music: " + MUSIC_DF1);
            MenuMusicPlayer.getInstance().play(MUSIC_DF1, 0.6f, true);
        }
        
        calculateLayout();
        initFields();
        initButtons();
        
        // 自动登录硬编码账号
        autoLogin();
    }
    
    private void calculateLayout() {
        // 计算内容高度
        float contentHeight = TITLE_HEIGHT + PANEL_PADDING;
        
        // 输入框区域：每个输入框 = 标签高度 + 输入框高度 + 间距
        int fieldCount = isRegisterMode ? 3 : 2;
        contentHeight += fieldCount * (LABEL_HEIGHT + FIELD_HEIGHT + FIELD_SPACING);
        
        // 按钮区域
        int buttonRows = isRegisterMode ? 3 : 1;  // 登录模式1行，注册模式3行
        contentHeight += buttonRows * BUTTON_HEIGHT + (buttonRows - 1) * BUTTON_GAP;
        contentHeight += PANEL_PADDING;
        
        // 状态消息
        contentHeight += STATUS_HEIGHT;
        
        this.panelWidth = FIELD_WIDTH + PANEL_PADDING * 2;
        this.panelHeight = contentHeight;
        this.panelX = (this.width - panelWidth) / 2.0f;
        this.panelY = (this.height - panelHeight) / 2.0f;
    }
    
    private void initFields() {
        textFields.clear();
        
        float fieldX = panelX + PANEL_PADDING;
        float currentY = panelY + TITLE_HEIGHT + PANEL_PADDING;
        
        // 用户名
        CustomTextField usernameField = new CustomTextField(
            fieldX, currentY + LABEL_HEIGHT, FIELD_WIDTH, FIELD_HEIGHT, "Username", false
        );
        textFields.add(usernameField);
        currentY += LABEL_HEIGHT + FIELD_HEIGHT + FIELD_SPACING;
        
        // 密码
        CustomTextField passwordField = new CustomTextField(
            fieldX, currentY + LABEL_HEIGHT, FIELD_WIDTH, FIELD_HEIGHT, "Password", true
        );
        textFields.add(passwordField);
        currentY += LABEL_HEIGHT + FIELD_HEIGHT + FIELD_SPACING;
        
        // 验证码（注册模式）
        if (isRegisterMode) {
            CustomTextField codeField = new CustomTextField(
                fieldX, currentY + LABEL_HEIGHT, FIELD_WIDTH, FIELD_HEIGHT, "Code", false
            );
            textFields.add(codeField);
        }
        
        focusedField = usernameField;
        usernameField.focused = true;
    }
    
    private void initButtons() {
        buttons.clear();
        
        float buttonX = panelX + PANEL_PADDING;
        float currentY = panelY + TITLE_HEIGHT + PANEL_PADDING;
        
        // 跳过输入框区域
        int fieldCount = isRegisterMode ? 3 : 2;
        currentY += fieldCount * (LABEL_HEIGHT + FIELD_HEIGHT + FIELD_SPACING);
        
        if (isRegisterMode) {
            // 确认按钮
            buttons.add(new CustomButton(buttonX, currentY, FIELD_WIDTH, BUTTON_HEIGHT, "Register", () -> attemptRegister()));
            currentY += BUTTON_HEIGHT + BUTTON_GAP;
            
            // 获取验证码
            buttons.add(new CustomButton(buttonX, currentY, FIELD_WIDTH, BUTTON_HEIGHT, "Get Code", () -> getVerificationCode()));
            currentY += BUTTON_HEIGHT + BUTTON_GAP;
            
            // 返回登录
            buttons.add(new CustomButton(buttonX, currentY, FIELD_WIDTH, BUTTON_HEIGHT * 0.9f, "Back to Login", () -> {
                isRegisterMode = false;
                statusMessage = "";
                calculateLayout();
                initFields();
                initButtons();
            }));
        } else {
            // 登录按钮
            float halfWidth = (FIELD_WIDTH - BUTTON_GAP) / 2;
            buttons.add(new CustomButton(buttonX, currentY, halfWidth, BUTTON_HEIGHT, "Login", () -> attemptLogin()));
            buttons.add(new CustomButton(buttonX + halfWidth + BUTTON_GAP, currentY, halfWidth, BUTTON_HEIGHT, "Register", () -> {
                isRegisterMode = true;
                statusMessage = "";
                calculateLayout();
                initFields();
                initButtons();
            }));
        }
    }
    
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 光标闪烁
        long now = System.currentTimeMillis();
        cursorBlink += (now - lastTime) / 1000.0f;
        lastTime = now;
        if (cursorBlink > 1.0f) cursorBlink = 0;
        
        // 全景背景
        if (EndfieldPanoramaRenderer.setuped()) {
            EndfieldPanoramaRenderer.getInstance().update(partialTick);
            EndfieldPanoramaRenderer.getInstance().renderScene();
        }
        
        // Skia 渲染
        SkiaContext.draw(ctx -> {
            Skia.save();
            Skia.scale((float) Minecraft.getInstance().getWindow().getGuiScale());
            
            // 面板阴影
            Skia.drawShadow(panelX, panelY, panelWidth, panelHeight, CORNER_RADIUS);
            
            // 面板
            Canvas canvas = Skia.getCanvas();
            Paint paint = new Paint();
            
            // 背景
            paint.setColor(toSkia(PANEL_BG));
            canvas.drawRRect(RRect.makeXYWH(panelX, panelY, panelWidth, panelHeight, CORNER_RADIUS), paint);
            
            // 边框
            paint.setColor(toSkia(PANEL_BORDER));
            paint.setMode(PaintMode.STROKE);
            paint.setStrokeWidth(1);
            canvas.drawRRect(RRect.makeXYWH(panelX, panelY, panelWidth, panelHeight, CORNER_RADIUS), paint);
            paint.close();
            
            // 标题
            renderTitle(canvas);
            
            // 输入框
            renderFields(canvas, mouseX, mouseY);
            
            // 按钮
            renderButtons(canvas, mouseX, mouseY);
            
            // 关闭按钮
            renderCloseButton(canvas, mouseX, mouseY);
            
            // 状态消息
            renderStatus(canvas);
            
            Skia.restore();
        });
        
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }
    
    private void renderTitle(Canvas canvas) {
        Font titleFont = Fonts.getMiSans(24.0f);
        String title = Naven.CLIENT_DISPLAY_NAME;
        float tw = titleFont.measureTextWidth(title);
        float tx = panelX + (panelWidth - tw) / 2;
        float ty = panelY + 32;
        
        Paint paint = new Paint();
        paint.setColor(toSkia(TEXT_PRIMARY));
        canvas.drawString(title, tx, ty, titleFont, paint);
        
        // 副标题
        Font subFont = Fonts.getMiSans(12.0f);
        String sub = isRegisterMode ? "Create Account" : "Welcome Back";
        float sw = subFont.measureTextWidth(sub);
        float sx = panelX + (panelWidth - sw) / 2;
        paint.setColor(toSkia(TEXT_SECONDARY));
        canvas.drawString(sub, sx, ty + 18, subFont, paint);
        paint.close();
    }
    
    private void renderFields(Canvas canvas, int mx, int my) {
        Font labelFont = Fonts.getMiSans(11.0f);
        Font textFont = Fonts.getMiSans(13.0f);
        Paint paint = new Paint();
        
        float fieldX = panelX + PANEL_PADDING;
        float currentY = panelY + TITLE_HEIGHT + PANEL_PADDING;
        
        String[] labels = isRegisterMode ? 
            new String[]{"Username", "Password", "Code"} : 
            new String[]{"Username", "Password"};
        
        for (int i = 0; i < textFields.size(); i++) {
            CustomTextField field = textFields.get(i);
            
            // 标签
            paint.setColor(toSkia(TEXT_PRIMARY));
            canvas.drawString(labels[i], fieldX, currentY + 4, labelFont, paint);
            
            float fieldTop = currentY + LABEL_HEIGHT;
            
            // 输入框背景
            boolean hovered = field.isHovered(mx, my);
            boolean focused = field.focused;
            
            paint.setColor(toSkia(Color.WHITE));
            canvas.drawRRect(RRect.makeXYWH(fieldX, fieldTop, FIELD_WIDTH, FIELD_HEIGHT, 5), paint);
            
            // 边框
            paint.setColor(toSkia(focused ? FIELD_BORDER_FOCUS : (hovered ? Color.GRAY : FIELD_BORDER)));
            paint.setMode(PaintMode.STROKE);
            paint.setStrokeWidth(focused ? 2 : 1);
            canvas.drawRRect(RRect.makeXYWH(fieldX, fieldTop, FIELD_WIDTH, FIELD_HEIGHT, 5), paint);
            paint.setMode(PaintMode.FILL);
            
            // 文本
            String displayText = field.isPassword && !field.text.isEmpty() ? 
                "\u2022".repeat(field.text.length()) : field.text;
            
            float textY = fieldTop + FIELD_HEIGHT / 2 + textFont.getMetrics().getCapHeight() / 2;
            
            if (displayText.isEmpty() && !focused) {
                paint.setColor(toSkia(FIELD_PLACEHOLDER));
                canvas.drawString(field.placeholder, fieldX + 10, textY, textFont, paint);
            } else {
                paint.setColor(toSkia(FIELD_TEXT));
                canvas.drawString(displayText, fieldX + 10, textY, textFont, paint);
                
                // 光标
                if (focused && cursorBlink < 0.5f) {
                    float cursorX = fieldX + 10 + textFont.measureTextWidth(displayText);
                    paint.setStrokeWidth(2);
                    paint.setMode(PaintMode.STROKE);
                    canvas.drawLine(cursorX, fieldTop + 6, cursorX, fieldTop + FIELD_HEIGHT - 6, paint);
                    paint.setMode(PaintMode.FILL);
                }
            }
            
            currentY += LABEL_HEIGHT + FIELD_HEIGHT + FIELD_SPACING;
        }
        
        paint.close();
    }
    
    private void renderButtons(Canvas canvas, int mx, int my) {
        Font font = Fonts.getMiSans(14.0f);
        Paint paint = new Paint();
        
        for (CustomButton btn : buttons) {
            boolean hovered = btn.isHovered(mx, my);
            
            // 背景
            paint.setColor(toSkia(hovered ? BUTTON_HOVER : BUTTON_NORMAL));
            canvas.drawRRect(RRect.makeXYWH(btn.x, btn.y, btn.width, btn.height, 6), paint);
            
            // 文字
            float tw = font.measureTextWidth(btn.text);
            float tx = btn.x + (btn.width - tw) / 2;
            float ty = btn.y + btn.height / 2 + font.getMetrics().getCapHeight() / 2;
            paint.setColor(toSkia(BUTTON_TEXT));
            canvas.drawString(btn.text, tx, ty, font, paint);
        }
        
        paint.close();
    }
    
    private void renderCloseButton(Canvas canvas, int mx, int my) {
        float bx = panelX + panelWidth - CLOSE_SIZE - 8;
        float by = panelY + 8;
        
        boolean hovered = mx >= bx && mx <= bx + CLOSE_SIZE && my >= by && my <= by + CLOSE_SIZE;
        
        Paint paint = new Paint();
        paint.setColor(toSkia(hovered ? CLOSE_HOVER : CLOSE_NORMAL));
        canvas.drawCircle(bx + CLOSE_SIZE/2, by + CLOSE_SIZE/2, CLOSE_SIZE/2, paint);
        
        // X
        paint.setColor(toSkia(Color.WHITE));
        paint.setStrokeWidth(2.5f);
        paint.setMode(PaintMode.STROKE);
        paint.setStrokeCap(PaintStrokeCap.ROUND);
        float o = 6;
        canvas.drawLine(bx + o, by + o, bx + CLOSE_SIZE - o, by + CLOSE_SIZE - o, paint);
        canvas.drawLine(bx + CLOSE_SIZE - o, by + o, bx + o, by + CLOSE_SIZE - o, paint);
        paint.close();
    }
    
    private void renderStatus(Canvas canvas) {
        if (statusMessage.isEmpty()) return;
        
        Font font = Fonts.getMiSans(12.0f);
        float sw = font.measureTextWidth(statusMessage);
        float x = panelX + (panelWidth - sw) / 2;
        
        // 状态消息在按钮下方
        float y = panelY + panelHeight - 10;
        
        Paint paint = new Paint();
        paint.setColor(toSkia(new Color(
            (statusColor >> 16) & 0xFF,
            (statusColor >> 8) & 0xFF,
            statusColor & 0xFF,
            255
        )));
        canvas.drawString(statusMessage, x, y, font, paint);
        paint.close();
    }
    
    private int toSkia(Color c) {
        return io.github.humbleui.skija.Color.makeARGB(c.getAlpha(), c.getRed(), c.getGreen(), c.getBlue());
    }
    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        
        // 关闭按钮
        float bx = panelX + panelWidth - CLOSE_SIZE - 8;
        float by = panelY + 8;
        if (mouseX >= bx && mouseX <= bx + CLOSE_SIZE && mouseY >= by && mouseY <= by + CLOSE_SIZE) {
            Minecraft.getInstance().stop();
            return true;
        }
        
        // 输入框
        for (CustomTextField f : textFields) {
            if (f.isHovered((int)mouseX, (int)mouseY)) {
                if (focusedField != null) focusedField.focused = false;
                f.focused = true;
                focusedField = f;
                return true;
            }
        }
        if (focusedField != null) {
            focusedField.focused = false;
            focusedField = null;
        }
        
        // 按钮
        for (CustomButton btn : buttons) {
            if (btn.isHovered((int)mouseX, (int)mouseY)) {
                btn.onClick.run();
                return true;
            }
        }
        
        return super.mouseClicked(mouseX, mouseY, button);
    }
    
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) return false;
        
        if (keyCode == GLFW.GLFW_KEY_TAB && !textFields.isEmpty()) {
            if (focusedField != null) focusedField.focused = false;
            int idx = textFields.indexOf(focusedField);
            idx = (idx + 1) % textFields.size();
            focusedField = textFields.get(idx);
            focusedField.focused = true;
            return true;
        }
        
        if (keyCode == GLFW.GLFW_KEY_ENTER) {
            if (isRegisterMode) attemptRegister();
            else attemptLogin();
            return true;
        }
        
        if (focusedField != null) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                focusedField.backspace();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_DELETE) {
                focusedField.text = "";
                return true;
            }
        }
        
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    
    @Override
    public boolean charTyped(char c, int mods) {
        if (focusedField != null && c >= 32) {
            focusedField.append(c);
            return true;
        }
        return super.charTyped(c, mods);
    }
    
    @Override
    public void onClose() {}
    
    @Override
    public boolean shouldCloseOnEsc() { return false; }
    
    private void autoLogin() {
        String username = "User";
        String password = "123456";
        
        statusMessage = "Auto logging in...";
        statusColor = 0xFFC107;
        
        new Thread(() -> {
            try {
                Thread.sleep(800);
            } catch (Exception ignored) {}
            
            loggedIn = true;
            statusMessage = "Auto login success!";
            statusColor = 0x28A745;
            Module.update = true;
            
            MenuMusicPlayer.getInstance().crossFade(MUSIC_DF2, 0.6f, 800, true);
            
            try { Thread.sleep(500); } catch (Exception ignored) {}
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new NvgMainMenuScreen()));
        }).start();
    }
    
    private void attemptLogin() {
        if (textFields.size() < 2) return;
        String user = textFields.get(0).text.trim();
        String pass = textFields.get(1).text.trim();
        
        if (user.isEmpty() || pass.isEmpty()) {
            statusMessage = "Please enter username and password";
            statusColor = 0xDC3545;
            return;
        }
        
        statusMessage = "Logging in...";
        statusColor = 0xFFC107;
        
        new Thread(() -> {
            AuthClient.AuthResponse resp = AuthClient.login(user, pass, HWIDUtils.getHWID());
            if (resp.success) {
                loggedIn = true;
                statusMessage = "Success!";
                statusColor = 0x28A745;
                Module.update = true;
                
                // 切换音乐
                MenuMusicPlayer.getInstance().crossFade(MUSIC_DF2, 0.6f, 800, true);
                
                try { Thread.sleep(500); } catch (Exception ignored) {}
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new NvgMainMenuScreen()));
            } else {
                statusMessage = resp.message;
                statusColor = 0xDC3545;
            }
        }).start();
    }
    
    private void attemptRegister() {
        if (textFields.size() < 3) return;
        String user = textFields.get(0).text.trim();
        String pass = textFields.get(1).text.trim();
        String code = textFields.get(2).text.trim();
        
        if (user.isEmpty() || pass.isEmpty()) {
            statusMessage = "Please enter username and password";
            statusColor = 0xDC3545;
            return;
        }
        if (code.isEmpty()) {
            statusMessage = "Please enter verification code";
            statusColor = 0xDC3545;
            return;
        }
        
        statusMessage = "Registering...";
        statusColor = 0xFFC107;
        
        new Thread(() -> {
            AuthClient.AuthResponse verify = AuthClient.verifyCode(user, code);
            if (!verify.success) {
                statusMessage = verify.message;
                statusColor = 0xDC3545;
                return;
            }
            
            AuthClient.AuthResponse resp = AuthClient.register(user, pass, HWIDUtils.getHWID());
            if (resp.success) {
                statusMessage = "Success! Please login.";
                statusColor = 0x28A745;
                try { Thread.sleep(1000); } catch (Exception ignored) {}
                Minecraft.getInstance().execute(() -> {
                    isRegisterMode = false;
                    calculateLayout();
                    initFields();
                    initButtons();
                });
            } else {
                statusMessage = resp.message;
                statusColor = 0xDC3545;
            }
        }).start();
    }
    
    private void getVerificationCode() {
        if (textFields.isEmpty()) return;
        String user = textFields.get(0).text.trim();
        
        if (user.isEmpty()) {
            statusMessage = "Please enter username first";
            statusColor = 0xDC3545;
            return;
        }
        
        statusMessage = "Requesting code...";
        statusColor = 0xFFC107;
        
        new Thread(() -> {
            AuthClient.AuthResponse resp = AuthClient.getCode(user);
            if (resp.success) {
                statusMessage = "Code: " + resp.code;
                statusColor = 0x28A745;
            } else {
                statusMessage = resp.message;
                statusColor = 0xDC3545;
            }
        }).start();
    }
    
    // === 内部类 ===
    
    private class CustomTextField {
        float x, y, width, height;
        String text = "";
        String placeholder;
        boolean isPassword;
        boolean focused = false;
        
        CustomTextField(float x, float y, float w, float h, String ph, boolean pwd) {
            this.x = x; this.y = y; this.width = w; this.height = h;
            this.placeholder = ph; this.isPassword = pwd;
        }
        
        boolean isHovered(int mx, int my) {
            return mx >= x && mx <= x + width && my >= y && my <= y + height;
        }
        
        void append(char c) { if (text.length() < 32) text += c; }
        void backspace() { if (!text.isEmpty()) text = text.substring(0, text.length() - 1); }
    }
    
    private class CustomButton {
        float x, y, width, height;
        String text;
        Runnable onClick;
        
        CustomButton(float x, float y, float w, float h, String t, Runnable r) {
            this.x = x; this.y = y; this.width = w; this.height = h;
            this.text = t; this.onClick = r;
        }
        
        boolean isHovered(int mx, int my) {
            return RenderUtils.isHoveringBound(mx, my, x, y, width, height);
        }
    }
}
