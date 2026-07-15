import 'dart:math';
import 'package:flutter/material.dart';
import '../models/case_transaction.dart';
import '../theme/desk_theme.dart';
import '../widgets/case_card.dart';

class CaseBoardScreen extends StatefulWidget {
  const CaseBoardScreen({super.key});

  @override
  State<CaseBoardScreen> createState() => _CaseBoardScreenState();
}

class _CaseBoardScreenState extends State<CaseBoardScreen> {
  final List<CaseTransaction> _openCases = [];
  final Random _rng = Random();
  int _caseCounter = 0;

  void _pullNextCase() {
    setState(() {
      final tx = samplePool[_rng.nextInt(samplePool.length)];
      _caseCounter += 1;
      _openCases.insert(
        0,
        tx.withCaseId('${tx.caseId}-${_caseCounter.toString().padLeft(3, '0')}'),
      );
    });
  }

  @override
  void initState() {
    super.initState();
    _pullNextCase();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: DeskColors.paper,
      body: SafeArea(
        child: Column(
          children: [
            _buildHeader(),
            Expanded(
              child: _openCases.isEmpty
                  ? _buildEmptyState()
                  : ListView.builder(
                      padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
                      itemCount: _openCases.length,
                      itemBuilder: (context, index) {
                        final tx = _openCases[index];
                        return CaseCard(
                          key: ValueKey(tx.caseId),
                          tx: tx,
                          caseNumber: _openCases.length - index,
                        );
                      },
                    ),
            ),
          ],
        ),
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _pullNextCase,
        backgroundColor: DeskColors.ink,
        foregroundColor: DeskColors.paper,
        icon: const Icon(Icons.description_outlined),
        label: Text('PULL NEXT CASE', style: DeskType.mono(
          size: 12,
          weight: FontWeight.w700,
          color: DeskColors.paper,
        )),
      ),
    );
  }

  Widget _buildHeader() {
    return Container(
      padding: const EdgeInsets.fromLTRB(20, 18, 20, 16),
      decoration: const BoxDecoration(
        border: Border(bottom: BorderSide(color: DeskColors.ink, width: 2)),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.end,
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('THE FRAUD DESK', style: DeskType.display(size: 26)),
                const SizedBox(height: 2),
                Text(
                  'CASE LOG — LIVE MODEL FEED',
                  style: DeskType.mono(
                    size: 11,
                    weight: FontWeight.w600,
                    color: DeskColors.inkFaded,
                  ),
                ),
              ],
            ),
          ),
          Column(
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              Text(
                _openCases.length.toString().padLeft(3, '0'),
                style: DeskType.display(size: 26, color: DeskColors.brass),
              ),
              Text(
                'CASES OPEN',
                style: DeskType.mono(size: 9, color: DeskColors.inkFaded),
              ),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildEmptyState() {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(32),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.inbox_outlined, size: 40, color: DeskColors.inkFaded),
            const SizedBox(height: 12),
            Text(
              'THE DESK IS CLEAR.\nPULL A CASE TO BEGIN REVIEW.',
              textAlign: TextAlign.center,
              style: DeskType.mono(size: 12, color: DeskColors.inkFaded),
            ),
          ],
        ),
      ),
    );
  }
}