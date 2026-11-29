import 'dart:math';
import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../theme/app_theme.dart';
import '../widgets/common.dart';
import 'case_detail_screen.dart';

class DashboardScreen extends StatefulWidget {
  final ApiClient api;
  final VoidCallback onViewCases;
  const DashboardScreen(
      {super.key, required this.api, required this.onViewCases});

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  late Future<(Stats, TxnPage)> _data = _load();

  Future<(Stats, TxnPage)> _load() => (
        widget.api.stats(),
        widget.api.search(status: 'FLAGGED_FOR_REVIEW'),
      ).wait;

  void _reload() => setState(() {
        _data = _load();
      });

  Future<void> _open(Txn txn) async {
    await Navigator.of(context).push(MaterialPageRoute<void>(
      builder: (_) => CaseDetailScreen(api: widget.api, id: txn.id),
    ));
    if (mounted) _reload();
  }

  @override
  Widget build(BuildContext context) {
    return AsyncView<(Stats, TxnPage)>(
      future: _data,
      onRetry: _reload,
      builder: (data) {
        final (stats, queue) = data;
        int count(String status) => stats.byStatus[status] ?? 0;
        return PageBody(
          title: 'Overview',
          subtitle: 'Payment risk at a glance',
          children: [
            _cards([
              _Kpi('Payments', '${stats.total}', Icons.payments_outlined,
                  AppColors.brand),
              _Kpi('Needs review', '${count('FLAGGED_FOR_REVIEW')}',
                  Icons.flag_outlined, AppColors.warning),
              _Kpi('Value at risk', money(stats.flaggedAmount),
                  Icons.account_balance_wallet_outlined, AppColors.danger),
              _Kpi('Approved', '${count('APPROVED')}',
                  Icons.check_circle_outline, AppColors.success),
            ]),
            const SizedBox(height: 16),
            LayoutBuilder(builder: (context, box) {
              final trend =
                  Panel(title: 'Last 7 days (UTC)', child: _Trend(stats.days));
              final mix = Panel(title: 'Status mix', child: _mix(stats));
              if (box.maxWidth < 760) return Column(children: [trend, mix]);
              return Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(flex: 3, child: trend),
                  const SizedBox(width: 16),
                  Expanded(flex: 2, child: mix),
                ],
              );
            }),
            Panel(
              title: 'Review queue',
              child: Column(
                children: [
                  if (queue.items.isEmpty)
                    const Padding(
                      padding: EdgeInsets.all(16),
                      child: Text('Nothing is waiting for review.'),
                    ),
                  for (final txn in queue.items.take(5))
                    TxnTile(txn: txn, onTap: () => _open(txn)),
                  TextButton(
                    onPressed: widget.onViewCases,
                    child: const Text('View all cases'),
                  ),
                ],
              ),
            ),
          ],
        );
      },
    );
  }

  Widget _cards(List<_Kpi> cards) => LayoutBuilder(builder: (context, box) {
        final columns = box.maxWidth >= 900 ? 4 : (box.maxWidth >= 480 ? 2 : 1);
        final width = (box.maxWidth - 16 * (columns - 1)) / columns;
        return Wrap(
          spacing: 16,
          children: [
            for (final card in cards) SizedBox(width: width, child: card),
          ],
        );
      });

  Widget _mix(Stats stats) => Column(
        children: [
          for (final entry in stats.byStatus.entries)
            Padding(
              padding: const EdgeInsets.only(bottom: 14),
              child: Column(
                children: [
                  Row(children: [
                    Expanded(child: Text(statusLabel(entry.key))),
                    Text('${entry.value}',
                        style: const TextStyle(fontWeight: FontWeight.w700)),
                  ]),
                  const SizedBox(height: 6),
                  LinearProgressIndicator(
                    value: stats.total == 0 ? 0 : entry.value / stats.total,
                    minHeight: 8,
                    borderRadius: BorderRadius.circular(8),
                    color: statusColor(entry.key),
                  ),
                ],
              ),
            ),
        ],
      );
}

class _Kpi extends StatelessWidget {
  final String label;
  final String value;
  final IconData icon;
  final Color color;
  const _Kpi(this.label, this.value, this.icon, this.color);

  @override
  Widget build(BuildContext context) {
    return Panel(
      child: Row(
        children: [
          Container(
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              color: color.withValues(alpha: 0.12),
              borderRadius: BorderRadius.circular(12),
            ),
            child: Icon(icon, color: color),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                FittedBox(
                  fit: BoxFit.scaleDown,
                  child: Text(value,
                      style: const TextStyle(
                          fontSize: 22, fontWeight: FontWeight.w800)),
                ),
                Text(label, maxLines: 1, overflow: TextOverflow.ellipsis),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _Trend extends StatelessWidget {
  final List<DailyCount> days;
  const _Trend(this.days);

  @override
  Widget build(BuildContext context) {
    final peak = max(1, days.fold<int>(0, (m, d) => max(m, d.total)));
    Widget bar(int count, Color color) => Flexible(
          child: Container(
            width: 14,
            height: 130 * count / peak + 2,
            margin: const EdgeInsets.symmetric(horizontal: 1),
            decoration: BoxDecoration(
              color: color,
              borderRadius:
                  const BorderRadius.vertical(top: Radius.circular(5)),
            ),
          ),
        );
    Widget legend(Color color, String text) => Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.circle, size: 10, color: color),
            const SizedBox(width: 6),
            Text(text),
          ],
        );
    return Column(
      children: [
        SizedBox(
          height: 175,
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              for (final day in days)
                Expanded(
                  child: Tooltip(
                    message:
                        '${day.date}: ${day.total} total, ${day.flagged} flagged',
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: [
                        Row(
                          mainAxisAlignment: MainAxisAlignment.center,
                          crossAxisAlignment: CrossAxisAlignment.end,
                          children: [
                            bar(day.total, AppColors.brand),
                            bar(day.flagged, AppColors.warning),
                          ],
                        ),
                        const SizedBox(height: 6),
                        FittedBox(
                          fit: BoxFit.scaleDown,
                          child: Text(day.date.substring(5),
                              style: const TextStyle(fontSize: 11)),
                        ),
                      ],
                    ),
                  ),
                ),
            ],
          ),
        ),
        const SizedBox(height: 12),
        Wrap(spacing: 20, children: [
          legend(AppColors.brand, 'All payments'),
          legend(AppColors.warning, 'Flagged'),
        ]),
      ],
    );
  }
}
