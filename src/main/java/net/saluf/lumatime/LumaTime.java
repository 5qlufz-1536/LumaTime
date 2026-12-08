package net.saluf.lumatime;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.MoonPhase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LumaTime implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("lumatime");
	public static final long MAX_TIME = 24000L;

	private static final int AUTO_SAVE_TICKS = 20 * 60 * 3;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("lumatime");
	private static final Path CONFIG_FILE = CONFIG_DIR.resolve("config.json");
	private static final MoonPhase[] MOON_PHASES_BY_INDEX = buildMoonPhasesByIndex();

	public static boolean timeEnabled = false;
	public static long time = 0L;

	public static boolean weatherEnabled = false;
	public static boolean rain = false;
	public static boolean snow = false;
	public static boolean thunder = false;

	public static boolean moonPhaseEnabled = false;
	public static int moonPhase = 0;
	public static KeyMapping menuBind;
	public static boolean menuToggleHandled;

	private static boolean configDirty = false;
	private int ticks = 0;

	private static MoonPhase[] buildMoonPhasesByIndex() {
		MoonPhase[] values = MoonPhase.values();
		MoonPhase[] byIndex = new MoonPhase[MoonPhase.COUNT];
		for (MoonPhase phase : values) {
			int idx = phase.index();
			if (idx >= 0 && idx < byIndex.length) {
				byIndex[idx] = phase;
			}
		}
		for (int i = 0; i < byIndex.length; i++) {
			if (byIndex[i] == null) {
				byIndex[i] = values[i % values.length];
			}
		}
		return byIndex;
	}

	public static MoonPhase getMoonPhase() {
		return MOON_PHASES_BY_INDEX[Math.floorMod(moonPhase, MOON_PHASES_BY_INDEX.length)];
	}

	public static long clampTime(long value) {
		return Math.clamp(value, 0L, MAX_TIME);
	}

	public static int clampMoonPhase(int value) {
		return Math.clamp(value, 0, MoonPhase.COUNT - 1);
	}

	public static void markConfigDirty() {
		configDirty = true;
	}

	private static KeyMapping registerKey(String translationKey, Category category) {
		KeyMapping mapping = new KeyMapping(
				translationKey,
				InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(),
				category);
		KeyMappingHelper.registerKeyMapping(mapping);
		return mapping;
	}

	@Override
	public void onInitializeClient() {
		loadConfig();

		Category bindCategory = Category.register(Identifier.fromNamespaceAndPath("lumatime", "lumatime"));
		menuBind = registerKey("key.lumatime.menu", bindCategory);
		KeyMapping toggleBind = registerKey("key.lumatime.toggle", bindCategory);
		KeyMapping toggleWeatherBind = registerKey("key.lumatime.toggleWeather", bindCategory);
		KeyMapping toggleRainBind = registerKey("key.lumatime.toggleRain", bindCategory);
		KeyMapping toggleSnowBind = registerKey("key.lumatime.toggleSnow", bindCategory);
		KeyMapping toggleThunderBind = registerKey("key.lumatime.toggleThunder", bindCategory);
		KeyMapping toggleMoonPhaseBind = registerKey("key.lumatime.toggleMoonPhase", bindCategory);
		KeyMapping cycleMoonPhaseBind = registerKey("key.lumatime.cycleMoonPhase", bindCategory);
		KeyMapping sunriseBind = registerKey("key.lumatime.sunrise", bindCategory);
		KeyMapping noonBind = registerKey("key.lumatime.noon", bindCategory);
		KeyMapping sunsetBind = registerKey("key.lumatime.sunset", bindCategory);
		KeyMapping midnightBind = registerKey("key.lumatime.midnight", bindCategory);

		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> saveConfigIfDirty());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ticks++;
			if (ticks >= AUTO_SAVE_TICKS) {
				ticks = 0;
				saveConfigIfDirty();
			}

			if (menuBind.consumeClick() && !menuToggleHandled) {
				if (client.gui.screen() instanceof TimeScreen timeScreen) {
					timeScreen.onClose();
				} else {
					client.gui.setScreen(new TimeScreen(null));
				}
			}
			menuToggleHandled = false;

			if (toggleBind.consumeClick()) {
				timeEnabled = !timeEnabled;
				configDirty = true;
			}

			if (toggleWeatherBind.consumeClick()) {
				weatherEnabled = !weatherEnabled;
				configDirty = true;
			}

			if (toggleRainBind.consumeClick()) {
				rain = !rain;
				if (rain) {
					snow = false;
				}
				configDirty = true;
			}

			if (toggleSnowBind.consumeClick()) {
				snow = !snow;
				if (snow) {
					rain = false;
				}
				configDirty = true;
			}

			if (toggleThunderBind.consumeClick()) {
				thunder = !thunder;
				configDirty = true;
			}

			if (toggleMoonPhaseBind.consumeClick()) {
				moonPhaseEnabled = !moonPhaseEnabled;
				configDirty = true;
			}

			if (cycleMoonPhaseBind.consumeClick()) {
				moonPhase = Math.floorMod(moonPhase + 1, MoonPhase.COUNT);
				configDirty = true;
			}

			if (sunriseBind.consumeClick()) {
				time = 0L;
				configDirty = true;
			}

			if (noonBind.consumeClick()) {
				time = 6000L;
				configDirty = true;
			}

			if (sunsetBind.consumeClick()) {
				time = 12000L;
				configDirty = true;
			}

			if (midnightBind.consumeClick()) {
				time = 18000L;
				configDirty = true;
			}
		});
	}

	static void loadConfig() {
		try {
			Files.createDirectories(CONFIG_DIR);
			if (!Files.exists(CONFIG_FILE)) {
				return;
			}

			String str = Files.readString(CONFIG_FILE);
			JsonElement parsed = JsonParser.parseString(str);
			if (!parsed.isJsonObject()) {
				LOGGER.warn("Config file is not a JSON object, ignoring: {}", CONFIG_FILE);
				return;
			}
			JsonObject jo = parsed.getAsJsonObject();

			if (jo.has("timeEnabled")) timeEnabled = jo.get("timeEnabled").getAsBoolean();
			if (jo.has("time")) time = clampTime(jo.get("time").getAsLong());
			if (jo.has("weatherEnabled")) weatherEnabled = jo.get("weatherEnabled").getAsBoolean();
			if (jo.has("rain")) rain = jo.get("rain").getAsBoolean();
			if (jo.has("snow")) snow = jo.get("snow").getAsBoolean();
			if (jo.has("thunder")) thunder = jo.get("thunder").getAsBoolean();
			if (jo.has("moonCycleEnabled")) moonPhaseEnabled = jo.get("moonCycleEnabled").getAsBoolean();
			if (jo.has("moonCycle")) moonPhase = clampMoonPhase(jo.get("moonCycle").getAsInt());
			if (snow) {
				rain = false;
			}
			configDirty = false;
		} catch (Exception e) {
			LOGGER.error("Failed to load config", e);
		}
	}

	static void saveConfigIfDirty() {
		if (configDirty) {
			saveConfig();
		}
	}

	static void saveConfig() {
		JsonObject jo = new JsonObject();

		jo.add("timeEnabled", new JsonPrimitive(timeEnabled));
		jo.add("time", new JsonPrimitive(time));
		jo.add("weatherEnabled", new JsonPrimitive(weatherEnabled));
		jo.add("rain", new JsonPrimitive(rain));
		jo.add("snow", new JsonPrimitive(snow));
		jo.add("thunder", new JsonPrimitive(thunder));
		jo.add("moonCycleEnabled", new JsonPrimitive(moonPhaseEnabled));
		jo.add("moonCycle", new JsonPrimitive(moonPhase));

		try {
			Files.createDirectories(CONFIG_DIR);
			Files.writeString(CONFIG_FILE, GSON.toJson(jo));
			configDirty = false;
		} catch (Exception e) {
			LOGGER.error("Failed to save config", e);
		}
	}
}
