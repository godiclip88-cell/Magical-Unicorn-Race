package com.example.game.world

import com.example.game.model.GameCatalog
import com.example.game.model.TrackDef
import kotlin.math.PI

/**
 * Semantic identifier for each of the 10 distinct fantasy racing environments.
 */
enum class EnvironmentBiome(val trackId: String, val displayName: String) {
  ROYAL_GARDEN("royal_garden", "Royal Flower Garden"),
  RAINBOW_KINGDOM("rainbow_kingdom", "Rainbow Kingdom"),
  CLOUD_PALACE("cloud_palace", "Cloud Palace"),
  ENCHANTED_FOREST("enchanted_forest", "Enchanted Forest"),
  GOLDEN_DESERT("golden_desert", "Golden Desert"),
  CRYSTAL_ICE("crystal_ice", "Crystal Ice Kingdom"),
  CRYSTAL_OCEAN("crystal_ocean", "Crystal Ocean"),
  SAKURA_KINGDOM("sakura_kingdom", "Sakura Kingdom"),
  CELESTIAL_KINGDOM("celestial_kingdom", "Celestial Kingdom"),
  ROYAL_GRAND_ARENA("royal_grand_arena", "Royal Grand Arena")
}

enum class TrackSurfaceStyle {
  PETAL_PATH,
  RAINBOW_PRISM,
  MARBLE_SKY,
  MOSS_TRAIL,
  SANDSTONE_ROAD,
  FROST_LANE,
  CORAL_CAUSEWAY,
  STONE_GARDEN,
  STAR_BRIDGE,
  ARENA_TURF
}

enum class HeroLandmarkStyle {
  ROYAL_CASTLE,
  PRISM_CITADEL,
  SKY_PALACE,
  ANCIENT_SANCTUARY,
  SUN_TEMPLE,
  ICE_CITADEL,
  CORAL_PALACE,
  SAKURA_PAGODA,
  ASTRAL_OBSERVATORY,
  GRAND_COLOSSEUM
}

enum class GateStyle {
  ROSE_ARCH,
  RAINBOW_ARCH,
  SKY_COLONNADE,
  TIMBER_CANOPY,
  DESERT_PYLON,
  ICE_ARCH,
  CORAL_ARCH,
  TORII_GATE,
  STAR_PORTAL,
  ARENA_TRIUMPH
}

enum class HorizonSilhouetteStyle {
  ROLLING_HILLS,
  CRYSTAL_SPIRES,
  CLOUD_BANKS,
  DEEP_CANOPY,
  SAND_MOUNTAINS,
  GLACIER_PEAKS,
  COASTAL_CLIFFS,
  MISTY_PEAKS,
  NEBULA_ISLANDS,
  STADIUM_TIER
}

data class EnvironmentLighting(
  val sunDirX: Float,
  val sunDirY: Float,
  val sunDirZ: Float,
  val sunColor: Int,
  val ambientLowColor: Int,
  val ambientHighColor: Int,
  val rimColor: Int,
  val rimStrength: Float,
  val fogColor: Int,
  val fogDensity: Float,
  val saturation: Float = 1.10f,
  val warmth: Float = 0.0f
)

data class EnvironmentAtmosphere(
  val skyTopColor: Int,
  val skyMidColor: Int,
  val skyHorizonColor: Int,
  val sunElevationDeg: Float,
  val sunAzimuthDeg: Float,
  val sunScale: Float,
  val cloudColor: Int,
  val cloudTint: Int,
  val cloudDriftSpeed: Float,
  val showStars: Boolean,
  val starColor: Int,
  val petalColors: IntArray,
  val dustColor: Int,
  val shaftColor: Int,
  val shaftAlpha: Float,
  val waterEnabled: Boolean,
  val waterColor: Int,
  val waterDeepColor: Int,
  val waterY: Float
)

data class TrackSurfaceProfile(
  val halfWidth: Float = 7.6f,
  val curbWidth: Float = 0.9f,
  val curbHeight: Float = 0.24f,
  val embankmentDepth: Float = 3.2f,
  val trackBaseColor: Int,
  val trackEdgeColor: Int,
  val curbColor: Int,
  val borderColor: Int,
  val accentColor: Int,
  val groundColor: Int,
  val groundSecondaryColor: Int,
  val groundPeakColor: Int,
  val groundBaseY: Float,
  val terrainAmplitude: Float,
  val terrainFrequency: Float,
  val surfaceStyle: TrackSurfaceStyle
)

data class SceneryConfig(
  val heroLandmark: HeroLandmarkStyle,
  val gateStyle: GateStyle,
  val horizonStyle: HorizonSilhouetteStyle,
  val primaryAccentColor: Int,
  val secondaryAccentColor: Int,
  val structureColor: Int,
  val foliageColors: IntArray,
  val flowerColors: IntArray,
  val propDensityScale: Float = 1.0f,
  val hasBridges: Boolean = false,
  val hasFences: Boolean = false,
  val hasBanners: Boolean = false,
  val hasTrackLamps: Boolean = false
)

data class SplineCurveConfig(
  val freqX1: Float,
  val ampX1: Float,
  val freqX2: Float = 0f,
  val ampX2: Float = 0f,
  val useCosX2: Boolean = false,
  val baseY: Float = 0f,
  val freqY: Float = 3.0f,
  val ampY: Float = 4.0f
)

data class ShowcaseStageConfig(
  val podiumTopColor: Int,
  val podiumRimColor: Int,
  val meadowColor: Int,
  val propColorA: Int,
  val propColorB: Int
)

/**
 * Immutable configuration separating each track's artistic identity, lighting, atmosphere,
 * terrain profile, spline curve, and scenery composition from rendering code.
 */
data class EnvironmentDefinition(
  val biome: EnvironmentBiome,
  val trackId: String,
  val displayName: String,
  val lighting: EnvironmentLighting,
  val atmosphere: EnvironmentAtmosphere,
  val surface: TrackSurfaceProfile,
  val scenery: SceneryConfig,
  val spline: SplineCurveConfig,
  val showcase: ShowcaseStageConfig
) {
  /** Evaluates centerline (x, y) in track space for normalized progress t in [0, 1]. */
  fun evaluateSplineXY(t: Float): Pair<Float, Float> {
    val pi = PI.toFloat()
    val x1 = kotlin.math.sin(t * pi * spline.freqX1) * spline.ampX1
    val x2 = if (spline.ampX2 != 0f) {
      if (spline.useCosX2) kotlin.math.cos(t * pi * spline.freqX2) * spline.ampX2
      else kotlin.math.sin(t * pi * spline.freqX2) * spline.ampX2
    } else 0f
    val y = spline.baseY + kotlin.math.sin(t * pi * spline.freqY) * spline.ampY
    return Pair(x1 + x2, y)
  }
}

/**
 * Authoritative catalog of all 10 distinct fantasy racing environments.
 */
object EnvironmentCatalog {

  val royalGarden = EnvironmentDefinition(
    biome = EnvironmentBiome.ROYAL_GARDEN,
    trackId = "royal_garden",
    displayName = "Royal Flower Garden",
    lighting = EnvironmentLighting(
      sunDirX = 0.45f, sunDirY = 0.72f, sunDirZ = 0.42f,
      sunColor = 0xFFFFE6A6.toInt(),
      ambientLowColor = 0xFF5D7A5E.toInt(),
      ambientHighColor = 0xFFFFF4F0.toInt(),
      rimColor = 0xFFFFCBE0.toInt(),
      rimStrength = 0.42f,
      fogColor = 0xFFF7CBD8.toInt(),
      fogDensity = 0.0017f,
      saturation = 1.12f,
      warmth = 0.04f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF6FB9F2.toInt(),
      skyMidColor = 0xFFD9C7F5.toInt(),
      skyHorizonColor = 0xFFF9C0CE.toInt(),
      sunElevationDeg = 20f, sunAzimuthDeg = 12f, sunScale = 58f,
      cloudColor = 0xFFFFF7FA.toInt(), cloudTint = 0xFFFFD8E5.toInt(), cloudDriftSpeed = 0.6f,
      showStars = false, starColor = 0xFFFFFFFF.toInt(),
      petalColors = intArrayOf(0xFFFF9EC4.toInt(), 0xFFFFD1DC.toInt(), 0xFFFFE885.toInt()),
      dustColor = 0xFFEEDBC5.toInt(),
      shaftColor = 0xFFFFE6AE.toInt(), shaftAlpha = 0.14f,
      waterEnabled = true, waterColor = 0xFF6ED5E8.toInt(), waterDeepColor = 0xFF3999B8.toInt(), waterY = -5.4f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFF9DFEB.toInt(), trackEdgeColor = 0xFFFFF7FA.toInt(),
      curbColor = 0xFFFFF8F2.toInt(), borderColor = 0xFFF6D47C.toInt(),
      accentColor = 0xFFFF7EB3.toInt(),
      groundColor = 0xFF72C478.toInt(), groundSecondaryColor = 0xFF9AD98C.toInt(), groundPeakColor = 0xFF5CA66C.toInt(),
      groundBaseY = -4.2f, terrainAmplitude = 9.5f, terrainFrequency = 0.022f,
      surfaceStyle = TrackSurfaceStyle.PETAL_PATH
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.ROYAL_CASTLE,
      gateStyle = GateStyle.ROSE_ARCH,
      horizonStyle = HorizonSilhouetteStyle.ROLLING_HILLS,
      primaryAccentColor = 0xFFFF85B3.toInt(),
      secondaryAccentColor = 0xFFF6D47C.toInt(),
      structureColor = 0xFFFFF6EE.toInt(),
      foliageColors = intArrayOf(0xFF58BA6B.toInt(), 0xFF7BD17C.toInt(), 0xFFFFB5D0.toInt()),
      flowerColors = intArrayOf(0xFFFF70A6.toInt(), 0xFFFFD1DC.toInt(), 0xFFFFE066.toInt(), 0xFFCDB4FF.toInt()),
      hasBridges = true, hasFences = true, hasBanners = true
    ),
    spline = SplineCurveConfig(freqX1 = 5.0f, ampX1 = 44f, freqY = 3.0f, ampY = 4.0f),
    showcase = ShowcaseStageConfig(0xFFFFF8F0.toInt(), 0xFFF6D47C.toInt(), 0xFF83CE88.toInt(), 0xFFFF85B3.toInt(), 0xFFFFE066.toInt())
  )

  val rainbowKingdom = EnvironmentDefinition(
    biome = EnvironmentBiome.RAINBOW_KINGDOM,
    trackId = "rainbow_kingdom",
    displayName = "Rainbow Kingdom",
    lighting = EnvironmentLighting(
      sunDirX = 0.36f, sunDirY = 0.80f, sunDirZ = 0.36f,
      sunColor = 0xFFFFF3BA.toInt(),
      ambientLowColor = 0xFF7963A8.toInt(),
      ambientHighColor = 0xFFFFFFFF.toInt(),
      rimColor = 0xFF9BE7FF.toInt(),
      rimStrength = 0.50f,
      fogColor = 0xFFD9CCFF.toInt(),
      fogDensity = 0.0016f,
      saturation = 1.18f,
      warmth = 0.02f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF56B7F5.toInt(),
      skyMidColor = 0xFFAFA2FF.toInt(),
      skyHorizonColor = 0xFFF7BFE6.toInt(),
      sunElevationDeg = 24f, sunAzimuthDeg = -8f, sunScale = 54f,
      cloudColor = 0xFFFFFFFF.toInt(), cloudTint = 0xFFE6D9FF.toInt(), cloudDriftSpeed = 0.8f,
      showStars = true, starColor = 0xFFFFF9C4.toInt(),
      petalColors = intArrayOf(0xFFFF6B9D.toInt(), 0xFFFFE066.toInt(), 0xFF6EC6FF.toInt(), 0xFF7BE495.toInt()),
      dustColor = 0xFFEAD9FF.toInt(),
      shaftColor = 0xFFFFFFFF.toInt(), shaftAlpha = 0.16f,
      waterEnabled = true, waterColor = 0xFF73D8FF.toInt(), waterDeepColor = 0xFF6985F2.toInt(), waterY = -7.2f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFFFFFFF.toInt(), trackEdgeColor = 0xFFFFD8F0.toInt(),
      curbColor = 0xFFF4A4C7.toInt(), borderColor = 0xFF6EC6FF.toInt(),
      accentColor = 0xFF6EC6FF.toInt(),
      groundColor = 0xFF9E8BD9.toInt(), groundSecondaryColor = 0xFFB8A3ED.toInt(), groundPeakColor = 0xFFF4B6D6.toInt(),
      groundBaseY = -6.5f, terrainAmplitude = 12f, terrainFrequency = 0.024f,
      surfaceStyle = TrackSurfaceStyle.RAINBOW_PRISM
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.PRISM_CITADEL,
      gateStyle = GateStyle.RAINBOW_ARCH,
      horizonStyle = HorizonSilhouetteStyle.CRYSTAL_SPIRES,
      primaryAccentColor = 0xFF6EC6FF.toInt(),
      secondaryAccentColor = 0xFFFF80AB.toInt(),
      structureColor = 0xFFFCF7FF.toInt(),
      foliageColors = intArrayOf(0xFF7BE495.toInt(), 0xFF6EC6FF.toInt(), 0xFFFF9EC4.toInt()),
      flowerColors = intArrayOf(0xFFFF6B9D.toInt(), 0xFFFFB347.toInt(), 0xFF6EC6FF.toInt(), 0xFFA685E2.toInt()),
      hasBridges = true, hasTrackLamps = true
    ),
    spline = SplineCurveConfig(freqX1 = 6.0f, ampX1 = 54f, freqX2 = 3.0f, ampX2 = 18f, useCosX2 = true, freqY = 4.0f, ampY = 7.5f),
    showcase = ShowcaseStageConfig(0xFFFFF8FF.toInt(), 0xFF6EC6FF.toInt(), 0xFFA997E3.toInt(), 0xFFFF6B9D.toInt(), 0xFF7BE495.toInt())
  )

  val cloudPalace = EnvironmentDefinition(
    biome = EnvironmentBiome.CLOUD_PALACE,
    trackId = "cloud_palace",
    displayName = "Cloud Palace",
    lighting = EnvironmentLighting(
      sunDirX = 0.52f, sunDirY = 0.68f, sunDirZ = 0.32f,
      sunColor = 0xFFFFE1A0.toInt(),
      ambientLowColor = 0xFFC5A8E0.toInt(),
      ambientHighColor = 0xFFFFF9F5.toInt(),
      rimColor = 0xFFFFE2B8.toInt(),
      rimStrength = 0.54f,
      fogColor = 0xFFF3D8EA.toInt(),
      fogDensity = 0.0014f,
      saturation = 1.08f,
      warmth = 0.06f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF5D9CEB.toInt(),
      skyMidColor = 0xFFC5BDF5.toInt(),
      skyHorizonColor = 0xFFFFD0B8.toInt(),
      sunElevationDeg = 16f, sunAzimuthDeg = 18f, sunScale = 64f,
      cloudColor = 0xFFFFFBF8.toInt(), cloudTint = 0xFFFFD9C8.toInt(), cloudDriftSpeed = 1.3f,
      showStars = false, starColor = 0xFFFFF5D0.toInt(),
      petalColors = intArrayOf(0xFFFFF0F5.toInt(), 0xFFFFE29A.toInt(), 0xFFBDE6FF.toInt()),
      dustColor = 0xFFFFF2FA.toInt(),
      shaftColor = 0xFFFFDF9B.toInt(), shaftAlpha = 0.18f,
      waterEnabled = false, waterColor = 0xFFA8DDF5.toInt(), waterDeepColor = 0xFF8ABAE8.toInt(), waterY = -20f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFFFFBF4.toInt(), trackEdgeColor = 0xFFF6D47C.toInt(),
      curbColor = 0xFFA8DDF5.toInt(), borderColor = 0xFFF6D47C.toInt(),
      accentColor = 0xFFF6D47C.toInt(),
      groundColor = 0xFFFFECF6.toInt(), groundSecondaryColor = 0xFFE8EDFF.toInt(), groundPeakColor = 0xFFFFFFFF.toInt(),
      groundBaseY = -14.0f, terrainAmplitude = 10.5f, terrainFrequency = 0.018f,
      surfaceStyle = TrackSurfaceStyle.MARBLE_SKY
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.SKY_PALACE,
      gateStyle = GateStyle.SKY_COLONNADE,
      horizonStyle = HorizonSilhouetteStyle.CLOUD_BANKS,
      primaryAccentColor = 0xFFF6D47C.toInt(),
      secondaryAccentColor = 0xFFA8DDF5.toInt(),
      structureColor = 0xFFFFFCF8.toInt(),
      foliageColors = intArrayOf(0xFFFFE8F2.toInt(), 0xFFD9EDFF.toInt()),
      flowerColors = intArrayOf(0xFFF6D47C.toInt(), 0xFFF4A4C7.toInt()),
      hasBridges = true, hasBanners = true
    ),
    spline = SplineCurveConfig(freqX1 = 5.8f, ampX1 = 62f, baseY = 12f, freqY = 6.0f, ampY = 10.5f),
    showcase = ShowcaseStageConfig(0xFFFFFAF6.toInt(), 0xFFA8DDF5.toInt(), 0xFFF6E3F0.toInt(), 0xFFF6D47C.toInt(), 0xFFA8DDF5.toInt())
  )

  val enchantedForest = EnvironmentDefinition(
    biome = EnvironmentBiome.ENCHANTED_FOREST,
    trackId = "enchanted_forest",
    displayName = "Enchanted Forest",
    lighting = EnvironmentLighting(
      sunDirX = 0.30f, sunDirY = 0.85f, sunDirZ = 0.42f,
      sunColor = 0xFFFFF3B8.toInt(),
      ambientLowColor = 0xFF285745.toInt(),
      ambientHighColor = 0xFFCCEED0.toInt(),
      rimColor = 0xFF8CFFDF.toInt(),
      rimStrength = 0.46f,
      fogColor = 0xFFAEDEC5.toInt(),
      fogDensity = 0.0022f,
      saturation = 1.14f,
      warmth = -0.02f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF2C8E8E.toInt(),
      skyMidColor = 0xFF6CC4A8.toInt(),
      skyHorizonColor = 0xFFC5EBC4.toInt(),
      sunElevationDeg = 28f, sunAzimuthDeg = -14f, sunScale = 48f,
      cloudColor = 0xFFECFFF0.toInt(), cloudTint = 0xFFB0E2CA.toInt(), cloudDriftSpeed = 0.45f,
      showStars = false, starColor = 0xFF99FFE6.toInt(),
      petalColors = intArrayOf(0xFF7BFFCB.toInt(), 0xFFFFE57F.toInt(), 0xFFF4A4C7.toInt()),
      dustColor = 0xFFC8D9BA.toInt(),
      shaftColor = 0xFFD8FFBA.toInt(), shaftAlpha = 0.20f,
      waterEnabled = true, waterColor = 0xFF39BFA8.toInt(), waterDeepColor = 0xFF1E706A.toInt(), waterY = -5.6f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFE3EFD2.toInt(), trackEdgeColor = 0xFF88D9A8.toInt(),
      curbColor = 0xFF7E6651.toInt(), borderColor = 0xFF7BE8B2.toInt(),
      accentColor = 0xFFF4A4C7.toInt(),
      groundColor = 0xFF3E8458.toInt(), groundSecondaryColor = 0xFF56A669.toInt(), groundPeakColor = 0xFF2E6346.toInt(),
      groundBaseY = -4.2f, terrainAmplitude = 13f, terrainFrequency = 0.026f,
      surfaceStyle = TrackSurfaceStyle.MOSS_TRAIL
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.ANCIENT_SANCTUARY,
      gateStyle = GateStyle.TIMBER_CANOPY,
      horizonStyle = HorizonSilhouetteStyle.DEEP_CANOPY,
      primaryAccentColor = 0xFF66FFE0.toInt(),
      secondaryAccentColor = 0xFF9570D9.toInt(),
      structureColor = 0xFF7B5B4A.toInt(),
      foliageColors = intArrayOf(0xFF2F8A5B.toInt(), 0xFF47B074.toInt(), 0xFF7B68EE.toInt()),
      flowerColors = intArrayOf(0xFFFF85B3.toInt(), 0xFF66FFE0.toInt(), 0xFFD4B8FF.toInt()),
      propDensityScale = 1.15f, hasBridges = true, hasTrackLamps = true
    ),
    spline = SplineCurveConfig(freqX1 = 7.0f, ampX1 = 52f, freqX2 = 2.0f, ampX2 = 20f, freqY = 5.0f, ampY = 5.5f),
    showcase = ShowcaseStageConfig(0xFFEFF8E4.toInt(), 0xFF7BE8B2.toInt(), 0xFF4B9964.toInt(), 0xFF66FFE0.toInt(), 0xFFF4A4C7.toInt())
  )

  val goldenDesert = EnvironmentDefinition(
    biome = EnvironmentBiome.GOLDEN_DESERT,
    trackId = "golden_desert",
    displayName = "Golden Desert",
    lighting = EnvironmentLighting(
      sunDirX = 0.56f, sunDirY = 0.64f, sunDirZ = 0.28f,
      sunColor = 0xFFFFE599.toInt(),
      ambientLowColor = 0xFFAD6D42.toInt(),
      ambientHighColor = 0xFFFFF0C8.toInt(),
      rimColor = 0xFFFFC875.toInt(),
      rimStrength = 0.48f,
      fogColor = 0xFFF7D49E.toInt(),
      fogDensity = 0.0018f,
      saturation = 1.12f,
      warmth = 0.10f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF4A9BE8.toInt(),
      skyMidColor = 0xFF9ECAEF.toInt(),
      skyHorizonColor = 0xFFFFD38C.toInt(),
      sunElevationDeg = 18f, sunAzimuthDeg = 22f, sunScale = 66f,
      cloudColor = 0xFFFFF5DC.toInt(), cloudTint = 0xFFFFCFA0.toInt(), cloudDriftSpeed = 0.35f,
      showStars = false, starColor = 0xFFFFF0B0.toInt(),
      petalColors = intArrayOf(0xFFF6D47C.toInt(), 0xFFFFB74D.toInt(), 0xFFFFE0B2.toInt()),
      dustColor = 0xFFEAC58B.toInt(),
      shaftColor = 0xFFFFDE8A.toInt(), shaftAlpha = 0.16f,
      waterEnabled = false, waterColor = 0xFF4DD0E1.toInt(), waterDeepColor = 0xFF00838F.toInt(), waterY = -8f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFFFE6BA.toInt(), trackEdgeColor = 0xFFD99B52.toInt(),
      curbColor = 0xFFE5B468.toInt(), borderColor = 0xFFF6C453.toInt(),
      accentColor = 0xFFFF9E80.toInt(),
      groundColor = 0xFFE5B66C.toInt(), groundSecondaryColor = 0xFFF2D08C.toInt(), groundPeakColor = 0xFFC7854B.toInt(),
      groundBaseY = -4.0f, terrainAmplitude = 16f, terrainFrequency = 0.017f,
      surfaceStyle = TrackSurfaceStyle.SANDSTONE_ROAD
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.SUN_TEMPLE,
      gateStyle = GateStyle.DESERT_PYLON,
      horizonStyle = HorizonSilhouetteStyle.SAND_MOUNTAINS,
      primaryAccentColor = 0xFFF6C453.toInt(),
      secondaryAccentColor = 0xFFFF7043.toInt(),
      structureColor = 0xFFEAC58B.toInt(),
      foliageColors = intArrayOf(0xFF6DA651.toInt(), 0xFF8CC462.toInt()),
      flowerColors = intArrayOf(0xFFFF9E80.toInt(), 0xFFFFE066.toInt()),
      hasBanners = true
    ),
    spline = SplineCurveConfig(freqX1 = 4.5f, ampX1 = 64f, freqY = 7.0f, ampY = 6.2f),
    showcase = ShowcaseStageConfig(0xFFFFF0CF.toInt(), 0xFFF6C453.toInt(), 0xFFE3B872.toInt(), 0xFFFF9E80.toInt(), 0xFFF6C453.toInt())
  )

  val crystalIce = EnvironmentDefinition(
    biome = EnvironmentBiome.CRYSTAL_ICE,
    trackId = "crystal_ice",
    displayName = "Crystal Ice Kingdom",
    lighting = EnvironmentLighting(
      sunDirX = 0.40f, sunDirY = 0.78f, sunDirZ = 0.46f,
      sunColor = 0xFFFFFFFF.toInt(),
      ambientLowColor = 0xFF5D89B8.toInt(),
      ambientHighColor = 0xFFEFF9FF.toInt(),
      rimColor = 0xFF9BE7FF.toInt(),
      rimStrength = 0.56f,
      fogColor = 0xFFD4EEFF.toInt(),
      fogDensity = 0.0017f,
      saturation = 1.06f,
      warmth = -0.08f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF4F9BE8.toInt(),
      skyMidColor = 0xFF98D4FA.toInt(),
      skyHorizonColor = 0xFFE2F7FF.toInt(),
      sunElevationDeg = 22f, sunAzimuthDeg = -10f, sunScale = 52f,
      cloudColor = 0xFFF7FCFF.toInt(), cloudTint = 0xFFC5E8FF.toInt(), cloudDriftSpeed = 0.5f,
      showStars = true, starColor = 0xFFE0F7FA.toInt(),
      petalColors = intArrayOf(0xFFFFFFFF.toInt(), 0xFFB3E5FC.toInt(), 0xFFE1F5FE.toInt()),
      dustColor = 0xFFE3F6FF.toInt(),
      shaftColor = 0xFFD6F4FF.toInt(), shaftAlpha = 0.17f,
      waterEnabled = true, waterColor = 0xFF81D4FA.toInt(), waterDeepColor = 0xFF2980B9.toInt(), waterY = -6.0f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFCDEEFF.toInt(), trackEdgeColor = 0xFFFFFFFF.toInt(),
      curbColor = 0xFFEAF7FF.toInt(), borderColor = 0xFF64B5F6.toInt(),
      accentColor = 0xFF64B5F6.toInt(),
      groundColor = 0xFFE6F4FF.toInt(), groundSecondaryColor = 0xFFC0E3FF.toInt(), groundPeakColor = 0xFF86C5F4.toInt(),
      groundBaseY = -4.5f, terrainAmplitude = 17f, terrainFrequency = 0.025f,
      surfaceStyle = TrackSurfaceStyle.FROST_LANE
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.ICE_CITADEL,
      gateStyle = GateStyle.ICE_ARCH,
      horizonStyle = HorizonSilhouetteStyle.GLACIER_PEAKS,
      primaryAccentColor = 0xFF64B5F6.toInt(),
      secondaryAccentColor = 0xFFD4F4FF.toInt(),
      structureColor = 0xFFE6F7FF.toInt(),
      foliageColors = intArrayOf(0xFF9EE6FF.toInt(), 0xFFD9F7FF.toInt()),
      flowerColors = intArrayOf(0xFFFFFFFF.toInt(), 0xFF81D4FA.toInt()),
      hasBridges = true, hasTrackLamps = true
    ),
    spline = SplineCurveConfig(freqX1 = 6.5f, ampX1 = 58f, freqX2 = 4.0f, ampX2 = 14f, useCosX2 = true, freqY = 4.5f, ampY = 8.0f),
    showcase = ShowcaseStageConfig(0xFFF0FAFF.toInt(), 0xFF64B5F6.toInt(), 0xFFD8EEFF.toInt(), 0xFF81D4FA.toInt(), 0xFFFFFFFF.toInt())
  )

  val crystalOcean = EnvironmentDefinition(
    biome = EnvironmentBiome.CRYSTAL_OCEAN,
    trackId = "crystal_ocean",
    displayName = "Crystal Ocean",
    lighting = EnvironmentLighting(
      sunDirX = 0.34f, sunDirY = 0.84f, sunDirZ = 0.38f,
      sunColor = 0xFFD9FFF9.toInt(),
      ambientLowColor = 0xFF1A6B82.toInt(),
      ambientHighColor = 0xFFB8FAF5.toInt(),
      rimColor = 0xFF64FFDA.toInt(),
      rimStrength = 0.52f,
      fogColor = 0xFF62CCD4.toInt(),
      fogDensity = 0.0019f,
      saturation = 1.15f,
      warmth = -0.06f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF168AAD.toInt(),
      skyMidColor = 0xFF43C5D1.toInt(),
      skyHorizonColor = 0xFF9AF2EA.toInt(),
      sunElevationDeg = 25f, sunAzimuthDeg = 14f, sunScale = 56f,
      cloudColor = 0xFFE6FFF9.toInt(), cloudTint = 0xFF8EE5E2.toInt(), cloudDriftSpeed = 0.7f,
      showStars = false, starColor = 0xFFC4FFF9.toInt(),
      petalColors = intArrayOf(0xFF80DEEA.toInt(), 0xFF64FFDA.toInt(), 0xFFFF9EC4.toInt()),
      dustColor = 0xFFB2EBF2.toInt(),
      shaftColor = 0xFF9EF7F2.toInt(), shaftAlpha = 0.19f,
      waterEnabled = true, waterColor = 0xFF26C6DA.toInt(), waterDeepColor = 0xFF0E7490.toInt(), waterY = -2.2f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFD4F8F7.toInt(), trackEdgeColor = 0xFF64FFDA.toInt(),
      curbColor = 0xFFFFB2CE.toInt(), borderColor = 0xFF64FFDA.toInt(),
      accentColor = 0xFFFF9EC4.toInt(),
      groundColor = 0xFF1F92A6.toInt(), groundSecondaryColor = 0xFF39BAC4.toInt(), groundPeakColor = 0xFFE6D2AE.toInt(),
      groundBaseY = -6.2f, terrainAmplitude = 10f, terrainFrequency = 0.020f,
      surfaceStyle = TrackSurfaceStyle.CORAL_CAUSEWAY
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.CORAL_PALACE,
      gateStyle = GateStyle.CORAL_ARCH,
      horizonStyle = HorizonSilhouetteStyle.COASTAL_CLIFFS,
      primaryAccentColor = 0xFFFF8A80.toInt(),
      secondaryAccentColor = 0xFF64FFDA.toInt(),
      structureColor = 0xFFCCFBF7.toInt(),
      foliageColors = intArrayOf(0xFFFF8A80.toInt(), 0xFF26C6DA.toInt(), 0xFFFFB74D.toInt()),
      flowerColors = intArrayOf(0xFFFF9EC4.toInt(), 0xFF64FFDA.toInt()),
      hasBridges = true
    ),
    spline = SplineCurveConfig(freqX1 = 5.4f, ampX1 = 60f, freqY = 5.0f, ampY = 4.8f),
    showcase = ShowcaseStageConfig(0xFFE0FCFA.toInt(), 0xFF64FFDA.toInt(), 0xFF3DB6C4.toInt(), 0xFFFF8A80.toInt(), 0xFF64FFDA.toInt())
  )

  val sakuraKingdom = EnvironmentDefinition(
    biome = EnvironmentBiome.SAKURA_KINGDOM,
    trackId = "sakura_kingdom",
    displayName = "Sakura Kingdom",
    lighting = EnvironmentLighting(
      sunDirX = 0.48f, sunDirY = 0.70f, sunDirZ = 0.38f,
      sunColor = 0xFFFFE5BE.toInt(),
      ambientLowColor = 0xFF6F806B.toInt(),
      ambientHighColor = 0xFFFFEEF4.toInt(),
      rimColor = 0xFFFFC2D4.toInt(),
      rimStrength = 0.46f,
      fogColor = 0xFFFCD4E0.toInt(),
      fogDensity = 0.0017f,
      saturation = 1.13f,
      warmth = 0.05f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF88C4F5.toInt(),
      skyMidColor = 0xFFE5C8EC.toInt(),
      skyHorizonColor = 0xFFFFC8D8.toInt(),
      sunElevationDeg = 19f, sunAzimuthDeg = 10f, sunScale = 60f,
      cloudColor = 0xFFFFF5F8.toInt(), cloudTint = 0xFFFFCBD9.toInt(), cloudDriftSpeed = 0.65f,
      showStars = false, starColor = 0xFFFFF5F8.toInt(),
      petalColors = intArrayOf(0xFFFFB7C5.toInt(), 0xFFFFD6E0.toInt(), 0xFFFF8FAB.toInt()),
      dustColor = 0xFFF5D8E0.toInt(),
      shaftColor = 0xFFFFD8C8.toInt(), shaftAlpha = 0.14f,
      waterEnabled = true, waterColor = 0xFF7EC8E3.toInt(), waterDeepColor = 0xFF4A94B5.toInt(), waterY = -5.2f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFFFE8F0.toInt(), trackEdgeColor = 0xFFD9C7C7.toInt(),
      curbColor = 0xFFCB4335.toInt(), borderColor = 0xFFF48FB1.toInt(),
      accentColor = 0xFFE91E63.toInt(),
      groundColor = 0xFF89CE8E.toInt(), groundSecondaryColor = 0xFFAEE0A4.toInt(), groundPeakColor = 0xFFFFC8D8.toInt(),
      groundBaseY = -4.0f, terrainAmplitude = 11f, terrainFrequency = 0.022f,
      surfaceStyle = TrackSurfaceStyle.STONE_GARDEN
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.SAKURA_PAGODA,
      gateStyle = GateStyle.TORII_GATE,
      horizonStyle = HorizonSilhouetteStyle.MISTY_PEAKS,
      primaryAccentColor = 0xFFD93B3B.toInt(),
      secondaryAccentColor = 0xFFFFB7C5.toInt(),
      structureColor = 0xFF6B4249.toInt(),
      foliageColors = intArrayOf(0xFFFFB7C5.toInt(), 0xFFFFD6E0.toInt(), 0xFF7BC47F.toInt()),
      flowerColors = intArrayOf(0xFFFF8FAB.toInt(), 0xFFFFD6E0.toInt(), 0xFFFFF0F5.toInt()),
      propDensityScale = 1.1f, hasBridges = true, hasTrackLamps = true
    ),
    spline = SplineCurveConfig(freqX1 = 6.2f, ampX1 = 48f, freqY = 4.0f, ampY = 5.0f),
    showcase = ShowcaseStageConfig(0xFFFFF0F5.toInt(), 0xFFD93B3B.toInt(), 0xFF9AD49E.toInt(), 0xFFFFB7C5.toInt(), 0xFFFF7043.toInt())
  )

  val celestialKingdom = EnvironmentDefinition(
    biome = EnvironmentBiome.CELESTIAL_KINGDOM,
    trackId = "celestial_kingdom",
    displayName = "Celestial Kingdom",
    lighting = EnvironmentLighting(
      sunDirX = 0.38f, sunDirY = 0.76f, sunDirZ = 0.44f,
      sunColor = 0xFFFFF0A6.toInt(),
      ambientLowColor = 0xFF4A3D82.toInt(),
      ambientHighColor = 0xFFF2DEFF.toInt(),
      rimColor = 0xFFF6D47C.toInt(),
      rimStrength = 0.58f,
      fogColor = 0xFFCFA6EB.toInt(),
      fogDensity = 0.0014f,
      saturation = 1.16f,
      warmth = 0.04f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF2D3999.toInt(),
      skyMidColor = 0xFF7868D6.toInt(),
      skyHorizonColor = 0xFFF5A6DC.toInt(),
      sunElevationDeg = 21f, sunAzimuthDeg = -16f, sunScale = 62f,
      cloudColor = 0xFFEAD4FF.toInt(), cloudTint = 0xFFF7B8E4.toInt(), cloudDriftSpeed = 0.9f,
      showStars = true, starColor = 0xFFFFF0A6.toInt(),
      petalColors = intArrayOf(0xFFFFE066.toInt(), 0xFFD1B3FF.toInt(), 0xFFFFA8E2.toInt()),
      dustColor = 0xFFE3D1FF.toInt(),
      shaftColor = 0xFFFFE89E.toInt(), shaftAlpha = 0.17f,
      waterEnabled = false, waterColor = 0xFF9570D9.toInt(), waterDeepColor = 0xFF4A3D82.toInt(), waterY = -22f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFFBF5FF.toInt(), trackEdgeColor = 0xFFF6D47C.toInt(),
      curbColor = 0xFF9570D9.toInt(), borderColor = 0xFFF6D47C.toInt(),
      accentColor = 0xFFFFE066.toInt(),
      groundColor = 0xFFB09BE8.toInt(), groundSecondaryColor = 0xFFD4B8FF.toInt(), groundPeakColor = 0xFFF6D47C.toInt(),
      groundBaseY = -14.5f, terrainAmplitude = 13f, terrainFrequency = 0.019f,
      surfaceStyle = TrackSurfaceStyle.STAR_BRIDGE
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.ASTRAL_OBSERVATORY,
      gateStyle = GateStyle.STAR_PORTAL,
      horizonStyle = HorizonSilhouetteStyle.NEBULA_ISLANDS,
      primaryAccentColor = 0xFFF6D47C.toInt(),
      secondaryAccentColor = 0xFFD1B3FF.toInt(),
      structureColor = 0xFFF7EDFF.toInt(),
      foliageColors = intArrayOf(0xFFD1B3FF.toInt(), 0xFFF6D47C.toInt()),
      flowerColors = intArrayOf(0xFFFFE066.toInt(), 0xFFA8DDF5.toInt()),
      hasBridges = true, hasTrackLamps = true
    ),
    spline = SplineCurveConfig(freqX1 = 7.4f, ampX1 = 66f, freqX2 = 3.0f, ampX2 = 18f, useCosX2 = true, baseY = 14f, freqY = 5.5f, ampY = 11.5f),
    showcase = ShowcaseStageConfig(0xFFFBF5FF.toInt(), 0xFFF6D47C.toInt(), 0xFFB7A3EC.toInt(), 0xFFFFE066.toInt(), 0xFFD1B3FF.toInt())
  )

  val royalGrandArena = EnvironmentDefinition(
    biome = EnvironmentBiome.ROYAL_GRAND_ARENA,
    trackId = "royal_grand_arena",
    displayName = "Royal Grand Arena",
    lighting = EnvironmentLighting(
      sunDirX = 0.44f, sunDirY = 0.76f, sunDirZ = 0.44f,
      sunColor = 0xFFFFE8A6.toInt(),
      ambientLowColor = 0xFF665A7D.toInt(),
      ambientHighColor = 0xFFFFF4EE.toInt(),
      rimColor = 0xFFFFD8A6.toInt(),
      rimStrength = 0.48f,
      fogColor = 0xFFEBC2DF.toInt(),
      fogDensity = 0.0015f,
      saturation = 1.14f,
      warmth = 0.05f
    ),
    atmosphere = EnvironmentAtmosphere(
      skyTopColor = 0xFF6259C9.toInt(),
      skyMidColor = 0xFFB888E0.toInt(),
      skyHorizonColor = 0xFFF6A8C8.toInt(),
      sunElevationDeg = 20f, sunAzimuthDeg = 8f, sunScale = 58f,
      cloudColor = 0xFFFFF2F7.toInt(), cloudTint = 0xFFF5B8D2.toInt(), cloudDriftSpeed = 0.55f,
      showStars = true, starColor = 0xFFFFE89E.toInt(),
      petalColors = intArrayOf(0xFFF6D47C.toInt(), 0xFFF4A4C7.toInt(), 0xFF9570D9.toInt()),
      dustColor = 0xFFF0DFCE.toInt(),
      shaftColor = 0xFFFFE59E.toInt(), shaftAlpha = 0.16f,
      waterEnabled = false, waterColor = 0xFF7EC8E3.toInt(), waterDeepColor = 0xFF4A94B5.toInt(), waterY = -8f
    ),
    surface = TrackSurfaceProfile(
      trackBaseColor = 0xFFFFF2E2.toInt(), trackEdgeColor = 0xFF9570D9.toInt(),
      curbColor = 0xFFF6D47C.toInt(), borderColor = 0xFFF6D47C.toInt(),
      accentColor = 0xFF9570D9.toInt(),
      groundColor = 0xFF6DBA74.toInt(), groundSecondaryColor = 0xFF8CD188.toInt(), groundPeakColor = 0xFFF5E6D6.toInt(),
      groundBaseY = -3.8f, terrainAmplitude = 4.5f, terrainFrequency = 0.015f,
      surfaceStyle = TrackSurfaceStyle.ARENA_TURF
    ),
    scenery = SceneryConfig(
      heroLandmark = HeroLandmarkStyle.GRAND_COLOSSEUM,
      gateStyle = GateStyle.ARENA_TRIUMPH,
      horizonStyle = HorizonSilhouetteStyle.STADIUM_TIER,
      primaryAccentColor = 0xFF9570D9.toInt(),
      secondaryAccentColor = 0xFFF4A4C7.toInt(),
      structureColor = 0xFFFFF4E6.toInt(),
      foliageColors = intArrayOf(0xFF6DBA74.toInt(), 0xFF9570D9.toInt()),
      flowerColors = intArrayOf(0xFFF6D47C.toInt(), 0xFFF4A4C7.toInt()),
      hasFences = true, hasBanners = true, hasTrackLamps = true
    ),
    spline = SplineCurveConfig(freqX1 = 8.0f, ampX1 = 58f, freqY = 4.0f, ampY = 4.2f),
    showcase = ShowcaseStageConfig(0xFFFFF4E6.toInt(), 0xFFF6D47C.toInt(), 0xFF75C27D.toInt(), 0xFF9570D9.toInt(), 0xFFF6D47C.toInt())
  )

  val all: List<EnvironmentDefinition> = listOf(
    royalGarden,
    rainbowKingdom,
    cloudPalace,
    enchantedForest,
    goldenDesert,
    crystalIce,
    crystalOcean,
    sakuraKingdom,
    celestialKingdom,
    royalGrandArena
  )

  private val byId: Map<String, EnvironmentDefinition> = all.associateBy { it.trackId }

  fun forTrackId(trackId: String): EnvironmentDefinition = byId[trackId] ?: royalGarden

  fun forTrack(trackDef: TrackDef): EnvironmentDefinition = forTrackId(trackDef.id)

  fun validateAllAgainstCatalog(): Boolean {
    if (all.size != GameCatalog.tracks.size) return false
    return GameCatalog.tracks.all { t -> byId.containsKey(t.id) }
  }
}
