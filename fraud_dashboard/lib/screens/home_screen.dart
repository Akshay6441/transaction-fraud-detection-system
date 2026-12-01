import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../theme/app_theme.dart';
import '../widgets/common.dart';
import '../widgets/form_dialog.dart';
import 'alerts_screen.dart';
import 'audit_screen.dart';
import 'cases_screen.dart';
import 'dashboard_screen.dart';
import 'lists_screen.dart';
import 'model_screen.dart';
import 'new_transaction_screen.dart';
import 'rules_screen.dart';
import 'screening_screen.dart';
import 'users_screen.dart';

class HomeScreen extends StatefulWidget {
  final ApiClient api;
  final VoidCallback onSignOut;
  final VoidCallback onToggleTheme;
  const HomeScreen({
    super.key,
    required this.api,
    required this.onSignOut,
    required this.onToggleTheme,
  });

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _index = 0;
  int _refresh = 0;

  int _openAlerts = 0;

  @override
  void initState() {
    super.initState();
    _countAlerts();
  }

  Future<void> _countAlerts() async {
    try {
      final alerts = await widget.api.alerts();
      if (mounted) setState(() => _openAlerts = alerts.open);
    } on ApiException {
      // The count is a convenience; the Alerts page reports errors.
    }
  }

  void _select(int index) {
    setState(() => _index = index);
    _countAlerts();
  }

  Future<void> _changePassword() async {
    final values = await askFor(
      context,
      title: 'Change password',
      labels: ['Current password', 'New password (8 or more characters)'],
    );
    if (values == null || !mounted) return;
    try {
      await widget.api.changePassword(values[0], values[1]);
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
      return;
    }
    if (!mounted) return;
    await showDialog<void>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Password changed'),
        content: const Text('Sign in again with your new password.'),
        actions: [
          FilledButton(
              onPressed: () => Navigator.pop(context),
              child: const Text('OK')),
        ],
      ),
    );
    widget.onSignOut();
  }

  @override
  Widget build(BuildContext context) {
    final api = widget.api;
    final pages = <(IconData, String, Widget Function(Key))>[
      (
        Icons.dashboard_outlined,
        'Overview',
        (key) => DashboardScreen(
            key: key, api: api, onViewCases: () => _select(2))
      ),
      (
        Icons.notifications_none,
        'Alerts',
        (key) => AlertsScreen(key: key, api: api, onChanged: _countAlerts)
      ),
      (
        Icons.folder_open_outlined,
        'Cases',
        (key) => CasesScreen(key: key, api: api)
      ),
      (Icons.tune, 'Rules', (key) => RulesScreen(key: key, api: api)),
      (Icons.rule, 'Lists', (key) => ListsScreen(key: key, api: api)),
      (
        Icons.person_search_outlined,
        'Screening',
        (key) => ScreeningScreen(key: key, api: api)
      ),
      (
        Icons.psychology_outlined,
        'Model',
        (key) => ModelScreen(key: key, api: api)
      ),
      if (api.isAdmin) ...[
        (
          Icons.add_card_outlined,
          'New payment',
          (key) => NewTransactionScreen(key: key, api: api)
        ),
        (
          Icons.group_outlined,
          'Users',
          (key) => UsersScreen(key: key, api: api)
        ),
        (
          Icons.history,
          'Audit log',
          (key) => AuditScreen(key: key, api: api)
        ),
      ],
    ];
    final items = [for (final (icon, label, _) in pages) (icon, label)];
    final body = pages[_index].$3(ValueKey('$_index-$_refresh'));
    final wide = MediaQuery.sizeOf(context).width >= 860;
    final actions = [
      IconButton(
        tooltip: 'Refresh',
        icon: const Icon(Icons.refresh),
        onPressed: () {
          setState(() => _refresh++);
          _countAlerts();
        },
      ),
      IconButton(
        tooltip: 'Light or dark theme',
        icon: const Icon(Icons.brightness_6_outlined),
        onPressed: widget.onToggleTheme,
      ),
      if (!api.sso)
        IconButton(
          tooltip: 'Change password',
          icon: const Icon(Icons.key_outlined),
          onPressed: _changePassword,
        ),
      IconButton(
        tooltip: 'Sign out',
        icon: const Icon(Icons.logout),
        onPressed: widget.onSignOut,
      ),
    ];

    Widget sidebar(ValueChanged<int> onSelect) => _Sidebar(
          items: items,
          selected: _index,
          alerts: _openAlerts,
          onSelect: onSelect,
          username: widget.api.username,
          role: widget.api.isAdmin ? 'Administrator' : 'Analyst',
        );

    if (!wide) {
      return Scaffold(
        appBar: AppBar(title: const Text('Fraud Desk'), actions: actions),
        drawer: Builder(
          builder: (context) => Drawer(
            width: 232,
            child: SafeArea(
              child: sidebar((index) {
                Scaffold.of(context).closeDrawer();
                _select(index);
              }),
            ),
          ),
        ),
        body: body,
      );
    }
    return Scaffold(
      body: Row(
        children: [
          sidebar(_select),
          Expanded(
            child: Column(
              children: [
                Padding(
                  padding: const EdgeInsets.fromLTRB(16, 8, 16, 0),
                  child: Row(
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: actions),
                ),
                Expanded(child: body),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _Sidebar extends StatelessWidget {
  final List<(IconData, String)> items;
  final int selected;
  final int alerts;
  final ValueChanged<int> onSelect;
  final String username;
  final String role;

  const _Sidebar({
    required this.items,
    required this.selected,
    required this.alerts,
    required this.onSelect,
    required this.username,
    required this.role,
  });

  @override
  Widget build(BuildContext context) {
    return Material(
      color: AppColors.navy,
      child: SizedBox(
        width: 232,
        child: Column(
          children: [
            const Padding(
              padding: EdgeInsets.fromLTRB(20, 24, 20, 24),
              child: Row(children: [
                Icon(Icons.shield_outlined, color: Colors.white),
                SizedBox(width: 10),
                Expanded(
                  child: Text('Fraud Desk',
                      style: TextStyle(
                          color: Colors.white,
                          fontSize: 18,
                          fontWeight: FontWeight.w800)),
                ),
              ]),
            ),
            Expanded(
              child: ListView(
                padding: const EdgeInsets.symmetric(horizontal: 12),
                children: [
                  for (var i = 0; i < items.length; i++)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 4),
                      child: ListTile(
                        shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(10)),
                        selected: i == selected,
                        selectedTileColor: AppColors.brand,
                        selectedColor: Colors.white,
                        textColor: Colors.white70,
                        iconColor: Colors.white70,
                        leading: Icon(items[i].$1),
                        title: Text(items[i].$2),
                        trailing: items[i].$2 == 'Alerts' && alerts > 0
                            ? Badge(label: Text('$alerts'))
                            : null,
                        onTap: () => onSelect(i),
                      ),
                    ),
                ],
              ),
            ),
            ListTile(
              textColor: Colors.white,
              leading: CircleAvatar(
                  child: Text(username.isEmpty
                      ? '?'
                      : username[0].toUpperCase())),
              title: Text(username, overflow: TextOverflow.ellipsis),
              subtitle: Text(role,
                  style: const TextStyle(color: Colors.white60)),
            ),
            const SizedBox(height: 12),
          ],
        ),
      ),
    );
  }
}
