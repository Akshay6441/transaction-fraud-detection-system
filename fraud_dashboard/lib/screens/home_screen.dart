import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../theme/desk_theme.dart';
import 'cases_screen.dart';
import 'dashboard_screen.dart';
import 'new_transaction_screen.dart';

class HomeScreen extends StatefulWidget {
  final ApiClient api;
  final VoidCallback onSignOut;
  const HomeScreen({super.key, required this.api, required this.onSignOut});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _index = 0;
  int _refresh = 0;

  @override
  Widget build(BuildContext context) {
    final destinations = <(IconData, String)>[
      (Icons.bar_chart, 'Dashboard'),
      (Icons.folder_open, 'Cases'),
      if (widget.api.isAdmin) (Icons.add_card, 'New'),
    ];
    final key = ValueKey('$_index-$_refresh');
    final body = switch (_index) {
      0 => DashboardScreen(key: key, api: widget.api),
      1 => CasesScreen(key: key, api: widget.api),
      _ => NewTransactionScreen(key: key, api: widget.api),
    };
    final wide = MediaQuery.sizeOf(context).width >= 720;

    return Scaffold(
      appBar: AppBar(
        backgroundColor: DeskColors.paperShadow,
        title: Text('THE FRAUD DESK', style: DeskType.display(size: 20)),
        actions: [
          IconButton(
            tooltip: 'Refresh',
            icon: const Icon(Icons.refresh),
            onPressed: () => setState(() => _refresh++),
          ),
          IconButton(
            tooltip: 'Sign out ${widget.api.username}',
            icon: const Icon(Icons.logout),
            onPressed: widget.onSignOut,
          ),
        ],
      ),
      body: SafeArea(
        child: wide
            ? Row(
                children: [
                  NavigationRail(
                    backgroundColor: DeskColors.paper,
                    labelType: NavigationRailLabelType.all,
                    selectedIndex: _index,
                    onDestinationSelected: (i) => setState(() => _index = i),
                    destinations: [
                      for (final (icon, label) in destinations)
                        NavigationRailDestination(
                            icon: Icon(icon), label: Text(label)),
                    ],
                  ),
                  const VerticalDivider(width: 1),
                  Expanded(child: body),
                ],
              )
            : body,
      ),
      bottomNavigationBar: wide
          ? null
          : NavigationBar(
              selectedIndex: _index,
              onDestinationSelected: (i) => setState(() => _index = i),
              destinations: [
                for (final (icon, label) in destinations)
                  NavigationDestination(icon: Icon(icon), label: label),
              ],
            ),
    );
  }
}
