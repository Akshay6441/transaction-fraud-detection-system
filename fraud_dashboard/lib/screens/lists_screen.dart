import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../theme/app_theme.dart';
import '../widgets/common.dart';

class ListsScreen extends StatefulWidget {
  final ApiClient api;
  const ListsScreen({super.key, required this.api});

  @override
  State<ListsScreen> createState() => _ListsScreenState();
}

class _ListsScreenState extends State<ListsScreen> {
  late Future<List<ListItem>> _items = widget.api.lists();

  void _reload() => setState(() {
        _items = widget.api.lists();
      });

  Future<void> _run(Future<void> Function() change) async {
    try {
      await change();
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
    if (mounted) _reload();
  }

  Future<void> _add(String listType) async {
    final entry = await showDialog<(String, String, String)>(
      context: context,
      builder: (context) => _AddDialog(listType),
    );
    if (entry == null || !mounted) return;
    final (subject, value, reason) = entry;
    await _run(() => widget.api.addToList(listType, subject, value, reason));
  }

  Future<void> _remove(ListItem item) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Remove from list?'),
        content: Text(item.value),
        actions: [
          TextButton(
              onPressed: () => Navigator.pop(context),
              child: const Text('Cancel')),
          FilledButton(
              onPressed: () => Navigator.pop(context, true),
              child: const Text('Remove')),
        ],
      ),
    );
    if (confirmed != true || !mounted) return;
    await _run(() => widget.api.removeFromList(item.id));
  }

  @override
  Widget build(BuildContext context) {
    final admin = widget.api.isAdmin;
    return PageBody(
      title: 'Allow and block lists',
      subtitle: 'Blocked payments are rejected and allowed ones skip the rules. '
          'Block wins if both match.',
      children: [
        if (admin)
          Wrap(
            spacing: 12,
            runSpacing: 8,
            children: [
              FilledButton.icon(
                onPressed: () => _add('BLOCK'),
                icon: const Icon(Icons.block),
                label: const Text('Block'),
              ),
              OutlinedButton.icon(
                onPressed: () => _add('ALLOW'),
                icon: const Icon(Icons.verified_user_outlined),
                label: const Text('Allow'),
              ),
            ],
          ),
        const SizedBox(height: 16),
        AsyncView<List<ListItem>>(
          future: _items,
          onRetry: _reload,
          builder: (items) => Panel(
            child: Column(
              children: [
                if (items.isEmpty) const Text('Both lists are empty.'),
                for (final item in items)
                  ListTile(
                    contentPadding: EdgeInsets.zero,
                    leading: item.listType == 'BLOCK'
                        ? const Icon(Icons.block, color: AppColors.danger)
                        : const Icon(Icons.verified_user_outlined,
                            color: AppColors.success),
                    title: Text(item.value, overflow: TextOverflow.ellipsis),
                    subtitle: Text([
                      '${titleCase(item.listType)} ${item.subjectType.toLowerCase()}',
                      'by ${item.createdBy}',
                      if (item.reason != null) item.reason!,
                    ].join(' \u00B7 ')),
                    trailing: admin
                        ? IconButton(
                            tooltip: 'Remove',
                            icon: const Icon(Icons.delete_outline),
                            onPressed: () => _remove(item),
                          )
                        : null,
                  ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}

/// Returns (subject type, value, reason).
class _AddDialog extends StatefulWidget {
  final String listType;
  const _AddDialog(this.listType);

  @override
  State<_AddDialog> createState() => _AddDialogState();
}

class _AddDialogState extends State<_AddDialog> {
  String _subject = 'CUSTOMER';
  String _value = '';
  String _reason = '';

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: Text('Add to ${widget.listType.toLowerCase()} list'),
      content: SizedBox(
        width: 360,
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              InputDecorator(
                decoration: const InputDecoration(labelText: 'Type'),
                child: DropdownButtonHideUnderline(
                  child: DropdownButton<String>(
                    value: _subject,
                    isExpanded: true,
                    isDense: true,
                    items: [
                      for (final type in ['CUSTOMER', 'DEVICE', 'MERCHANT'])
                        DropdownMenuItem(
                            value: type, child: Text(titleCase(type))),
                    ],
                    onChanged: (v) => setState(() => _subject = v!),
                  ),
                ),
              ),
              const SizedBox(height: 12),
              TextField(
                autofocus: true,
                maxLength: 100,
                decoration: const InputDecoration(
                    labelText: 'Customer ID, device ID or merchant name'),
                onChanged: (v) => _value = v,
              ),
              TextField(
                maxLength: 500,
                decoration:
                    const InputDecoration(labelText: 'Reason (optional)'),
                onChanged: (v) => _reason = v,
              ),
            ],
          ),
        ),
      ),
      actions: [
        TextButton(
            onPressed: () => Navigator.pop(context),
            child: const Text('Cancel')),
        FilledButton(
          onPressed: () {
            if (_value.trim().isEmpty) return;
            Navigator.pop(context, (_subject, _value.trim(), _reason.trim()));
          },
          child: const Text('Add'),
        ),
      ],
    );
  }
}
