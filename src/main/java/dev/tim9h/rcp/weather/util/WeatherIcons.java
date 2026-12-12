package dev.tim9h.rcp.weather.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/**
 * Loads weather SVG icons. The path data is cached so that icons can be created
 * on the FX thread without touching the classloader or parsing the SVG again.
 */
public final class WeatherIcons {

	private static final Logger LOGGER = LogManager.getLogger(WeatherIcons.class);

	private static final Pattern SVG_PATH = Pattern.compile("<path[^>]* d=\"([^\"]+)\"");

	private static final List<String> RESOURCES = List.of("/images/weather/clear.svg", "/images/weather/cloud.svg",
			"/images/weather/drizzle.svg", "/images/weather/fog.svg", "/images/weather/humidity.svg",
			"/images/weather/precipitation.svg", "/images/weather/rain.svg", "/images/weather/snow.svg",
			"/images/weather/thunderstorm.svg", "/images/weather/wind.svg");

	private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

	private WeatherIcons() {
		// Utility class
	}

	/** Reads all weather icons into the cache; safe to call from any thread. */
	public static void preload() {
		RESOURCES.forEach(resource -> {
			try {
				pathContent(resource);
			} catch (IOException | RuntimeException e) {
				LOGGER.warn(() -> "Unable to preload icon: " + resource, e);
			}
		});
	}

	public static StackPane loadIcon(String resource, Label colorSource, double size) {
		try {
			var icon = new SVGPath();
			icon.setContent(pathContent(resource));
			icon.setScaleX(size / 24);
			icon.setScaleY(size / 24);
			icon.fillProperty().bind(colorSource.textFillProperty());
			var graphic = new StackPane(icon);
			graphic.setMinSize(size, size);
			graphic.setPrefSize(size, size);
			graphic.setMaxSize(size, size);
			return graphic;
		} catch (IOException | RuntimeException e) {
			LOGGER.error(() -> "Unable to load SVG icon: " + resource, e);
			return null;
		}
	}

	private static String pathContent(String resource) throws IOException {
		var cached = CACHE.get(resource);
		if (cached != null) {
			return cached;
		}
		try (var input = WeatherIcons.class.getResourceAsStream(resource)) {
			if (input == null) {
				throw new IOException("Missing SVG resource: " + resource);
			}
			var matcher = SVG_PATH.matcher(new String(input.readAllBytes(), StandardCharsets.UTF_8));
			if (!matcher.find()) {
				throw new IOException("Invalid SVG resource: " + resource);
			}
			CACHE.put(resource, matcher.group(1));
			return matcher.group(1);
		}
	}

}
