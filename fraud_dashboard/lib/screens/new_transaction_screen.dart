import 'package:flutter/material.dart';
import '../models/case_transaction.dart';
import '../services/api_client.dart';
import '../widgets/common.dart';
import 'case_detail_screen.dart';

class NewTransactionScreen extends StatefulWidget {
  final ApiClient api;
  const NewTransactionScreen({super.key, required this.api});

  @override
  State<NewTransactionScreen> createState() => _NewTransactionScreenState();
}

class _NewTransactionScreenState extends State<NewTransactionScreen> {
  final _form = GlobalKey<FormState>();
  final _holder = TextEditingController();
  final _merchant = TextEditingController();
  final _amount = TextEditingController();
  final _currency = TextEditingController(text: 'INR');
  CaseTransaction? _sample;
  bool _busy = false;

  @override
  void dispose() {
    _holder.dispose();
    _merchant.dispose();
    _amount.dispose();
    _currency.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!_form.currentState!.validate()) return;
    setState(() => _busy = true);
    try {
      final created = await widget.api.create({
        'cardHolderName': _holder.text.trim(),
        'merchantName': _merchant.text.trim(),
        'amount': double.parse(_amount.text.trim()),
        'currency': _currency.text.trim().toUpperCase(),
        if (_sample != null) 'features': _sample!.toFeatures(),
      });
      if (!mounted) return;
      await Navigator.of(context).push(MaterialPageRoute<void>(
        builder: (_) => CaseDetailScreen(api: widget.api, id: created.id),
      ));
    } on ApiException catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context)
            .showSnackBar(SnackBar(content: Text(e.message)));
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  String? _required(String? value) =>
      value == null || value.trim().isEmpty ? 'Required' : null;

  @override
  Widget build(BuildContext context) {
    return Form(
      key: _form,
      child: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 480),
          child: ListView(
            padding: const EdgeInsets.all(16),
            children: [
              TextFormField(
                  controller: _holder,
                  validator: _required,
                  decoration:
                      const InputDecoration(labelText: 'Cardholder name')),
              TextFormField(
                  controller: _merchant,
                  validator: _required,
                  decoration:
                      const InputDecoration(labelText: 'Merchant name')),
              TextFormField(
                controller: _amount,
                keyboardType:
                    const TextInputType.numberWithOptions(decimal: true),
                decoration: const InputDecoration(labelText: 'Amount'),
                validator: (v) => (double.tryParse(v?.trim() ?? '') ?? 0) > 0
                    ? null
                    : 'Enter an amount above 0',
              ),
              TextFormField(
                  controller: _currency,
                  validator: _required,
                  decoration: const InputDecoration(labelText: 'Currency')),
              const SizedBox(height: 16),
              const Text('Demo model inputs'),
              DropdownButton<CaseTransaction?>(
                isExpanded: true,
                value: _sample,
                items: [
                  const DropdownMenuItem(
                      value: null, child: Text('None (amount rule only)')),
                  for (final sample in samplePool)
                    DropdownMenuItem(
                      value: sample,
                      child: Text('${sample.caseId} '
                          '(original amount ${money(sample.amount, '')})'),
                    ),
                ],
                onChanged: (value) => setState(() => _sample = value),
              ),
              const SizedBox(height: 20),
              FilledButton(
                onPressed: _busy ? null : _submit,
                child: Text(_busy ? 'Sending...' : 'Create transaction'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
