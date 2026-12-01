import 'package:flutter/material.dart';
import 'screens/home_screen.dart';
import 'screens/login_screen.dart';
import 'services/api_client.dart';
import 'theme/app_theme.dart';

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
  ThemeMode _mode = ThemeMode.light;

  void _toggleTheme() => setState(() {
        _mode = _mode == ThemeMode.light ? ThemeMode.dark : ThemeMode.light;
      });

  @override
  Widget build(BuildContext context) {
    final api = _api;
    return MaterialApp(
      // A new key on sign-in or sign-out clears any pages left on the stack.
      key: ValueKey(api),
      title: 'Fraud Desk',
      debugShowCheckedModeBanner: false,
      theme: buildAppTheme(Brightness.light),
      darkTheme: buildAppTheme(Brightness.dark),
      themeMode: _mode,
      home: api == null
          ? LoginScreen(onSignedIn: (client) => setState(() => _api = client))
          : HomeScreen(
              api: api,
              onToggleTheme: _toggleTheme,
              onSignOut: () {
                api.signOut();
                setState(() => _api = null);
              },
            ),
    );
  }
}
