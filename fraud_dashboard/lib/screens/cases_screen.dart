import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../widgets/common.dart';
import 'case_detail_screen.dart';

class CasesScreen extends StatefulWidget {
  final ApiClient api;
  const CasesScreen({super.key, required this.api});

  @override
  State<CasesScreen> createState() => _CasesScreenState();
}

class _CasesScreenState extends State<CasesScreen> {
  static const _filters = <String?>[
    'FLAGGED_FOR_REVIEW',
    'PENDING',
    'APPROVED',
    'REJECTED',
    null,
  ];

  String? _status = 'FLAGGED_FOR_REVIEW';
  String _query = '';
  int _page = 0;
  bool _mine = false;
  late Future<TxnPage> _result = _load();

  Future<TxnPage> _load() => widget.api
      .search(status: _status, query: _query, page: _page, mine: _mine);

  void _reload() => setState(() {
        _result = _load();
      });

  Future<void> _open(Txn txn) async {
    await Navigator.of(context).push(MaterialPageRoute<void>(
      builder: (_) => CaseDetailScreen(api: widget.api, id: txn.id),
    ));
    if (mounted) _reload();
  }

  @override
  Widget build(BuildContext context) {
    return PageBody(
      title: 'Cases',
      subtitle: 'Search payments and decide flagged ones',
      children: [
        TextField(
          decoration: const InputDecoration(
            prefixIcon: Icon(Icons.search),
            hintText: 'Search merchant or cardholder, then press Enter',
          ),
          onSubmitted: (text) {
            _query = text.trim();
            _page = 0;
            _reload();
          },
        ),
        const SizedBox(height: 12),
        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: [
            FilterChip(
              label: const Text('Assigned to me'),
              selected: _mine,
              onSelected: (on) {
                _mine = on;
                _page = 0;
                _reload();
              },
            ),
            for (final status in _filters)
              ChoiceChip(
                label: Text(status == null ? 'All' : statusLabel(status)),
                selected: _status == status,
                onSelected: (_) {
                  _status = status;
                  _page = 0;
                  _reload();
                },
              ),
          ],
        ),
        const SizedBox(height: 16),
        AsyncView<TxnPage>(
            future: _result, onRetry: _reload, builder: _list),
      ],
    );
  }

  Widget _list(TxnPage result) {
    if (result.items.isEmpty) {
      return const Panel(child: Text('No matching cases.'));
    }
    VoidCallback? go(int page) => page >= 0 && page < result.totalPages
        ? () {
            _page = page;
            _reload();
          }
        : null;
    return Panel(
      child: Column(
        children: [
          for (final txn in result.items) ...[
            TxnTile(txn: txn, onTap: () => _open(txn)),
            const Divider(height: 1),
          ],
          const SizedBox(height: 8),
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              IconButton(
                tooltip: 'Previous page',
                icon: const Icon(Icons.chevron_left),
                onPressed: go(result.page - 1),
              ),
              Flexible(
                child: Text('Page ${result.page + 1} of ${result.totalPages} '
                    '(${result.totalElements})'),
              ),
              IconButton(
                tooltip: 'Next page',
                icon: const Icon(Icons.chevron_right),
                onPressed: go(result.page + 1),
              ),
            ],
          ),
        ],
      ),
    );
  }
}
