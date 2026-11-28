import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import '../models/case_transaction.dart';
import '../services/fraud_api.dart';
import '../theme/desk_theme.dart';
import 'verdict_stamp.dart';

enum CaseStatus { pending, resolved, error }

class CaseCard extends StatefulWidget {
  final CaseTransaction tx;
  final int caseNumber;

  const CaseCard({super.key, required this.tx, required this.caseNumber});

  @override
  State<CaseCard> createState() => _CaseCardState();
}

class _CaseCardState extends State<CaseCard> {
  CaseStatus _status = CaseStatus.pending;
  ScoreResult? _result;
  String? _error;

  @override
  void initState() {
    super.initState();
    _submitToDesk();
  }

  void _retry() {
    setState(() {
      _status = CaseStatus.pending;
      _error = null;
    });
    _submitToDesk();
  }

  Future<void> _submitToDesk() async {
    try {
      final result = await FraudApi.score(widget.tx);
      if (!mounted) return;
      setState(() {
        _result = result;
        _status = CaseStatus.resolved;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = e.toString();
        _status = CaseStatus.error;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final currency = NumberFormat.currency(symbol: '\$');

    return Container(
      margin: const EdgeInsets.symmetric(vertical: 8),
      decoration: BoxDecoration(
        color: DeskColors.card,
        border: Border.all(color: DeskColors.rule, width: 1),
        boxShadow: const [
          BoxShadow(
            color: Color(0x22000000),
            offset: Offset(3, 4),
            blurRadius: 0,
          ),
        ],
      ),
      child: Stack(
        children: [
          Positioned(
            left: 0,
            top: 14,
            child: Container(
              width: 6,
              height: 28,
              color: DeskColors.brass,
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 16, 16, 16),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'CASE ${widget.tx.caseId}',
                        style: DeskType.display(size: 16),
                      ),
                      const SizedBox(height: 6),
                      Text(
                        'AMOUNT   ${currency.format(widget.tx.amount)}',
                        style: DeskType.mono(size: 12.5),
                      ),
                      Text(
                        'T+${widget.tx.time.toStringAsFixed(0)}s FROM WINDOW START',
                        style: DeskType.mono(
                          size: 11,
                          color: DeskColors.inkFaded,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Text(
                        'FILE No. ${widget.caseNumber.toString().padLeft(4, '0')}',
                        style: DeskType.mono(
                          size: 10,
                          color: DeskColors.inkFaded,
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 12),
                SizedBox(
                  width: 108,
                  child: Center(child: _buildVerdictArea()),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildVerdictArea() {
    switch (_status) {
      case CaseStatus.pending:
        return Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const SizedBox(
              width: 20,
              height: 20,
              child: CircularProgressIndicator(
                strokeWidth: 2,
                color: DeskColors.brass,
              ),
            ),
            const SizedBox(height: 6),
            Text('UNDER REVIEW', style: DeskType.mono(size: 9)),
          ],
        );
      case CaseStatus.resolved:
        return VerdictStamp(
          isFraud: _result!.isFraud,
          probability: _result!.fraudProbability,
        );
      case CaseStatus.error:
        return Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Icon(Icons.error_outline, color: DeskColors.stampRed, size: 20),
            const SizedBox(height: 4),
            Text(
              'DESK OFFLINE',
              textAlign: TextAlign.center,
              style: DeskType.mono(size: 9, color: DeskColors.stampRed),
            ),
            Tooltip(
              message: _error ?? '',
              child: TextButton(
                onPressed: _retry,
                child: Text('RETRY', style: DeskType.mono(size: 10)),
              ),
            ),
          ],
        );
    }
  }
}