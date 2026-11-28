import 'package:flutter_test/flutter_test.dart';
import 'package:fraud_dashboard/models/case_transaction.dart';

void main() {
  test('every sample case sends the 30 features the API expects', () {
    final expected = <String>[
      'Time',
      for (int i = 1; i <= 28; i++) 'V$i',
      'Amount',
    ];
    for (final tx in samplePool) {
      expect(tx.toApiPayload().keys.toList(), expected);
    }
  });

  test('withCaseId changes only the case id', () {
    final original = samplePool.first;
    final copy = original.withCaseId('CF-X');
    expect(copy.caseId, 'CF-X');
    expect(copy.toApiPayload(), original.toApiPayload());
  });
}
