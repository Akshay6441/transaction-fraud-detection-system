import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../theme/app_theme.dart';
import '../widgets/common.dart';
import '../widgets/notes_panel.dart';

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

  void _reload() => setState(() {
        _txn = widget.api.get(widget.id);
      });

  Future<void> _decide(String decision) async {
    setState(() => _busy = true);
    try {
      await widget.api.review(widget.id, decision, _note.text.trim());
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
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
    return PageBody(
      title: money(txn.amount),
      subtitle: '${txn.merchantName} \u00B7 ${txn.cardHolderName}',
      children: [
        Align(alignment: Alignment.centerLeft, child: StatusChip(txn.status)),
        const SizedBox(height: 16),
        LayoutBuilder(builder: (context, box) {
          final left = Column(children: [
            _why(txn),
            if (txn.needsReview) _review(),
            NotesPanel(api: widget.api, id: widget.id),
          ]);
          final right = Column(children: [
            _risk(txn),
            _facts(txn),
            _history(txn),
          ]);
          if (box.maxWidth < 760) {
            return Column(children: [_risk(txn), left, _facts(txn), _history(txn)]);
          }
          return Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Expanded(flex: 3, child: left),
              const SizedBox(width: 16),
              Expanded(flex: 2, child: right),
            ],
          );
        }),
      ],
    );
  }

  Widget _risk(Txn txn) {
    final score = txn.riskScore;
    final color = score == null
        ? AppColors.neutral
        : score >= 0.5
            ? AppColors.danger
            : score >= 0.25
                ? AppColors.warning
                : AppColors.success;
    return Panel(
      title: 'Model risk score',
      child: Center(
        child: score == null
            ? const Text('Not scored')
            : SizedBox(
                width: 140,
                height: 140,
                child: Stack(
                  fit: StackFit.expand,
                  children: [
                    CircularProgressIndicator(
                      value: score,
                      strokeWidth: 12,
                      color: color,
                      backgroundColor: color.withValues(alpha: 0.15),
                    ),
                    Center(
                      child: Text('${(score * 100).toStringAsFixed(0)}%',
                          style: TextStyle(
                              fontSize: 28,
                              fontWeight: FontWeight.w800,
                              color: color)),
                    ),
                  ],
                ),
              ),
      ),
    );
  }

  Widget _why(Txn txn) {
    final factors = txn.riskFactors;
    final top = factors.fold<double>(0, (m, f) => f.impact > m ? f.impact : m);
    return Panel(
      title: 'Why this decision',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(txn.decisionReason ?? 'Waiting for the fraud check'),
          for (final hit in txn.ruleHits)
            ListTile(
              contentPadding: EdgeInsets.zero,
              leading: const Icon(Icons.warning_amber_rounded,
                  color: AppColors.warning),
              title: Text(hit.name),
              subtitle: Text(hit.detail),
            ),
          if (factors.isNotEmpty) ...[
            const SizedBox(height: 12),
            const Text('What raised the model score',
                style: TextStyle(fontWeight: FontWeight.w700)),
            for (final factor in factors)
              Padding(
                padding: const EdgeInsets.only(top: 10),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(factor.label),
                    const SizedBox(height: 4),
                    LinearProgressIndicator(
                      value: top == 0 ? 0 : factor.impact / top,
                      minHeight: 7,
                      borderRadius: BorderRadius.circular(8),
                    ),
                  ],
                ),
              ),
          ],
        ],
      ),
    );
  }

  Widget _review() => Panel(
        title: 'Your decision',
        child: Column(
          children: [
            TextField(
              controller: _note,
              maxLength: 500,
              maxLines: 2,
              decoration:
                  const InputDecoration(labelText: 'Review note (optional)'),
            ),
            Row(
              children: [
                Expanded(
                  child: FilledButton(
                    style: FilledButton.styleFrom(
                        backgroundColor: AppColors.success),
                    onPressed: _busy ? null : () => _decide('APPROVED'),
                    child: const Text('Approve'),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: FilledButton(
                    style: FilledButton.styleFrom(
                        backgroundColor: AppColors.danger),
                    onPressed: _busy ? null : () => _decide('REJECTED'),
                    child: const Text('Reject'),
                  ),
                ),
              ],
            ),
          ],
        ),
      );

  Widget _facts(Txn txn) {
    Widget row(String label, String? value) => Padding(
          padding: const EdgeInsets.only(bottom: 8),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Expanded(flex: 2, child: Text(label)),
              Expanded(
                flex: 3,
                child: SelectableText(value ?? '-',
                    textAlign: TextAlign.end,
                    style: const TextStyle(fontWeight: FontWeight.w600)),
              ),
            ],
          ),
        );
    return Panel(
      title: 'Payment details',
      child: Column(children: [
        row('Customer', txn.customerId),
        row('Category', titleCase(txn.merchantCategory ?? '')),
        row('Country', txn.country),
        row('Device', txn.deviceId),
        row('Reference', txn.id),
      ]),
    );
  }

  Widget _history(Txn txn) {
    Widget event(String title, DateTime? time) => ListTile(
          contentPadding: EdgeInsets.zero,
          leading: const Icon(Icons.circle, size: 10, color: AppColors.brand),
          title: Text(title),
          subtitle: Text(when(time)),
        );
    return Panel(
      title: 'History',
      child: Column(children: [
        event('Created by ${txn.createdBy ?? 'unknown'}', txn.createdAt),
        if (txn.scoredAt != null) event('Automated check', txn.scoredAt),
        if (txn.reviewedBy != null)
          event(
              '${titleCase(txn.status)} by ${txn.reviewedBy}'
              '${txn.reviewNote == null ? '' : ': ${txn.reviewNote}'}',
              txn.reviewedAt),
      ]),
    );
  }
}
