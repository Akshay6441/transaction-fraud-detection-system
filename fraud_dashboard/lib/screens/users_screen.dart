import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../widgets/common.dart';
import '../widgets/form_dialog.dart';

class UsersScreen extends StatefulWidget {
  final ApiClient api;
  const UsersScreen({super.key, required this.api});

  @override
  State<UsersScreen> createState() => _UsersScreenState();
}

class _UsersScreenState extends State<UsersScreen> {
  late Future<List<AppUser>> _users = widget.api.users();

  void _reload() => setState(() {
        _users = widget.api.users();
      });

  Future<void> _run(Future<void> Function() change, String done) async {
    try {
      await change();
      if (mounted) showMessage(context, done);
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
    if (mounted) _reload();
  }

  Future<void> _add(String role) async {
    final values = await askFor(
      context,
      title: 'Add ${role == 'ADMIN' ? 'administrator' : 'analyst'}',
      labels: ['Username', 'Password (8 or more characters)'],
      action: 'Add',
    );
    if (values == null || !mounted) return;
    await _run(
      () => widget.api.createUser(values[0].trim(), values[1], role),
      'User added',
    );
  }

  Future<void> _choose(AppUser user, String choice) async {
    if (choice == 'password') {
      final values = await askFor(
        context,
        title: 'Reset password for ${user.username}',
        labels: ['New password (8 or more characters)'],
      );
      if (values == null || !mounted) return;
      await _run(
        () => widget.api.updateUser(user.username, {'password': values[0]}),
        'Password reset',
      );
      return;
    }
    final changes = choice == 'role'
        ? {'role': user.role == 'ADMIN' ? 'ANALYST' : 'ADMIN'}
        : {'enabled': !user.enabled};
    await _run(
        () => widget.api.updateUser(user.username, changes), 'User updated');
  }

  @override
  Widget build(BuildContext context) {
    return PageBody(
      title: 'Users',
      subtitle: 'Who can sign in, and what they can do',
      children: [
        Wrap(
          spacing: 12,
          runSpacing: 8,
          children: [
            FilledButton.icon(
              onPressed: () => _add('ANALYST'),
              icon: const Icon(Icons.person_add_alt),
              label: const Text('Add analyst'),
            ),
            OutlinedButton.icon(
              onPressed: () => _add('ADMIN'),
              icon: const Icon(Icons.admin_panel_settings_outlined),
              label: const Text('Add administrator'),
            ),
          ],
        ),
        const SizedBox(height: 16),
        AsyncView<List<AppUser>>(
          future: _users,
          onRetry: _reload,
          builder: (users) => Panel(
            child: Column(
              children: [for (final user in users) _tile(user)],
            ),
          ),
        ),
      ],
    );
  }

  Widget _tile(AppUser user) {
    final self = user.username == widget.api.username;
    return ListTile(
      contentPadding: EdgeInsets.zero,
      leading: CircleAvatar(child: Text(user.username[0].toUpperCase())),
      title: Text(user.username, overflow: TextOverflow.ellipsis),
      subtitle: Text('${user.role == 'ADMIN' ? 'Administrator' : 'Analyst'}'
          '${user.enabled ? '' : ' \u00B7 Disabled'}'
          '${self ? ' \u00B7 You' : ''}'),
      trailing: self
          ? null
          : PopupMenuButton<String>(
              tooltip: 'Manage ${user.username}',
              onSelected: (choice) => _choose(user, choice),
              itemBuilder: (context) => [
                const PopupMenuItem(
                    value: 'password', child: Text('Reset password')),
                PopupMenuItem(
                    value: 'role',
                    child: Text(user.role == 'ADMIN'
                        ? 'Make analyst'
                        : 'Make administrator')),
                PopupMenuItem(
                    value: 'enabled',
                    child: Text(user.enabled ? 'Disable' : 'Enable')),
              ],
            ),
    );
  }
}
