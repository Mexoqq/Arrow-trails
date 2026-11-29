package com.example.arrowtrails;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class TrailScreen extends Screen {
    private static final String[] NAMES = {"Red", "Orange", "Yellow", "Green", "Cyan", "Blue", "Purple", "White"};
    private static final int[] COLORS = {0xFF0000, 0xFF8800, 0xFFFF00, 0x00FF00, 0x00FFFF, 0x0066FF, 0xAA00FF, 0xFFFFFF};

    private final Screen parent;
    private final TrailConfig config = ArrowTrailsClient.config;
    private TextFieldWidget hex;

    public TrailScreen(Screen parent) {
        super(Text.literal("Arrow Trails"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = 30;

        addDrawableChild(CyclingButtonWidget.onOffBuilder(config.enabled)
                .build(x, y, 200, 20, Text.literal("Mod enabled"), (button, value) -> config.enabled = value));

        // Preset colour buttons
        for (int i = 0; i < COLORS.length; i++) {
            int color = COLORS[i];
            addDrawableChild(ButtonWidget.builder(
                            Text.literal(NAMES[i]).styled(s -> s.withColor(color)),
                            button -> hex.setText(String.format("%06X", color)))
                    .dimensions(x + (i % 4) * 50, y + 24 + (i / 4) * 22, 50, 20)
                    .build());
        }

        // Any other colour as a hex code
        hex = new TextFieldWidget(textRenderer, x + 90, y + 70, 80, 18, Text.literal("Hex colour"));
        hex.setMaxLength(6);
        hex.setText(String.format("%06X", config.color));
        hex.setChangedListener(text -> {
            if (text.matches("[0-9a-fA-F]{6}")) config.color = Integer.parseInt(text, 16);
        });
        addDrawableChild(hex);

        addDrawableChild(new SliderWidget(x, y + 94, 200, 20, Text.empty(), (config.seconds - 1) / 59.0) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Line stays: " + config.seconds + " s"));
            }

            @Override
            protected void applyValue() {
                config.seconds = 1 + (int) Math.round(value * 59);
            }
        });

        addDrawableChild(CyclingButtonWidget.<TrailConfig.Filter>builder(f -> Text.literal(f.label))
                .values(TrailConfig.Filter.values())
                .initially(config.filter)
                .build(x, y + 118, 200, 20, Text.literal("Show"), (button, value) -> config.filter = value));

        addDrawableChild(new SliderWidget(x, y + 142, 200, 20, Text.empty(), (config.railgunSpeed - 3.2) / 3.3) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(Text.literal(String.format("Railgun = %.1f+ blocks/tick", config.railgunSpeed)));
            }

            @Override
            protected void applyValue() {
                config.railgunSpeed = Math.round((3.2 + value * 3.3) * 10) / 10.0;
            }
        });

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(x, y + 172, 200, 20)
                .build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, "Hex colour: #", width / 2 - 90, 105, 0xFFFFFFFF);
        context.fill(width / 2 + 76, 100, width / 2 + 94, 118, 0xFF000000 | config.color);
    }

    @Override
    public void close() {
        config.save();
        client.setScreen(parent);
    }
}
