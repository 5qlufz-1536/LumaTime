package net.saluf.lumatime;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.MoonPhase;

public class TimeScreen extends Screen {
	private static final int CLOCK_FRAMES = 64;
	private static final Identifier[] CLOCK_TEXTURES = createClockTextures();
	private static final Map<MoonPhase, Identifier> MOON_TEXTURES = createMoonTextures();
	private static final Identifier CHECKMARK_TEXTURE = Identifier.fromNamespaceAndPath("lumatime", "textures/gui/checkmark.png");
	private static final Identifier RAIN_TEXTURE = Identifier.fromNamespaceAndPath("lumatime", "textures/gui/rain.png");
	private static final Identifier SNOW_TEXTURE = Identifier.fromNamespaceAndPath("lumatime", "textures/gui/snow.png");
	private static final Identifier THUNDER_TEXTURE = Identifier.fromNamespaceAndPath("lumatime", "textures/gui/thunder.png");

	private static final int CHECKBOX_PADDING = 4;
	private static final int SCREEN_MARGIN = 8;
	private static final int RIGHT_COLUMN_OFFSET = 72;
	private static final int RIGHT_COLUMN_WIDTH = 128;
	private static final int LEFT_CHECKBOX_OVERHANG = 32 - CHECKBOX_PADDING;

	private final Screen parent;

	private StringWidget timePresetsText;
	private ButtonWithIcon sunriseButton;
	private ButtonWithIcon noonButton;
	private ButtonWithIcon sunsetButton;
	private ButtonWithIcon midnightButton;

	private StringWidget timeText;
	private SimpleSlider timeSlider;
	private CheckboxButton timeEnabledButton;

	private StringWidget moonPhaseText;
	private SimpleSlider moonPhaseSlider;
	private CheckboxButton moonPhaseEnabledButton;

	private StringWidget weatherText;
	private CheckboxButton weatherEnabledButton;
	private CheckboxButton rainButton;
	private CheckboxButton snowButton;
	private CheckboxButton thunderButton;

	private static Identifier[] createClockTextures() {
		Identifier[] textures = new Identifier[CLOCK_FRAMES];
		for (int i = 0; i < CLOCK_FRAMES; i++) {
			textures[i] = Identifier.parse(String.format(Locale.ROOT, "textures/item/clock_%02d.png", i));
		}
		return textures;
	}

	private static Map<MoonPhase, Identifier> createMoonTextures() {
		EnumMap<MoonPhase, Identifier> textures = new EnumMap<>(MoonPhase.class);
		for (MoonPhase phase : MoonPhase.values()) {
			textures.put(phase, Identifier.parse("textures/environment/celestial/moon/" + phase.getSerializedName() + ".png"));
		}
		return textures;
	}

	public TimeScreen(Screen parent) {
		super(Component.empty());
		this.parent = parent;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor context) {
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		if (LumaTime.menuBind.matches(input)) {
			return closeWithMenuBind();
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent input, boolean doubled) {
		if (LumaTime.menuBind.matchesMouse(input)) {
			return closeWithMenuBind();
		}
		return super.mouseClicked(input, doubled);
	}

	private boolean closeWithMenuBind() {
		LumaTime.menuToggleHandled = true;
		onClose();
		return true;
	}

	@Override
	protected void init() {
		int maxSliderWidth = Math.max(60, width - (SCREEN_MARGIN * 2) - LEFT_CHECKBOX_OVERHANG - RIGHT_COLUMN_OFFSET - RIGHT_COLUMN_WIDTH);
		int sliderWidth = Math.clamp(width / 4, 60, maxSliderWidth);
		int sliderX = (width - sliderWidth) / 2;
		int maxSliderX = width - SCREEN_MARGIN - sliderWidth - RIGHT_COLUMN_OFFSET - RIGHT_COLUMN_WIDTH;
		if (sliderX > maxSliderX) {
			sliderX = Math.max(SCREEN_MARGIN + LEFT_CHECKBOX_OVERHANG, maxSliderX);
		}
		int sliderY = Math.max(font.lineHeight + 4, height - 96);

		timeSlider = new SimpleSlider(0, LumaTime.MAX_TIME);
		timeSlider.setIValue(LumaTime.time);
		timeSlider.onValue = l -> {
			LumaTime.time = l;
			LumaTime.markConfigDirty();
		};
		timeSlider.setWidth(sliderWidth);
		timeSlider.setHeight(32);
		timeSlider.setPosition(sliderX, sliderY);

		timeText = new StringWidget(Component.translatable("lumatime.timeScreen.time"), font);
		timeText.setPosition(timeSlider.getX(), timeSlider.getY() - font.lineHeight);
		addRenderableWidget(timeText);

		timePresetsText = new StringWidget(Component.translatable("lumatime.timeScreen.timePresets"), font);
		timePresetsText.setPosition(timeSlider.getX() + timeSlider.getWidth() + RIGHT_COLUMN_OFFSET, timeText.getY());
		addRenderableWidget(timePresetsText);

		sunriseButton = new ButtonWithIcon(CLOCK_TEXTURES[48], 16,
				timePresetsText.getX(), timeSlider.getY(),
				32, 32,
				Component.translatable("key.lumatime.sunrise"), () -> {
					LumaTime.time = 0L;
					timeSlider.setIValue(0L);
					LumaTime.markConfigDirty();
				});
		noonButton = new ButtonWithIcon(CLOCK_TEXTURES[0], 16,
				sunriseButton.getX() + 32, sunriseButton.getY(),
				32, 32,
				Component.translatable("key.lumatime.noon"), () -> {
					LumaTime.time = 6000L;
					timeSlider.setIValue(6000L);
					LumaTime.markConfigDirty();
				});
		sunsetButton = new ButtonWithIcon(CLOCK_TEXTURES[16], 16,
				noonButton.getX() + 32, noonButton.getY(),
				32, 32,
				Component.translatable("key.lumatime.sunset"), () -> {
					LumaTime.time = 12000L;
					timeSlider.setIValue(12000L);
					LumaTime.markConfigDirty();
				});
		midnightButton = new ButtonWithIcon(CLOCK_TEXTURES[32], 16,
				sunsetButton.getX() + 32, sunsetButton.getY(),
				32, 32,
				Component.translatable("key.lumatime.midnight"), () -> {
					LumaTime.time = 18000L;
					timeSlider.setIValue(18000L);
					LumaTime.markConfigDirty();
				});

		addRenderableWidget(sunriseButton);
		addRenderableWidget(noonButton);
		addRenderableWidget(sunsetButton);
		addRenderableWidget(midnightButton);

		timeEnabledButton = new CheckboxButton(LumaTime.timeEnabled,
				CHECKMARK_TEXTURE, 16,
				timeSlider.getX() - 32 + CHECKBOX_PADDING, timeSlider.getY() + CHECKBOX_PADDING,
				32 - (CHECKBOX_PADDING * 2), 32 - (CHECKBOX_PADDING * 2),
				Component.translatable("key.lumatime.toggle"), b -> {
					LumaTime.timeEnabled = b;
					LumaTime.markConfigDirty();
				});
		addRenderableWidget(timeSlider);
		addRenderableWidget(timeEnabledButton);

		moonPhaseText = new StringWidget(Component.translatable("lumatime.timeScreen.moonPhase"), font);
		moonPhaseText.setPosition(timeSlider.getX(), timeSlider.getY() + timeSlider.getHeight());
		addRenderableWidget(moonPhaseText);

		moonPhaseSlider = new SimpleSlider(0, MoonPhase.COUNT - 1);
		moonPhaseSlider.setIValue(LumaTime.moonPhase);
		moonPhaseSlider.onValue = i -> {
			LumaTime.moonPhase = i.intValue();
			LumaTime.markConfigDirty();
		};
		moonPhaseSlider.setWidth(timeSlider.getWidth());
		moonPhaseSlider.setHeight(timeSlider.getHeight());
		moonPhaseSlider.setPosition(moonPhaseText.getX(), moonPhaseText.getY() + moonPhaseText.getHeight());

		moonPhaseEnabledButton = new CheckboxButton(LumaTime.moonPhaseEnabled,
				CHECKMARK_TEXTURE, 16,
				moonPhaseSlider.getX() - 32 + CHECKBOX_PADDING, moonPhaseSlider.getY() + CHECKBOX_PADDING,
				32 - (CHECKBOX_PADDING * 2), 32 - (CHECKBOX_PADDING * 2),
				Component.translatable("key.lumatime.toggleMoonPhase"), b -> {
					LumaTime.moonPhaseEnabled = b;
					LumaTime.markConfigDirty();
				});
		addRenderableWidget(moonPhaseSlider);
		addRenderableWidget(moonPhaseEnabledButton);

		weatherText = new StringWidget(Component.translatable("lumatime.timeScreen.weather"), font);
		int weatherX = moonPhaseSlider.getX() + moonPhaseSlider.getWidth() + RIGHT_COLUMN_OFFSET;
		weatherText.setPosition(weatherX, moonPhaseText.getY());
		addRenderableWidget(weatherText);

		rainButton = new CheckboxButton(LumaTime.rain,
				RAIN_TEXTURE, 16,
				weatherText.getX(), moonPhaseSlider.getY(),
				32, 32,
				Component.translatable("key.lumatime.toggleRain"), b -> {
					LumaTime.rain = b;
					if (b) {
						LumaTime.snow = false;
						snowButton.checked = false;
					}
					LumaTime.markConfigDirty();
				});

		snowButton = new CheckboxButton(LumaTime.snow,
				SNOW_TEXTURE, 32,
				rainButton.getX() + 32, rainButton.getY(),
				32, 32,
				Component.translatable("key.lumatime.toggleSnow"), b -> {
					LumaTime.snow = b;
					if (b) {
						LumaTime.rain = false;
						rainButton.checked = false;
					}
					LumaTime.markConfigDirty();
				});

		thunderButton = new CheckboxButton(LumaTime.thunder,
				THUNDER_TEXTURE, 16,
				snowButton.getX() + 32, snowButton.getY(),
				32, 32,
				Component.translatable("key.lumatime.toggleThunder"), b -> {
					LumaTime.thunder = b;
					LumaTime.markConfigDirty();
				});

		weatherEnabledButton = new CheckboxButton(LumaTime.weatherEnabled,
				CHECKMARK_TEXTURE, 16,
				rainButton.getX() - 32 + CHECKBOX_PADDING, rainButton.getY() + CHECKBOX_PADDING,
				32 - (CHECKBOX_PADDING * 2), 32 - (CHECKBOX_PADDING * 2),
				Component.translatable("key.lumatime.toggleWeather"), b -> {
					LumaTime.weatherEnabled = b;
					LumaTime.markConfigDirty();
				});

		addRenderableWidget(weatherEnabledButton);
		addRenderableWidget(rainButton);
		addRenderableWidget(snowButton);
		addRenderableWidget(thunderButton);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor context) {
		super.extractRenderState(context);

		int clockTexture = (int) (Math.floorMod(LumaTime.time - 6000L, LumaTime.MAX_TIME) * CLOCK_FRAMES / LumaTime.MAX_TIME);
		context.blit(GuiPipeline.TEXTURED,
				CLOCK_TEXTURES[clockTexture],
				timeSlider.getX() + timeSlider.getWidth(), timeSlider.getY(),
				0, 0, 32, 32, 16, 16, 16, 16);

		Identifier moonTexture = MOON_TEXTURES.get(LumaTime.getMoonPhase());
		if (moonTexture != null) {
			context.blit(GuiPipeline.TEXTURED,
					moonTexture,
					moonPhaseSlider.getX() + moonPhaseSlider.getWidth(), moonPhaseSlider.getY(),
					0, 0, 32, 32, 32, 32);
		}
	}

	public static class SimpleSlider extends AbstractSliderButton {
		private final long min;
		private final long max;
		private long iValue;
		public Consumer<Long> onValue;

		public SimpleSlider(long min, long max) {
			super(0, 0, 0, 0, Component.empty(), 0);
			this.min = min;
			this.max = max;
			updateMessage();
		}

		public void setIValue(long v) {
			long clamped = Math.clamp(v, min, max);
			iValue = clamped;
			value = (clamped - min) / (double) (max - min);
			updateMessage();
		}

		@Override
		public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
			if (!isMouseOver(mouseX, mouseY) || verticalAmount == 0) {
				return false;
			}

			long step = 1;
			long nextValue = Math.clamp(iValue + (verticalAmount > 0 ? step : -step), min, max);
			if (nextValue != iValue) {
				setIValue(nextValue);
				if (onValue != null) {
					onValue.accept(iValue);
				}
			}
			return true;
		}

		@Override
		protected void applyValue() {
			long nextValue = Math.clamp(Math.round(value * (max - min)) + min, min, max);
			iValue = nextValue;
			value = (nextValue - min) / (double) (max - min);
			updateMessage();
			if (onValue != null) {
				onValue.accept(iValue);
			}
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.literal(iValue + " / " + max));
		}
	}

	public static class ButtonWithIcon extends AbstractButton {
		private final Identifier texture;
		private final int texSize;
		private final Runnable onPressAction;

		protected ButtonWithIcon(Identifier texture, int texSize, int x, int y, int width, int height, Component message,
				Runnable onPress) {
			super(x, y, width, height, message);
			this.onPressAction = onPress;
			this.texSize = texSize;
			this.texture = texture;
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor context) {
			extractDefaultSprite(context);
			context.blit(GuiPipeline.TEXTURED, texture,
					getX() + (getWidth() / 4), getY() + (getHeight() / 4),
					0, 0,
					getWidth() / 2, getHeight() / 2,
					texSize, texSize,
					texSize, texSize);
		}

		@Override
		public void onPress(InputWithModifiers input) {
			onPressAction.run();
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput builder) {
			defaultButtonNarrationText(builder);
		}
	}

	public static class CheckboxButton extends AbstractButton {
		private final Identifier checkTexture;
		private final int texSize;
		public boolean checked;
		private final Action onPressAction;

		public interface Action {
			void onPress(boolean checked);
		}

		protected CheckboxButton(boolean checked, Identifier checkTexture, int texSize, int x, int y, int width,
				int height, Component message, Action onPress) {
			super(x, y, width, height, message);
			this.onPressAction = onPress;
			this.checkTexture = checkTexture;
			this.texSize = texSize;
			this.checked = checked;
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor context) {
			extractDefaultSprite(context);
			context.blit(GuiPipeline.TEXTURED, checkTexture,
					getX() + (getWidth() / 4), getY() + (getHeight() / 4),
					0, 0,
					getWidth() / 2, getHeight() / 2,
					texSize, texSize,
					texSize, texSize, ARGB.white(checked ? 1.0f : 0.1f));
		}

		@Override
		public void onPress(InputWithModifiers input) {
			checked = !checked;
			onPressAction.onPress(checked);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput builder) {
			defaultButtonNarrationText(builder);
		}
	}

	@Override
	public void onClose() {
		LumaTime.saveConfigIfDirty();
		minecraft.gui.setScreen(parent);
	}
}
