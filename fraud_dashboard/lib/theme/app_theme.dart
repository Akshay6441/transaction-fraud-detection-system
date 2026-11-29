import 'package:flutter/material.dart';

class AppColors {
  static const brand = Color(0xFF4F46E5);
  static const navy = Color(0xFF111A33);
  static const success = Color(0xFF12805C);
  static const warning = Color(0xFFB45309);
  static const danger = Color(0xFFD13438);
  static const neutral = Color(0xFF64748B);
}

ThemeData buildAppTheme(Brightness brightness) {
  final dark = brightness == Brightness.dark;
  final scheme = ColorScheme.fromSeed(
    seedColor: AppColors.brand,
    brightness: brightness,
  ).copyWith(
    surface: dark ? const Color(0xFF161B2B) : Colors.white,
    outlineVariant: dark ? const Color(0xFF2A3248) : const Color(0xFFE3E8F2),
  );
  return ThemeData(
    useMaterial3: true,
    colorScheme: scheme,
    scaffoldBackgroundColor:
        dark ? const Color(0xFF0D111D) : const Color(0xFFF5F7FB),
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: scheme.surface,
      border: OutlineInputBorder(borderRadius: BorderRadius.circular(10)),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(10),
        borderSide: BorderSide(color: scheme.outlineVariant),
      ),
    ),
  );
}
