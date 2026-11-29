import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../widgets/common.dart';

class RulesScreen extends StatefulWidget {
  final ApiClient api;
  const RulesScreen({super.key, required this.api});

  @override
  State<RulesScreen> createState() => _RulesScreenState();
}

class _RulesScreenState extends State<RulesScreen> {
  late Future<List<FraudRule>> _rules = widget.api.rules();

  void _reload() => setState(() {
        _rules = widget.api.rules();
      });

  Future<void> _save(FraudRule rule, bool enabled, double threshold) async {
    try {
      await widget.api.updateRule(rule.code, enabled, threshold);
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
    if (mounted) _reload();
  }

  Future<void> _edit(FraudRule rule) async {
    var text = plain(rule.threshold);
    final value = await showDialog<double>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(rule.name),
        content: TextFormField(
          initialValue: text,
          autofocus: true,
          keyboardType: const TextInputType.numberWithOptions(decimal: true),
          decoration: InputDecoration(
              labelText: 'Limit', helperText: rule.description,
              helperMaxLines: 3),
          onChanged: (v) => text = v,
        ),
        actions: [
          TextButton(
              onPressed: () => Navigator.pop(context),
              child: const Text('Cancel')),
          FilledButton(
              onPressed: () =>
                  Navigator.pop(context, double.tryParse(text.trim())),
              child: const Text('Save')),
        ],
      ),
    );
    if (value != null && mounted) await _save(rule, rule.enabled, value);
  }

  @override
  Widget build(BuildContext context) {
    final admin = widget.api.isAdmin;
    return PageBody(
      title: 'Rules',
      subtitle: admin
          ? 'Changes apply to the next payment'
          : 'Only administrators can change rules',
      children: [
        AsyncView<List<FraudRule>>(
          future: _rules,
          onRetry: _reload,
          builder: (rules) => Column(
            children: [
              for (final rule in rules)
                Panel(
                  child: Row(
                    children: [
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(rule.name,
                                style: const TextStyle(
                                    fontWeight: FontWeight.w700)),
                            Text(rule.description),
                            const SizedBox(height: 8),
                            ActionChip(
                              avatar: admin
                                  ? const Icon(Icons.edit, size: 16)
                                  : null,
                              label: Text('Limit: ${plain(rule.threshold)}'),
                              onPressed: admin ? () => _edit(rule) : null,
                            ),
                          ],
                        ),
                      ),
                      Switch(
                        value: rule.enabled,
                        onChanged: admin
                            ? (on) => _save(rule, on, rule.threshold)
                            : null,
                      ),
                    ],
                  ),
                ),
            ],
          ),
        ),
      ],
    );
  }
}
