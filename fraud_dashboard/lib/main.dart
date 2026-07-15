import 'package:flutter/material.dart';
import 'screens/case_board_screen.dart';
import 'theme/desk_theme.dart';

void main() {
  runApp(const FraudDeskApp());
}

class FraudDeskApp extends StatelessWidget {
  const FraudDeskApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'The Fraud Desk',
      debugShowCheckedModeBanner: false,
      theme: buildDeskTheme(),
      home: const CaseBoardScreen(),
    );
  }
}