/// Data model for a single transaction case sent to the fraud scoring desk.
///
/// [features] must contain exactly 28 entries keyed V1–V28 (PCA components
/// from the Credit Card Fraud Detection dataset). [toApiPayload] assembles
/// the full payload expected by the /score endpoint.
class CaseTransaction {
  final String caseId;
  final double time;
  final double amount;
  final Map<String, double> features;

  const CaseTransaction({
    required this.caseId,
    required this.time,
    required this.amount,
    required this.features,
  });

  /// Serialises to the flat JSON object expected by the FastAPI /score route.
  /// Field order matches the feature_order list in app.py:
  ///   Time, V1–V28, Amount
  Map<String, dynamic> toApiPayload() {
    return <String, dynamic>{
      'Time': time,
      for (int i = 1; i <= 28; i++) 'V$i': features['V$i'] ?? 0.0,
      'Amount': amount,
    };
  }

  /// Model inputs without the amount, as the transaction API expects them.
  Map<String, dynamic> toFeatures() => toApiPayload()..remove('Amount');

  /// Returns a copy with a different [caseId] — used by the board screen
  /// when generating unique case numbers from the sample pool.
  CaseTransaction withCaseId(String newId) => CaseTransaction(
        caseId: newId,
        time: time,
        amount: amount,
        features: features,
      );
}

/// Convenience helper: turns a positional list of 28 PCA values into the
/// V1–V28 feature map. Throws [ArgumentError] early rather than silently
/// sending a malformed payload to the API.
Map<String, double> _v(List<double> values) {
  if (values.length != 28) {
    throw ArgumentError(
      'Feature vector must have exactly 28 values, got ${values.length}',
    );
  }
  return {for (var i = 0; i < 28; i++) 'V${i + 1}': values[i]};
}

/// Demo cases in the ULB Credit Card Fraud Detection feature format.
/// CF-1001 / CF-1002 carry full-precision values in the dataset's style.
/// CF-1003 to CF-1005 are rounded, illustrative values, not verified rows.
/// CF-1001 / CF-1003 / CF-1005 are meant to look legitimate and
/// CF-1002 / CF-1004 suspicious; the model decides the actual verdict.
final List<CaseTransaction> samplePool = [
  CaseTransaction(
    caseId: 'CF-1001',
    time: 68.0,
    amount: 2.69,
    features: _v([
      1.15693906521199, 0.0372151171834976, 0.556799036120114,
      0.519506543569017, -0.47975387242074, -0.352713751231664,
      -0.222486535919933, 0.158242439405977, 0.0112517233737559,
      0.105583808549274, 1.61209937075746, 0.354492949815164,
      -1.43453627828567, 0.796994975493623, 0.745106379600413,
      0.222868280835633, -0.229198749153177, -0.364808594625195,
      -0.254104653277162, -0.221851585086154, -0.182661585534005,
      -0.612267726276609, 0.1973046499394, 0.174882516093158,
      0.0324965433024755, 0.099479911401087, -0.0268157912881385,
      0.0041986330049439,
    ]),
  ),
  CaseTransaction(
    caseId: 'CF-1002',
    time: 406.0,
    // Amount is legitimately 0.00 in this dataset row — some fraud attempts
    // are zero-value authorisation probes.
    amount: 0.0,
    features: _v([
      -2.3122265423263, 1.95199201064158, -1.60985073229769,
      3.9979055875468, -0.522187864667764, -1.42654531920595,
      -2.53738730624579, 1.39165724829804, -2.77008927719433,
      -2.77227214465915, 3.20203320709635, -2.89990738849473,
      -0.595221881324605, -4.28925378244217, 0.389724120274487,
      -1.14074717980657, -2.83005567450437, -0.0168224681808257,
      0.416955705037907, 0.126910559061474, 0.517232370861764,
      -0.0350493686052974, -0.465211076182388, 0.320198198514526,
      0.0445191674731724, 0.177839798284401, 0.261145002567677,
      -0.143275874698919,
    ]),
  ),
  CaseTransaction(
    caseId: 'CF-1003',
    time: 1240.0,
    amount: 84.50,
    features: _v([
      0.98, -0.15, 0.62, 0.34, -0.28, -0.19, -0.11, 0.09, 0.05, 0.12,
      0.88, 0.21, -0.71, 0.41, 0.39, 0.14, -0.18, -0.22, -0.16, -0.13,
      -0.09, -0.31, 0.11, 0.09, 0.02, 0.06, -0.02, 0.01,
    ]),
  ),
  CaseTransaction(
    caseId: 'CF-1004',
    time: 2087.0,
    amount: 512.30,
    features: _v([
      -1.92, 1.61, -1.31, 3.21, -0.44, -1.15, -2.02, 1.09, -2.21,
      -2.19, 2.58, -2.31, -0.48, -3.41, 0.31, -0.91, -2.24, -0.02,
      0.34, 0.11, 0.42, -0.03, -0.38, 0.26, 0.04, 0.14, 0.21, -0.11,
    ]),
  ),
  CaseTransaction(
    caseId: 'CF-1005',
    time: 3355.0,
    amount: 19.99,
    features: _v([
      1.05, 0.02, 0.48, 0.44, -0.41, -0.29, -0.19, 0.13, 0.01, 0.09,
      1.38, 0.29, -1.21, 0.68, 0.63, 0.19, -0.19, -0.31, -0.21, -0.19,
      -0.15, -0.51, 0.16, 0.15, 0.02, 0.08, -0.02, 0.003,
    ]),
  ),
];
