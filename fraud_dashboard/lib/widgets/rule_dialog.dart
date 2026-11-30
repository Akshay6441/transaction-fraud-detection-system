import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import 'common.dart';

/// Rules that can be replayed over past payments.
const _replayable = [
  'HIGH_AMOUNT',
  'VELOCITY',
  'AMOUNT_SPIKE',
  'NEW_DEVICE',
  'FOREIGN_COUNTRY',
  'MODEL_SCORE'
];

/// Edits a rule's limit. "Preview" shows the effect on recent payments before saving.
/// Returns the new limit, or null if cancelled.
class RuleDialog extends StatefulWidget {
  final ApiClient api;
  final FraudRule rule;
  const RuleDialog({super.key, required this.api, required this.rule});

  @override
  State<RuleDialog> createState() => _RuleDialogState();
}

class _RuleDialogState extends State<RuleDialog> {
  late String _text = plain(widget.rule.threshold);
  String? _result;
  bool _busy = false;

  double? get _value => double.tryParse(_text.trim());

  Future<void> _preview() async {
    final value = _value;
    if (value == null) {
      setState(() => _result = 'Enter a number');
      return;
    }
    setState(() => _busy = true);
    String result;
    try {
      final RulePreview p =
          await widget.api.previewRule(widget.rule.code, value);
      result = 'Of ${p.examined} payments in the last ${p.days} days, this rule '
          'would flag ${p.proposedFlagged} at the new limit and '
          '${p.currentFlagged} at the current one. This is an estimate.';
    } on ApiException catch (e) {
      result = e.message;
    }
    if (!mounted) return;
    setState(() {
      _busy = false;
      // The text may have changed while waiting; drop an outdated answer.
      _result = value == _value ? result : null;
    });
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: Text(widget.rule.name),
      content: SizedBox(
        width: 360,
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              TextFormField(
                initialValue: _text,
                autofocus: true,
                keyboardType:
                    const TextInputType.numberWithOptions(decimal: true),
                decoration: InputDecoration(
                    labelText: 'Limit',
                    helperText: widget.rule.description,
                    helperMaxLines: 3),
                onChanged: (v) => setState(() {
                  _text = v;
                  _result = null;
                }),
              ),
              const SizedBox(height: 12),
              if (_replayable.contains(widget.rule.code))
                OutlinedButton.icon(
                  onPressed: _busy ? null : _preview,
                  icon: const Icon(Icons.replay),
                  label: const Text('Preview effect'),
                ),
              if (_result != null)
                Padding(
                  padding: const EdgeInsets.only(top: 12),
                  child: Text(_result!),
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
            onPressed: () => Navigator.pop(context, _value),
            child: const Text('Save')),
      ],
    );
  }
}
