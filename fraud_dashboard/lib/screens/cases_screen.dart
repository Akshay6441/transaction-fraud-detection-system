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
  late Future<TxnPage> _result = _load();

  Future<TxnPage> _load() =>
      widget.api.search(status: _status, query: _query, page: _page);

  void _reload() {
    setState(() {
      _result = _load();
    });
  }

  Future<void> _open(Txn txn) async {
    await Navigator.of(context).push(MaterialPageRoute<void>(
      builder: (_) => CaseDetailScreen(api: widget.api, id: txn.id),
    ));
    if (mounted) _reload();
  }

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 8),
          child: TextField(
            decoration: const InputDecoration(
              prefixIcon: Icon(Icons.search),
              labelText: 'Search merchant or cardholder, then press Enter',
            ),
            onSubmitted: (text) {
              _query = text.trim();
              _page = 0;
              _reload();
            },
          ),
        ),
        Wrap(
          spacing: 8,
          runSpacing: 4,
          children: [
            for (final status in _filters)
              ChoiceChip(
                label: Text(status == null ? 'ALL' : statusLabel(status)),
                selected: _status == status,
                onSelected: (_) {
                  _status = status;
                  _page = 0;
                  _reload();
                },
              ),
          ],
        ),
        Expanded(
          child: AsyncView<TxnPage>(
            future: _result,
            onRetry: _reload,
            builder: _list,
          ),
        ),
      ],
    );
  }

  Widget _list(TxnPage result) {
    if (result.items.isEmpty) {
      return const Center(child: Text('No matching cases.'));
    }
    return Column(
      children: [
        Expanded(
          child: ListView.separated(
            padding: const EdgeInsets.all(8),
            itemCount: result.items.length,
            separatorBuilder: (_, __) => const Divider(height: 1),
            itemBuilder: (context, index) {
              final txn = result.items[index];
              return ListTile(
                title: Text(txn.merchantName),
                subtitle: Text('${txn.cardHolderName}  |  '
                    '${money(txn.amount, txn.currency)}\n${when(txn.createdAt)}'),
                isThreeLine: true,
                trailing: StatusStamp(txn.status),
                onTap: () => _open(txn),
              );
            },
          ),
        ),
        Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            IconButton(
              tooltip: 'Previous page',
              icon: const Icon(Icons.chevron_left),
              onPressed: result.page > 0
                  ? () {
                      _page = result.page - 1;
                      _reload();
                    }
                  : null,
            ),
            Text('Page ${result.page + 1} of ${result.totalPages} '
                '(${result.totalElements} cases)'),
            IconButton(
              tooltip: 'Next page',
              icon: const Icon(Icons.chevron_right),
              onPressed: result.page + 1 < result.totalPages
                  ? () {
                      _page = result.page + 1;
                      _reload();
                    }
                  : null,
            ),
          ],
        ),
      ],
    );
  }
}
