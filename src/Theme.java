import java.awt.Color;

/**
 * The look of each world: colours and what Scenery draws. Everything is drawn in code, so a new
 * look is one more line here (and a world in LevelDefinition that uses it).
 */
enum Theme {
	MEADOW("Meadow", c(108, 182, 238), c(206, 233, 250), c(150, 202, 118), c(84, 150, 72), c(112, 172, 84),
			c(76, 128, 60), c(255, 150, 30), false, Sky.CLOUDS, Far.HILLS, Prop.TREES, Light.SUN),
	BEACH("Beach", c(70, 170, 235), c(200, 236, 250), c(40, 140, 205), c(56, 132, 70), c(238, 214, 156),
			c(205, 175, 115), c(250, 95, 70), false, Sky.CLOUDS, Far.SEA, Prop.PALMS, Light.SUN),
	FOREST("Forest", c(120, 178, 205), c(206, 228, 218), c(80, 132, 98), c(34, 88, 56), c(88, 124, 62),
			c(58, 88, 42), c(255, 190, 40), false, Sky.CLOUDS, Far.HILLS, Prop.PINES, Light.SUN),
	DESERT("Desert", c(236, 170, 100), c(255, 228, 170), c(226, 176, 106), c(82, 140, 82), c(232, 192, 122),
			c(192, 146, 86), c(200, 60, 40), false, Sky.NONE, Far.DUNES, Prop.CACTI, Light.SUN),
	SNOW("Snow", c(150, 196, 236), c(234, 244, 252), c(222, 233, 246), c(52, 96, 92), c(246, 249, 253),
			c(176, 198, 222), c(40, 120, 220), false, Sky.SNOW, Far.MOUNTAINS, Prop.SNOWY_PINES, Light.SUN),
	SUNSET("Sunset", c(96, 64, 150), c(255, 150, 96), c(136, 76, 120), c(74, 44, 84), c(88, 58, 82),
			c(58, 38, 60), c(255, 196, 70), true, Sky.CLOUDS, Far.HILLS, Prop.TREES, Light.LOW_SUN),
	CITY("City", c(34, 44, 88), c(118, 98, 150), c(54, 60, 98), c(30, 30, 46), c(62, 62, 74), c(96, 96, 112),
			c(255, 205, 70), true, Sky.STARS, Far.CITY, Prop.LAMPS, Light.MOON),
	MOUNTAINS("Mountains", c(84, 146, 210), c(212, 232, 246), c(112, 130, 162), c(48, 90, 70), c(122, 142, 98),
			c(82, 98, 68), c(232, 84, 56), false, Sky.CLOUDS, Far.MOUNTAINS, Prop.PINES, Light.SUN),
	NIGHT("Night", c(10, 16, 42), c(42, 54, 96), c(30, 42, 74), c(14, 20, 40), c(26, 36, 58), c(70, 92, 140),
			c(110, 200, 255), true, Sky.STARS, Far.HILLS, Prop.TREES, Light.MOON),
	SPACE("Space", c(8, 4, 24), c(52, 20, 84), c(40, 24, 72), c(30, 18, 56), c(22, 10, 42), c(255, 60, 200),
			c(0, 230, 255), true, Sky.STARS, Far.HILLS, Prop.NONE, Light.PLANET);

	enum Sky { CLOUDS, STARS, SNOW, NONE }

	enum Far { HILLS, DUNES, SEA, MOUNTAINS, CITY }

	enum Prop { TREES, PINES, SNOWY_PINES, PALMS, CACTI, LAMPS, NONE }

	enum Light { SUN, LOW_SUN, MOON, PLANET }

	final String label;
	final Color skyTop;
	final Color skyBottom;
	/** Hills, sea, mountains or buildings far away. */
	final Color far;
	/** Trees, cacti and other things close by. */
	final Color near;
	final Color ground;
	final Color groundEdge;
	/** Highlight colour: the next key, selected buttons. */
	final Color accent;
	/** Dark themes draw the runner in white. */
	final boolean dark;
	final Sky sky;
	final Far farType;
	final Prop prop;
	final Light light;

	Theme(String label, Color skyTop, Color skyBottom, Color far, Color near, Color ground, Color groundEdge,
			Color accent, boolean dark, Sky sky, Far farType, Prop prop, Light light) {
		this.label = label;
		this.skyTop = skyTop;
		this.skyBottom = skyBottom;
		this.far = far;
		this.near = near;
		this.ground = ground;
		this.groundEdge = groundEdge;
		this.accent = accent;
		this.dark = dark;
		this.sky = sky;
		this.farType = farType;
		this.prop = prop;
		this.light = light;
	}

	private static Color c(int r, int g, int b) {
		return new Color(r, g, b);
	}
}
