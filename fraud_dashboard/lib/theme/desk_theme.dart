import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

class DeskColors {
  static const paper = Color(0xFFE9E1CB);
  static const paperShadow = Color(0xFFDCD1AE);
  static const card = Color(0xFFF2ECD8);
  static const ink = Color(0xFF23211D);
  static const inkFaded = Color(0xFF6B6558);
  static const rule = Color(0xFFBBAF8E);
  static const brass = Color(0xFF8B6F3E);
  static const stampRed = Color(0xFFA13328);
  static const stampGreen = Color(0xFF3E6B4F);
}

class DeskType {
  static TextStyle display({double size = 22, Color? color}) =>
      GoogleFonts.specialElite(
        fontSize: size,
        color: color ?? DeskColors.ink,
        letterSpacing: 0.5,
      );

  static TextStyle mono({
    double size = 13,
    FontWeight weight = FontWeight.w400,
    Color? color,
  }) =>
      GoogleFonts.jetBrainsMono(
        fontSize: size,
        fontWeight: weight,
        color: color ?? DeskColors.ink,
        height: 1.4,
      );
}

ThemeData buildDeskTheme() {
  return ThemeData(
    scaffoldBackgroundColor: DeskColors.paper,
    fontFamily: GoogleFonts.jetBrainsMono().fontFamily,
    colorScheme: ColorScheme.fromSeed(
      seedColor: DeskColors.brass,
      brightness: Brightness.light,
    ),
    useMaterial3: true,
  );
}