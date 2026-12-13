package com.example.ui.theme

enum class KlyroVisualStyle(val title: String, val description: String) {
  MINIMALISM("Minimalism", "Clean, quiet and focused"),
  GLASSMORPHISM("Glassmorphism", "Layered translucent surfaces"),
  NEUMORPHISM("Neumorphism", "Soft raised surfaces"),
  CLAYMORPHISM("Claymorphism", "Soft, rounded dimensional shapes"),
  BENTO("Bento Grid", "Structured modular panels"),
  BRUTALISM("Brutalism / Neo-brutalism", "Bold contrast and hard edges"),
  SKEUOMORPHISM("Skeuomorphism", "Tactile, material-inspired surfaces"),
  FLAT("Flat Design", "Simple colour and clear geometry"),
  AURORA("Aurora UI", "Subtle atmospheric gradients"),
  CYBERPUNK("Cyberpunk / Retro Futurism", "Neon accents and dark surfaces")
}

enum class KlyroColorMode(val title: String) {
  DARK("Dark"), LIGHT("Light"), AMOLED("AMOLED")
}
