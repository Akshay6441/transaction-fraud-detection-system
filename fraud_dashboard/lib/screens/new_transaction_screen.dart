import 'package:flutter/material.dart';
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
  static const _categories = [
    'GROCERY', 'FOOD', 'FASHION', 'OTHER', 'TRAVEL', 'ELECTRONICS',
    'GAMBLING', 'CRYPTO',
  ];
  static const _countries = ['IN', 'US', 'GB', 'AE', 'SG'];

  final _form = GlobalKey<FormState>();
  final _holder = TextEditingController();
  final _merchant = TextEditingController();
  final _amount = TextEditingController();
  final _device = TextEditingController();
  final _email = TextEditingController();
  final _phone = TextEditingController();
  final _ip = TextEditingController();
  String _category = 'GROCERY';
  String _country = 'IN';
  bool _busy = false;

  @override
  void dispose() {
    for (final c in [
      _holder,
      _merchant,
      _amount,
      _device,
      _email,
      _phone,
      _ip
    ]) {
      c.dispose();
    }
    super.dispose();
  }

  void _preset(String holder, String merchant, String amount, String category,
      String country, String device) {
    setState(() {
      _holder.text = holder;
      _merchant.text = merchant;
      _amount.text = amount;
      _device.text = device;
      final risky = device.startsWith('unknown');
      _email.text = risky ? 'quick@mailinator.com' : '';
      _phone.text = risky ? '+919999999999' : '';
      _ip.text = '';
      _category = category;
      _country = country;
    });
  }

  Future<void> _submit() async {
    if (!_form.currentState!.validate()) return;
    setState(() => _busy = true);
    try {
      final created = await widget.api.create({
        'cardHolderName': _holder.text.trim(),
        'merchantName': _merchant.text.trim(),
        'amount': double.parse(_amount.text.trim()),
        'currency': 'INR',
        'merchantCategory': _category,
        'country': _country,
        if (_device.text.trim().isNotEmpty) 'deviceId': _device.text.trim(),
        if (_email.text.trim().isNotEmpty) 'email': _email.text.trim(),
        if (_phone.text.trim().isNotEmpty) 'phone': _phone.text.trim(),
        if (_ip.text.trim().isNotEmpty) 'ipAddress': _ip.text.trim(),
      });
      if (!mounted) return;
      await Navigator.of(context).push(MaterialPageRoute<void>(
        builder: (_) => CaseDetailScreen(api: widget.api, id: created.id),
      ));
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  String? _required(String? value) =>
      value == null || value.trim().isEmpty ? 'Required' : null;

  Widget _field(TextEditingController controller, String label,
          {String? Function(String?)? validator, TextInputType? type}) =>
      Padding(
        padding: const EdgeInsets.only(bottom: 14),
        child: TextFormField(
          controller: controller,
          validator: validator,
          keyboardType: type,
          decoration: InputDecoration(labelText: label),
        ),
      );

  Widget _choice(String label, String value, List<String> options,
          ValueChanged<String> onChanged) =>
      Padding(
        padding: const EdgeInsets.only(bottom: 14),
        child: InputDecorator(
          decoration: InputDecoration(labelText: label),
          child: DropdownButtonHideUnderline(
            child: DropdownButton<String>(
              value: value,
              isExpanded: true,
              isDense: true,
              items: [
                for (final option in options)
                  DropdownMenuItem(
                    value: option,
                    child: Text(
                        option.length == 2 ? option : titleCase(option)),
                  ),
              ],
              onChanged: (v) => setState(() => onChanged(v!)),
            ),
          ),
        ),
      );

  @override
  Widget build(BuildContext context) {
    return PageBody(
      title: 'New payment',
      subtitle: 'Send a test payment through the fraud checks',
      children: [
        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: [
            ActionChip(
              label: const Text('Example: everyday'),
              onPressed: () => _preset('Asha Rao', 'Fresh Mart', '850',
                  'GROCERY', 'IN', 'asha-phone'),
            ),
            ActionChip(
              label: const Text('Example: large'),
              onPressed: () => _preset('Asha Rao', 'Gadget Hub', '75000',
                  'ELECTRONICS', 'IN', 'asha-phone'),
            ),
            ActionChip(
              label: const Text('Example: suspicious'),
              onPressed: () => _preset('Asha Rao', 'Coin Exchange', '45000',
                  'CRYPTO', 'US', 'unknown-laptop'),
            ),
          ],
        ),
        const SizedBox(height: 16),
        Panel(
          child: Form(
            key: _form,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                _field(_holder, 'Cardholder name', validator: _required),
                _field(_merchant, 'Merchant name', validator: _required),
                _field(
                  _amount,
                  'Amount (INR)',
                  type: const TextInputType.numberWithOptions(decimal: true),
                  validator: (v) =>
                      (double.tryParse(v?.trim() ?? '') ?? 0) > 0
                          ? null
                          : 'Enter an amount above 0',
                ),
                _choice('Category', _category, _categories,
                    (v) => _category = v),
                _choice('Country', _country, _countries, (v) => _country = v),
                _field(_device, 'Device ID (optional)'),
                _field(_email, 'Email (optional)',
                    type: TextInputType.emailAddress),
                _field(_phone, 'Phone (optional)', type: TextInputType.phone),
                _field(_ip, 'IP address (optional)'),
                FilledButton(
                  style: FilledButton.styleFrom(
                      padding: const EdgeInsets.symmetric(vertical: 18)),
                  onPressed: _busy ? null : _submit,
                  child: Text(_busy ? 'Sending...' : 'Create payment'),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}
