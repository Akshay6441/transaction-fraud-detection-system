import 'package:flutter/material.dart';
import 'screens/home_screen.dart';
import 'screens/login_screen.dart';
import 'services/api_client.dart';
import 'theme/desk_theme.dart';

void main() {
  runApp(const FraudDeskApp());
}

class FraudDeskApp extends StatefulWidget {
  const FraudDeskApp({super.key});

  @override
  State<FraudDeskApp> createState() => _FraudDeskAppState();
}

class _FraudDeskAppState extends State<FraudDeskApp> {
  /// Held in memory only, so reloading the page signs the user out.
  ApiClient? _api;

  @override
  Widget build(BuildContext context) {
    final api = _api;
    return MaterialApp(
      // A new key on sign-in or sign-out clears any pages left on the stack.
      key: ValueKey(api),
      title: 'The Fraud Desk',
      debugShowCheckedModeBanner: false,
      theme: buildDeskTheme(),
      home: api == null
          ? LoginScreen(onSignedIn: (client) => setState(() => _api = client))
          : HomeScreen(api: api, onSignOut: () => setState(() => _api = null)),
    );
  }
}
