package com.example.ui.theme

enum class KlyroVisualStyle(val title: String, val description: String) {
  ORION_EXPRESSIVE("Orion Expressive", "Organic tactile bento surfaces and expressive navigation"),
  NEOBRUTALISM("Neobrutalism", "Ink borders, paper surfaces and hard offset shadows"),
  SOFT_NEUMORPHISM("Soft Neumorphism", "Quiet stone surfaces with opposing tactile depth"),
  LIQUID_GLASS("Liquid Glass", "Frosted translucent panels with iridescent rims"),
  BOLD_POP_BENTO("Bold Pop Bento", "High-energy color-blocked panels on deep ink"),
  FLAT_EDITORIAL("Flat Editorial", "Warm sage, olive and precise flat geometry");

  companion object {
    // Backward-compatible aliases for previously persisted theme identifiers.
    val MINIMALISM: KlyroVisualStyle get() = ORION_EXPRESSIVE
    val GLASSMORPHISM: KlyroVisualStyle get() = LIQUID_GLASS
    val NEUMORPHISM: KlyroVisualStyle get() = SOFT_NEUMORPHISM
    val CLAYMORPHISM: KlyroVisualStyle get() = ORION_EXPRESSIVE
    val BENTO: KlyroVisualStyle get() = ORION_EXPRESSIVE
    val BRUTALISM: KlyroVisualStyle get() = NEOBRUTALISM
    val SKEUOMORPHISM: KlyroVisualStyle get() = SOFT_NEUMORPHISM
    val FLAT: KlyroVisualStyle get() = FLAT_EDITORIAL
    val AURORA: KlyroVisualStyle get() = LIQUID_GLASS
    val CYBERPUNK: KlyroVisualStyle get() = BOLD_POP_BENTO
  }
}

enum class KlyroColorMode(val title: String) {
  DARK("Dark"), LIGHT("Light"), AMOLED("Pure AMOLED")
}
