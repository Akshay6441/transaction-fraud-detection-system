import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import 'common.dart';

const _fields = {
  'AMOUNT': 'Amount (INR)',
  'HOUR': 'Hour of day, 0-23',
  'RECENT_COUNT': 'Payments in last 10 minutes',
  'AMOUNT_RATIO': 'Times the usual amount',
  'NEW_DEVICE': 'New device',
  'COUNTRY': 'Country code',
  'CATEGORY': 'Category',
  'MERCHANT': 'Merchant name',
  'CUSTOMER': 'Customer ID',
  'EMAIL_DOMAIN': 'Email domain',
  'IP_ADDRESS': 'IP address',
  'SHARED_USERS': 'Other customers sharing details',
};
const _numeric = [
  'AMOUNT',
  'HOUR',
  'RECENT_COUNT',
  'AMOUNT_RATIO',
  'SHARED_USERS'
];
const _yesNo = ['NEW_DEVICE'];
const _operators = {
  'GT': 'is more than',
  'GTE': 'is at least',
  'LT': 'is less than',
  'LTE': 'is at most',
  'EQ': 'is',
  'NEQ': 'is not',
  'CONTAINS': 'contains',
};

Map<String, String> _operatorsFor(String field) {
  final allowed = _numeric.contains(field)
      ? ['GT', 'GTE', 'LT', 'LTE', 'EQ', 'NEQ']
      : _yesNo.contains(field)
          ? ['EQ', 'NEQ']
          : ['EQ', 'NEQ', 'CONTAINS'];
  return {for (final o in allowed) o: _operators[o]!};
}

String describeCondition(RuleCondition c) =>
    '${_fields[c.field] ?? c.field} ${_operators[c.operator] ?? c.operator} ${c.value}';

/// Rules the team writes themselves.
class CustomRulesPanel extends StatefulWidget {
  final ApiClient api;
  const CustomRulesPanel({super.key, required this.api});

  @override
  State<CustomRulesPanel> createState() => _CustomRulesPanelState();
}

class _CustomRulesPanelState extends State<CustomRulesPanel> {
  late Future<List<CustomRule>> _rules = widget.api.customRules();

  void _reload() => setState(() {
        _rules = widget.api.customRules();
      });

  Future<void> _run(Future<void> Function() change) async {
    try {
      await change();
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
    if (mounted) _reload();
  }

  Future<void> _add() async {
    await showDialog<void>(
      context: context,
      builder: (context) => _RuleBuilder(widget.api),
    );
    if (mounted) _reload();
  }

  Future<void> _delete(CustomRule rule) async {
    if (!await confirm(context, 'Delete rule?', rule.name) || !mounted) return;
    await _run(() => widget.api.deleteCustomRule(rule.id));
  }

  @override
  Widget build(BuildContext context) {
    final admin = widget.api.isAdmin;
    return Panel(
      title: 'Your rules',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          AsyncView<List<CustomRule>>(
            future: _rules,
            onRetry: _reload,
            builder: (rules) => Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (rules.isEmpty) const Text('No rules of your own yet.'),
                for (final rule in rules)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 12),
                    child: Row(
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(rule.name,
                                  style: const TextStyle(
                                      fontWeight: FontWeight.w700)),
                              Text('${rule.action == 'REJECT' ? 'Reject' : 'Review'} when '
                                  '${rule.conditions.map(describeCondition).join(' and ')}'),
                            ],
                          ),
                        ),
                        Switch(
                          value: rule.enabled,
                          onChanged: admin
                              ? (on) => _run(() =>
                                  widget.api.enableCustomRule(rule.id, on))
                              : null,
                        ),
                        if (admin)
                          IconButton(
                            tooltip: 'Delete rule',
                            icon: const Icon(Icons.delete_outline),
                            onPressed: () => _delete(rule),
                          ),
                      ],
                    ),
                  ),
              ],
            ),
          ),
          if (admin)
            FilledButton.icon(
              onPressed: _add,
              icon: const Icon(Icons.add),
              label: const Text('Create rule'),
            ),
        ],
      ),
    );
  }
}

class _Draft {
  String field = 'AMOUNT';
  String operator = 'GT';
  String value = '';
}

class _RuleBuilder extends StatefulWidget {
  final ApiClient api;
  const _RuleBuilder(this.api);

  @override
  State<_RuleBuilder> createState() => _RuleBuilderState();
}

class _RuleBuilderState extends State<_RuleBuilder> {
  final List<_Draft> _drafts = [_Draft()];
  String _name = '';
  String _action = 'REVIEW';
  String? _error;
  bool _busy = false;

  Future<void> _save() async {
    if (_name.trim().isEmpty || _drafts.any((d) => d.value.trim().isEmpty)) {
      setState(() => _error = 'Enter a name and every value');
      return;
    }
    setState(() => _busy = true);
    try {
      await widget.api.addCustomRule(_name.trim(), _action, [
        for (final d in _drafts)
          RuleCondition(d.field, d.operator, d.value.trim()),
      ]);
      if (mounted) Navigator.pop(context);
    } on ApiException catch (e) {
      if (mounted) {
        setState(() {
          _busy = false;
          _error = e.message;
        });
      }
    }
  }

  Widget _condition(int index) {
    final draft = _drafts[index];
    return Column(
      key: ObjectKey(draft),
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        const Divider(height: 24),
        Choice(
          label: index == 0 ? 'When' : 'And',
          value: draft.field,
          options: _fields,
          onChanged: (v) => setState(() {
            draft.field = v;
            draft.operator = _operatorsFor(v).keys.first;
            draft.value = _yesNo.contains(v) ? 'true' : '';
          }),
        ),
        Choice(
          label: 'Comparison',
          value: draft.operator,
          options: _operatorsFor(draft.field),
          onChanged: (v) => setState(() => draft.operator = v),
        ),
        if (_yesNo.contains(draft.field))
          Choice(
            label: 'Value',
            value: draft.value,
            options: const {'true': 'Yes', 'false': 'No'},
            onChanged: (v) => setState(() => draft.value = v),
          )
        else
          Padding(
            padding: const EdgeInsets.only(top: 12),
            child: TextFormField(
              key: ValueKey(draft.field),
              initialValue: draft.value,
              decoration: const InputDecoration(labelText: 'Value'),
              onChanged: (v) => draft.value = v,
            ),
          ),
        if (_drafts.length > 1)
          TextButton(
            onPressed: () => setState(() => _drafts.removeAt(index)),
            child: const Text('Remove condition'),
          ),
      ],
    );
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: const Text('Create rule'),
      content: SizedBox(
        width: 400,
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              TextField(
                autofocus: true,
                maxLength: 60,
                decoration: const InputDecoration(labelText: 'Rule name'),
                onChanged: (v) => _name = v,
              ),
              Choice(
                label: 'Then',
                value: _action,
                options: const {
                  'REVIEW': 'Send to review',
                  'REJECT': 'Reject'
                },
                onChanged: (v) => setState(() => _action = v),
              ),
              for (var i = 0; i < _drafts.length; i++) _condition(i),
              if (_drafts.length < 5)
                TextButton.icon(
                  onPressed: () => setState(() => _drafts.add(_Draft())),
                  icon: const Icon(Icons.add),
                  label: const Text('Add condition'),
                ),
              if (_error != null) Text(_error!),
            ],
          ),
        ),
      ),
      actions: [
        TextButton(
            onPressed: () => Navigator.pop(context),
            child: const Text('Cancel')),
        FilledButton(
            onPressed: _busy ? null : _save, child: const Text('Save rule')),
      ],
    );
  }
}
