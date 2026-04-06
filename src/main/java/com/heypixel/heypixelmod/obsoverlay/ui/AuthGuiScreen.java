package com.heypixel.heypixelmod.obsoverlay.ui;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.ui.nvg.NvgHelper;
import com.heypixel.heypixelmod.obsoverlay.ui.nvg.NvgManager;
import com.heypixel.heypixelmod.obsoverlay.ui.nvg.Theme;
import com.heypixel.heypixelmod.obsoverlay.utils.auth.AuthClient;
import com.heypixel.heypixelmod.obsoverlay.utils.auth.HWIDUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;

public class AuthGuiScreen extends Screen {

    private static final float WINDOW_WIDTH = 360;
    private static final float WINDOW_HEIGHT = 400;
    private static final float CORNER_RADIUS = 12f;
    private static final float INPUT_HEIGHT = 36f;
    private static final float BUTTON_HEIGHT = 40f;
    private static final float CLOSE_BUTTON_SIZE = 24f;

    private EditBox usernameField;
    private EditBox passwordField;
    private EditBox codeField;
    private boolean isRegisterMode = false;
    private String statusMessage = "";
    private float[] statusColor;
    private static boolean loggedIn = false;

    private int windowX, windowY;
    private boolean dragging = false;
    private int dragOffsetX, dragOffsetY;
    private int focusedField = 0; // 0: username, 1: password, 2: code

    public AuthGuiScreen() {
        super(Component.literal("Zero Client Auth"));
        statusColor = Theme.get().textSecondary;
    }

    public static boolean isLoggedIn() {
        return loggedIn;
    }

    @Override
    protected void init() {
        // Initialize NVG if needed
        if (!NvgManager.isReady()) {
            NvgManager.init();
        }

        // Calculate window position
        windowX = (int) ((this.width - WINDOW_WIDTH) / 2);
        windowY = (int) ((this.height - WINDOW_HEIGHT) / 2);

        float inputWidth = WINDOW_WIDTH - 60;
        float startX = windowX + 30;
        float startY = windowY + 100;

        // Username field
        this.usernameField = new EditBox(this.font, (int) startX, (int) startY, (int) inputWidth, (int) INPUT_HEIGHT, Component.literal("Username"));
        this.usernameField.setMaxLength(32);
        this.addRenderableWidget(this.usernameField);

        // Password field
        this.passwordField = new EditBox(this.font, (int) startX, (int) (startY + 60), (int) inputWidth, (int) INPUT_HEIGHT, Component.literal("Password"));
        this.passwordField.setMaxLength(32);
        this.addRenderableWidget(this.passwordField);

        // Code field
        this.codeField = new EditBox(this.font, (int) startX, (int) (startY + 120), (int) inputWidth, (int) INPUT_HEIGHT, Component.literal("Code"));
        this.codeField.setMaxLength(6);
        this.addRenderableWidget(this.codeField);

        this.setInitialFocus(this.usernameField);
        updateFieldVisibility();
    }

    private void updateFieldVisibility() {
        this.codeField.active = isRegisterMode;
        this.codeField.visible = isRegisterMode;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Render background
        renderBackground(guiGraphics);

        if (!NvgManager.isReady()) {
            super.render(guiGraphics, mouseX, mouseY, partialTick);
            return;
        }

        // Begin NVG frame
        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        NvgManager.beginFrame(this.width, this.height, scale);

        Theme t = Theme.get();
        t.apply(Theme.ThemeType.LIGHT); // Use LIGHT theme (white background)

        // Draw window background
        drawWindow(mouseX, mouseY, t);

        // Draw close button
        drawCloseButton(mouseX, mouseY, t);

        // Draw title
        drawTitle(t);

        // Draw input field backgrounds
        drawInputFields(mouseX, mouseY, t);

        // Draw buttons
        drawButtons(mouseX, mouseY, t);

        // Draw status message
        drawStatusMessage(t);

        // Draw mode switch link
        drawModeSwitch(mouseX, mouseY, t);

        NvgManager.endFrame();

        RenderSystem.enableDepthTest();

        // Render EditBox widgets (they handle their own rendering)
        this.usernameField.render(guiGraphics, mouseX, mouseY, partialTick);
        this.passwordField.render(guiGraphics, mouseX, mouseY, partialTick);
        if (isRegisterMode) {
            this.codeField.render(guiGraphics, mouseX, mouseY, partialTick);
        }
    }

    private void drawWindow(int mouseX, int mouseY, Theme t) {
        // Draw shadow
        float shadowOffset = 8f;
        float[] shadowColor = {0f, 0f, 0f, 0.15f};
        NvgHelper.drawRoundedRect(
            windowX + shadowOffset,
            windowY + shadowOffset,
            WINDOW_WIDTH,
            WINDOW_HEIGHT,
            CORNER_RADIUS,
            shadowColor
        );

        // Draw main window background (white)
        NvgHelper.drawRoundedRect(windowX, windowY, WINDOW_WIDTH, WINDOW_HEIGHT, CORNER_RADIUS, t.panelBg);

        // Draw top accent bar (yellow)
        float accentHeight = 4f;
        NvgHelper.drawRoundedRectVaryingRadius(
            windowX, windowY,
            WINDOW_WIDTH, accentHeight,
            CORNER_RADIUS, CORNER_RADIUS, 0, 0,
            t.accent
        );

        // Draw subtle border
        NvgManager.beginPath();
        NvgManager.roundedRect(windowX, windowY, WINDOW_WIDTH, WINDOW_HEIGHT, CORNER_RADIUS);
        NvgManager.strokeColor(0.85f, 0.85f, 0.85f, 0.5f);
        NvgManager.strokeWidth(1f);
        NvgManager.stroke();
    }

    private void drawCloseButton(int mouseX, int mouseY, Theme t) {
        float closeX = windowX + WINDOW_WIDTH - CLOSE_BUTTON_SIZE - 10;
        float closeY = windowY + 14;

        boolean hover = mouseX >= closeX && mouseX <= closeX + CLOSE_BUTTON_SIZE
                && mouseY >= closeY && mouseY <= closeY + CLOSE_BUTTON_SIZE;

        // Draw button background
        float[] bgColor = hover ? new float[]{0.9f, 0.3f, 0.3f, 1f} : new float[]{0.9f, 0.9f, 0.9f, 1f};
        NvgHelper.drawCircle(closeX + CLOSE_BUTTON_SIZE / 2, closeY + CLOSE_BUTTON_SIZE / 2, CLOSE_BUTTON_SIZE / 2, bgColor);

        // Draw X icon
        float[] iconColor = hover ? new float[]{1f, 1f, 1f, 1f} : t.textSecondary;
        NvgHelper.drawCloseIcon(closeX + CLOSE_BUTTON_SIZE / 2, closeY + CLOSE_BUTTON_SIZE / 2, 10, iconColor);
    }

    private void drawTitle(Theme t) {
        String title = Naven.CLIENT_DISPLAY_NAME;
        float fontSize = 24f;
        float textWidth = NvgHelper.textWidth(title, fontSize);
        float x = windowX + (WINDOW_WIDTH - textWidth) / 2;
        float y = windowY + 50;

        NvgHelper.drawText(title, x, y, fontSize, t.textPrimary);

        // Subtitle
        String subtitle = isRegisterMode ? "Create Account" : "Welcome Back";
        float subFontSize = 12f;
        float subWidth = NvgHelper.textWidth(subtitle, subFontSize);
        float subX = windowX + (WINDOW_WIDTH - subWidth) / 2;
        NvgHelper.drawText(subtitle, subX, y + 28, subFontSize, t.textSecondary);
    }

    private void drawInputFields(int mouseX, int mouseY, Theme t) {
        float inputWidth = WINDOW_WIDTH - 60;
        float startX = windowX + 30;
        float startY = windowY + 100;

        String[] labels = {"Username", "Password"};
        if (isRegisterMode) {
            labels = new String[]{"Username", "Password", "Verification Code"};
        }

        for (int i = 0; i < labels.length; i++) {
            float y = startY + i * 60f;

            // Draw label
            NvgHelper.drawText(labels[i], startX, y - 14, 11f, t.textSecondary);

            // Draw input background
            boolean focused = (i == 0 && usernameField.isFocused()) ||
                    (i == 1 && passwordField.isFocused()) ||
                    (i == 2 && codeField.isFocused());

            float[] bgColor = new float[]{0.98f, 0.98f, 0.98f, 1f};
            NvgHelper.drawRoundedRect(startX, y, inputWidth, INPUT_HEIGHT, 6f, bgColor);

            // Draw border
            NvgManager.beginPath();
            NvgManager.roundedRect(startX, y, inputWidth, INPUT_HEIGHT, 6f);
            NvgManager.strokeColor(focused ? t.accent : new float[]{0.85f, 0.85f, 0.85f, 1f});
            NvgManager.strokeWidth(focused ? 2f : 1f);
            NvgManager.stroke();
        }
    }

    private void drawButtons(int mouseX, int mouseY, Theme t) {
        float buttonWidth = (WINDOW_WIDTH - 70) / 2;
        float startX = windowX + 30;
        float startY = windowY + 280;

        // Login button (yellow)
        float loginBtnX = startX;
        boolean loginHover = mouseX >= loginBtnX && mouseX <= loginBtnX + buttonWidth
                && mouseY >= startY && mouseY <= startY + BUTTON_HEIGHT;
        
        NvgHelper.drawRoundedRect(loginBtnX, startY, buttonWidth, BUTTON_HEIGHT, 6f,
                loginHover ? t.buttonPrimaryHover : t.buttonPrimary);
        NvgHelper.drawTextCenter("Login", loginBtnX + buttonWidth / 2, startY + 13, 14f, new float[]{0.2f, 0.2f, 0.2f, 1f});

        // Register button (yellow outline)
        float regBtnX = startX + buttonWidth + 10;
        boolean regHover = mouseX >= regBtnX && mouseX <= regBtnX + buttonWidth
                && mouseY >= startY && mouseY <= startY + BUTTON_HEIGHT;

        float[] regBgColor = regHover ? new float[]{0.98f, 0.95f, 0.85f, 1f} : new float[]{1f, 1f, 1f, 1f};
        NvgHelper.drawRoundedRect(regBtnX, startY, buttonWidth, BUTTON_HEIGHT, 6f, regBgColor);

        // Yellow border
        NvgManager.beginPath();
        NvgManager.roundedRect(regBtnX, startY, buttonWidth, BUTTON_HEIGHT, 6f);
        NvgManager.strokeColor(t.accent);
        NvgManager.strokeWidth(2f);
        NvgManager.stroke();

        NvgHelper.drawTextCenter("Register", regBtnX + buttonWidth / 2, startY + 13, 14f, t.accent);

        // Get Code button (only in register mode)
        if (isRegisterMode) {
            float codeBtnY = startY + BUTTON_HEIGHT + 12;
            float codeBtnWidth = WINDOW_WIDTH - 60;
            boolean codeHover = mouseX >= startX && mouseX <= startX + codeBtnWidth
                    && mouseY >= codeBtnY && mouseY <= codeBtnY + 36;

            float[] codeBgColor = codeHover ? t.itemHover : t.itemBg;
            NvgHelper.drawRoundedRect(startX, codeBtnY, codeBtnWidth, 36f, 6f, codeBgColor);
            NvgHelper.drawTextCenter("Get Verification Code", startX + codeBtnWidth / 2, codeBtnY + 11, 13f, t.textSecondary);
        }
    }

    private void drawStatusMessage(Theme t) {
        if (statusMessage.isEmpty()) return;

        float fontSize = 12f;
        float textWidth = NvgHelper.textWidth(statusMessage, fontSize);
        float x = windowX + (WINDOW_WIDTH - textWidth) / 2;
        float y = windowY + (isRegisterMode ? 388 : 340);

        NvgHelper.drawText(statusMessage, x, y, fontSize, statusColor);
    }

    private void drawModeSwitch(int mouseX, int mouseY, Theme t) {
        float y = windowY + WINDOW_HEIGHT - 35;
        String text = isRegisterMode ? "Already have an account? Login" : "No account? Register";
        float fontSize = 12f;
        float textWidth = NvgHelper.textWidth(text, fontSize);
        float x = windowX + (WINDOW_WIDTH - textWidth) / 2;

        NvgHelper.drawText(text, x, y, fontSize, t.textSecondary);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // Check close button
            float closeX = windowX + WINDOW_WIDTH - CLOSE_BUTTON_SIZE - 10;
            float closeY = windowY + 14;
            if (mouseX >= closeX && mouseX <= closeX + CLOSE_BUTTON_SIZE
                    && mouseY >= closeY && mouseY <= closeY + CLOSE_BUTTON_SIZE) {
                // Close client
                Minecraft.getInstance().stop();
                return true;
            }

            // Check window drag (header area)
            if (mouseX >= windowX && mouseX <= windowX + WINDOW_WIDTH - 40
                    && mouseY >= windowY && mouseY <= windowY + 50) {
                dragging = true;
                dragOffsetX = (int) (mouseX - windowX);
                dragOffsetY = (int) (mouseY - windowY);
                return true;
            }

            // Check buttons
            float buttonWidth = (WINDOW_WIDTH - 70) / 2;
            float startX = windowX + 30;
            float startY = windowY + 280;

            // Login button
            if (mouseX >= startX && mouseX <= startX + buttonWidth
                    && mouseY >= startY && mouseY <= startY + BUTTON_HEIGHT) {
                attemptLogin();
                return true;
            }

            // Register button
            float regBtnX = startX + buttonWidth + 10;
            if (mouseX >= regBtnX && mouseX <= regBtnX + buttonWidth
                    && mouseY >= startY && mouseY <= startY + BUTTON_HEIGHT) {
                if (isRegisterMode) {
                    attemptRegister();
                } else {
                    isRegisterMode = true;
                    statusMessage = "";
                    updateFieldVisibility();
                }
                return true;
            }

            // Get Code button
            if (isRegisterMode) {
                float codeBtnY = startY + BUTTON_HEIGHT + 12;
                float codeBtnWidth = WINDOW_WIDTH - 60;
                if (mouseX >= startX && mouseX <= startX + codeBtnWidth
                        && mouseY >= codeBtnY && mouseY <= codeBtnY + 36) {
                    getVerificationCode();
                    return true;
                }
            }

            // Mode switch
            float switchY = windowY + WINDOW_HEIGHT - 35;
            String text = isRegisterMode ? "Already have an account? Login" : "No account? Register";
            float textWidth = NvgHelper.textWidth(text, 12f);
            float switchX = windowX + (WINDOW_WIDTH - textWidth) / 2;
            if (mouseX >= switchX && mouseX <= switchX + textWidth
                    && mouseY >= switchY && mouseY <= switchY + 14) {
                isRegisterMode = !isRegisterMode;
                statusMessage = "";
                updateFieldVisibility();
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging && button == 0) {
            windowX = (int) (mouseX - dragOffsetX);
            windowY = (int) (mouseY - dragOffsetY);

            // Keep window on screen
            windowX = Math.max(0, Math.min(this.width - (int) WINDOW_WIDTH, windowX));
            windowY = Math.max(0, Math.min(this.height - (int) WINDOW_HEIGHT, windowY));

            // Update field positions
            updateFieldPositions();
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    private void updateFieldPositions() {
        float inputWidth = WINDOW_WIDTH - 60;
        float startX = windowX + 30;
        float startY = windowY + 100;

        usernameField.setX((int) startX);
        usernameField.setY((int) startY);
        passwordField.setX((int) startX);
        passwordField.setY((int) (startY + 60));
        codeField.setX((int) startX);
        codeField.setY((int) (startY + 120));
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            dragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void attemptLogin() {
        String username = usernameField.getValue().trim();
        String password = passwordField.getValue().trim();
        String hwid = HWIDUtils.getHWID();

        if (username.isEmpty() || password.isEmpty()) {
            statusMessage = "Please enter username and password";
            statusColor = new float[]{0.9f, 0.3f, 0.3f, 1f};
            return;
        }

        statusMessage = "Logging in...";
        statusColor = new float[]{0.9f, 0.7f, 0.2f, 1f};

        new Thread(() -> {
            AuthClient.AuthResponse response = AuthClient.login(username, password, hwid);

            if (response.success) {
                loggedIn = true;
                statusMessage = "Login successful!";
                statusColor = new float[]{0.3f, 0.8f, 0.3f, 1f};
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().setScreen(null);
                });
            } else {
                statusMessage = response.message;
                statusColor = new float[]{0.9f, 0.3f, 0.3f, 1f};
            }
        }).start();
    }

    private void attemptRegister() {
        String username = usernameField.getValue().trim();
        String password = passwordField.getValue().trim();
        String code = codeField.getValue().trim();
        String hwid = HWIDUtils.getHWID();

        if (username.isEmpty() || password.isEmpty()) {
            statusMessage = "Please enter username and password";
            statusColor = new float[]{0.9f, 0.3f, 0.3f, 1f};
            return;
        }

        if (code.isEmpty()) {
            statusMessage = "Please enter verification code";
            statusColor = new float[]{0.9f, 0.3f, 0.3f, 1f};
            return;
        }

        statusMessage = "Registering...";
        statusColor = new float[]{0.9f, 0.7f, 0.2f, 1f};

        new Thread(() -> {
            AuthClient.AuthResponse verifyResponse = AuthClient.verifyCode(username, code);
            if (!verifyResponse.success) {
                statusMessage = verifyResponse.message;
                statusColor = new float[]{0.9f, 0.3f, 0.3f, 1f};
                return;
            }

            AuthClient.AuthResponse response = AuthClient.register(username, password, hwid);
            if (response.success) {
                statusMessage = "Registration successful! Please login.";
                statusColor = new float[]{0.3f, 0.8f, 0.3f, 1f};
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                Minecraft.getInstance().execute(() -> {
                    isRegisterMode = false;
                    clearInputs();
                    updateFieldVisibility();
                });
            } else {
                statusMessage = response.message;
                statusColor = new float[]{0.9f, 0.3f, 0.3f, 1f};
            }
        }).start();
    }

    private void getVerificationCode() {
        String username = usernameField.getValue().trim();

        if (username.isEmpty()) {
            statusMessage = "Please enter username first";
            statusColor = new float[]{0.9f, 0.3f, 0.3f, 1f};
            return;
        }

        statusMessage = "Requesting verification code...";
        statusColor = new float[]{0.9f, 0.7f, 0.2f, 1f};

        new Thread(() -> {
            AuthClient.AuthResponse response = AuthClient.getCode(username);
            if (response.success) {
                statusMessage = "Verification code: " + response.code;
                statusColor = new float[]{0.3f, 0.8f, 0.3f, 1f};
            } else {
                statusMessage = response.message;
                statusColor = new float[]{0.9f, 0.3f, 0.3f, 1f};
            }
        }).start();
    }

    private void clearInputs() {
        usernameField.setValue("");
        passwordField.setValue("");
        codeField.setValue("");
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            return false; // Don't close on ESC
        }
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            // Cycle through fields
            if (usernameField.isFocused()) {
                this.setFocused(passwordField);
            } else if (passwordField.isFocused()) {
                if (isRegisterMode) {
                    this.setFocused(codeField);
                } else {
                    this.setFocused(usernameField);
                }
            } else if (codeField.isFocused()) {
                this.setFocused(usernameField);
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER) {
            if (isRegisterMode) {
                attemptRegister();
            } else {
                attemptLogin();
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void setFocused(EditBox field) {
        usernameField.setFocused(false);
        passwordField.setFocused(false);
        codeField.setFocused(false);
        field.setFocused(true);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void onClose() {
        super.onClose();
    }
}
