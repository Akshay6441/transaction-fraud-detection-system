import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../theme/app_theme.dart';
import '../widgets/common.dart';
import 'case_detail_screen.dart';

class AlertsScreen extends StatefulWidget {
  final ApiClient api;

  /// Called after alerts change, so the menu count can be refreshed.
  final VoidCallback onChanged;
  const AlertsScreen({super.key, required this.api, required this.onChanged});

  @override
  State<AlertsScreen> createState() => _AlertsScreenState();
}

class _AlertsScreenState extends State<AlertsScreen> {
  bool _all = false;
  late Future<AlertList> _alerts = widget.api.alerts();

  void _reload() => setState(() {
        _alerts = widget.api.alerts(all: _all);
      });

  Future<void> _run(Future<void> Function() change) async {
    try {
      await change();
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
    if (!mounted) return;
    _reload();
    widget.onChanged();
  }

  Future<void> _open(FraudAlert alert) async {
    await Navigator.of(context).push(MaterialPageRoute<void>(
      builder: (_) =>
          CaseDetailScreen(api: widget.api, id: alert.transactionId),
    ));
    if (mounted) _reload();
  }

  @override
  Widget build(BuildContext context) {
    return PageBody(
      title: 'Alerts',
      subtitle: 'Payments that were flagged or rejected',
      children: [
        Wrap(
          spacing: 12,
          runSpacing: 8,
          children: [
            FilterChip(
              label: const Text('Show read alerts'),
              selected: _all,
              onSelected: (on) {
                _all = on;
                _reload();
              },
            ),
            TextButton(
              onPressed: () => _run(widget.api.acknowledgeAllAlerts),
              child: const Text('Mark all read'),
            ),
          ],
        ),
        const SizedBox(height: 16),
        AsyncView<AlertList>(
          future: _alerts,
          onRetry: _reload,
          builder: (list) => Panel(
            child: Column(
              children: [
                if (list.items.isEmpty) const Text('No alerts to show.'),
                for (final alert in list.items)
                  ListTile(
                    contentPadding: EdgeInsets.zero,
                    leading: Icon(
                      Icons.notifications_active_outlined,
                      color: alert.severity == 'HIGH'
                          ? AppColors.danger
                          : AppColors.warning,
                    ),
                    title: Text(alert.message,
                        maxLines: 3, overflow: TextOverflow.ellipsis),
                    subtitle: Text(
                        '${titleCase(alert.severity)} \u00B7 ${when(alert.createdAt)}'),
                    onTap: () => _open(alert),
                    trailing: alert.open
                        ? IconButton(
                            tooltip: 'Mark read',
                            icon: const Icon(Icons.done),
                            onPressed: () => _run(
                                () => widget.api.acknowledgeAlert(alert.id)),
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
