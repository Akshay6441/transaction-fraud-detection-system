import 'dart:math';
import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../theme/desk_theme.dart';
import '../widgets/common.dart';

class DashboardScreen extends StatefulWidget {
  final ApiClient api;
  const DashboardScreen({super.key, required this.api});

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  late Future<Stats> _stats = widget.api.stats();

  @override
  Widget build(BuildContext context) {
    return AsyncView<Stats>(
      future: _stats,
      onRetry: () => setState(() {
        _stats = widget.api.stats();
      }),
      builder: (stats) => ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Wrap(
            spacing: 12,
            runSpacing: 12,
            children: [
              _card('Transactions', '${stats.total}'),
              _card('Awaiting review',
                  '${stats.byStatus['FLAGGED_FOR_REVIEW'] ?? 0}'),
              _card('Approved', '${stats.byStatus['APPROVED'] ?? 0}'),
              _card('Rejected', '${stats.byStatus['REJECTED'] ?? 0}'),
              _card('Pending', '${stats.byStatus['PENDING'] ?? 0}'),
              _card('Amount awaiting review',
                  NumberFormat('#,##0.00').format(stats.flaggedAmount)),
            ],
          ),
          const SizedBox(height: 24),
          Text('LAST 7 DAYS (UTC)', style: DeskType.display(size: 16)),
          Text('Dark: all transactions. Red: flagged.',
              style: DeskType.mono(size: 11, color: DeskColors.inkFaded)),
          const SizedBox(height: 12),
          SizedBox(height: 200, child: _chart(stats.days)),
          if (stats.total == 0)
            const Padding(
              padding: EdgeInsets.only(top: 12),
              child: Text('No transactions yet.'),
            ),
        ],
      ),
    );
  }

  Widget _card(String label, String value) => Container(
        width: 164,
        padding: const EdgeInsets.all(14),
        decoration: BoxDecoration(
          color: DeskColors.card,
          border: Border.all(color: DeskColors.rule),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            FittedBox(child: Text(value, style: DeskType.display(size: 26))),
            Text(label, style: DeskType.mono(size: 11)),
          ],
        ),
      );

  Widget _chart(List<DailyCount> days) {
    final peak = max(1, days.fold<int>(0, (m, d) => max(m, d.total)));
    Widget bar(int count, Color color) => Container(
        width: 12, height: 140 * count / peak, color: color);
    return Row(
      crossAxisAlignment: CrossAxisAlignment.end,
      children: [
        for (final day in days)
          Expanded(
            child: Tooltip(
              message: '${day.date}: ${day.total} total, ${day.flagged} flagged',
              child: Column(
                mainAxisAlignment: MainAxisAlignment.end,
                children: [
                  Text('${day.total}', style: DeskType.mono(size: 10)),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    crossAxisAlignment: CrossAxisAlignment.end,
                    children: [
                      bar(day.total, DeskColors.ink),
                      bar(day.flagged, DeskColors.stampRed),
                    ],
                  ),
                  Text(day.date.substring(5), style: DeskType.mono(size: 9)),
                ],
              ),
            ),
          ),
      ],
    );
  }
}
