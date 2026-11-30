import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../widgets/common.dart';
import '../widgets/form_dialog.dart';

class ScreeningScreen extends StatefulWidget {
  final ApiClient api;
  const ScreeningScreen({super.key, required this.api});

  @override
  State<ScreeningScreen> createState() => _ScreeningScreenState();
}

class _ScreeningScreenState extends State<ScreeningScreen> {
  late Future<List<ScreeningName>> _names = widget.api.screeningNames();

  void _reload() => setState(() {
        _names = widget.api.screeningNames();
      });

  Future<void> _add() async {
    final values = await askFor(
      context,
      title: 'Add names',
      labels: ['Names, separated by semicolons', 'Source of these names'],
      action: 'Add',
    );
    if (values == null || !mounted) return;
    final names = [
      for (final name in values[0].split(';'))
        if (name.trim().isNotEmpty) name.trim(),
    ];
    try {
      final added =
          await widget.api.addScreeningNames(names, values[1].trim());
      if (mounted) showMessage(context, '$added names added');
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
    if (mounted) _reload();
  }

  Future<void> _remove(ScreeningName item) async {
    if (!await confirm(context, 'Remove name?', item.name) || !mounted) return;
    try {
      await widget.api.removeScreeningName(item.id);
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
    if (mounted) _reload();
  }

  @override
  Widget build(BuildContext context) {
    final admin = widget.api.isAdmin;
    return PageBody(
      title: 'Screening list',
      subtitle: 'Names that send a payment to review. The starting names are '
          'invented samples, not an official sanctions list.',
      children: [
        if (admin)
          Align(
            alignment: Alignment.centerLeft,
            child: FilledButton.icon(
              onPressed: _add,
              icon: const Icon(Icons.add),
              label: const Text('Add names'),
            ),
          ),
        const SizedBox(height: 16),
        AsyncView<List<ScreeningName>>(
          future: _names,
          onRetry: _reload,
          builder: (names) => Panel(
            child: Column(
              children: [
                if (names.isEmpty) const Text('The list is empty.'),
                for (final item in names)
                  ListTile(
                    contentPadding: EdgeInsets.zero,
                    title: Text(item.name, overflow: TextOverflow.ellipsis),
                    subtitle: Text(item.source),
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
