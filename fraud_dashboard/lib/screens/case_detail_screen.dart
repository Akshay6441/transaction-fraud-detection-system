import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../theme/desk_theme.dart';
import '../widgets/common.dart';

class CaseDetailScreen extends StatefulWidget {
  final ApiClient api;
  final String id;
  const CaseDetailScreen({super.key, required this.api, required this.id});

  @override
  State<CaseDetailScreen> createState() => _CaseDetailScreenState();
}

class _CaseDetailScreenState extends State<CaseDetailScreen> {
  final _note = TextEditingController();
  late Future<Txn> _txn = widget.api.get(widget.id);
  bool _busy = false;

  @override
  void dispose() {
    _note.dispose();
    super.dispose();
  }

  void _reload() {
    setState(() {
      _txn = widget.api.get(widget.id);
    });
  }

  Future<void> _decide(String decision) async {
    setState(() => _busy = true);
    try {
      await widget.api.review(widget.id, decision, _note.text.trim());
    } on ApiException catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context)
            .showSnackBar(SnackBar(content: Text(e.message)));
      }
    }
    if (!mounted) return;
    _busy = false;
    _reload();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Case detail'),
        actions: [
          IconButton(
              tooltip: 'Refresh',
              icon: const Icon(Icons.refresh),
              onPressed: _reload),
        ],
      ),
      body: AsyncView<Txn>(future: _txn, onRetry: _reload, builder: _detail),
    );
  }

  Widget _detail(Txn txn) {
    final score = txn.riskScore;
    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 640),
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            Align(
                alignment: Alignment.centerLeft,
                child: StatusStamp(txn.status)),
            const SizedBox(height: 12),
            Text(txn.merchantName, style: DeskType.display(size: 24)),
            Text(money(txn.amount, txn.currency),
                style: DeskType.display(size: 20, color: DeskColors.brass)),
            Text('Cardholder: ${txn.cardHolderName}'),
            SelectableText('ID: ${txn.id}'),
            const Divider(height: 32),
            Text(score == null
                ? 'Model risk score: not scored'
                : 'Model risk score: ${(score * 100).toStringAsFixed(1)}%'),
            if (score != null) LinearProgressIndicator(value: score),
            Text('Reason: ${txn.decisionReason ?? 'Waiting for fraud check'}'),
            const Divider(height: 32),
            Text('HISTORY', style: DeskType.display(size: 16)),
            _event('Created by ${txn.createdBy ?? 'unknown'}', txn.createdAt),
            if (txn.scoredAt != null)
              _event(
                  'Automated check (${txn.decisionSource == 'RULE' ? 'rule' : 'model and rule'})',
                  txn.scoredAt),
            if (txn.reviewedBy != null)
              _event(
                  '${txn.status} by ${txn.reviewedBy}'
                  '${txn.reviewNote == null ? '' : ': ${txn.reviewNote}'}',
                  txn.reviewedAt),
            if (txn.needsReview) ...[
              const Divider(height: 32),
              TextField(
                controller: _note,
                maxLength: 500,
                decoration:
                    const InputDecoration(labelText: 'Review note (optional)'),
              ),
              Row(
                children: [
                  Expanded(
                    child: FilledButton(
                      style: FilledButton.styleFrom(
                          backgroundColor: DeskColors.stampGreen),
                      onPressed: _busy ? null : () => _decide('APPROVED'),
                      child: const Text('Approve'),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: FilledButton(
                      style: FilledButton.styleFrom(
                          backgroundColor: DeskColors.stampRed),
                      onPressed: _busy ? null : () => _decide('REJECTED'),
                      child: const Text('Reject'),
                    ),
                  ),
                ],
              ),
            ],
          ],
        ),
      ),
    );
  }

  Widget _event(String title, DateTime? time) => ListTile(
        contentPadding: EdgeInsets.zero,
        leading: const Icon(Icons.circle, size: 10),
        title: Text(title),
        subtitle: Text(when(time)),
      );
}
