import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../widgets/common.dart';

class AuditScreen extends StatefulWidget {
  final ApiClient api;
  const AuditScreen({super.key, required this.api});

  @override
  State<AuditScreen> createState() => _AuditScreenState();
}

class _AuditScreenState extends State<AuditScreen> {
  int _page = 0;
  late Future<AuditPage> _result = widget.api.audit();

  void _go(int page) => setState(() {
        _page = page;
        _result = widget.api.audit(page: page);
      });

  @override
  Widget build(BuildContext context) {
    return PageBody(
      title: 'Audit log',
      subtitle: 'Who did what, newest first',
      children: [
        AsyncView<AuditPage>(
          future: _result,
          onRetry: () => _go(_page),
          builder: (result) => Panel(
            child: Column(
              children: [
                if (result.items.isEmpty) const Text('Nothing recorded yet.'),
                for (final entry in result.items)
                  ListTile(
                    contentPadding: EdgeInsets.zero,
                    title: Text('${entry.actor}: ${titleCase(entry.action)}'),
                    subtitle: Text([
                      when(entry.createdAt),
                      entry.target,
                      if (entry.detail != null) entry.detail!,
                    ].join(' \u00B7 ')),
                  ),
                Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    IconButton(
                      tooltip: 'Newer',
                      icon: const Icon(Icons.chevron_left),
                      onPressed:
                          result.page > 0 ? () => _go(result.page - 1) : null,
                    ),
                    Text('Page ${result.page + 1}'),
                    IconButton(
                      tooltip: 'Older',
                      icon: const Icon(Icons.chevron_right),
                      onPressed: result.page + 1 < result.totalPages
                          ? () => _go(result.page + 1)
                          : null,
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}
