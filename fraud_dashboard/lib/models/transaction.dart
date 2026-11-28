class Txn {
  final String id;
  final String cardHolderName;
  final String merchantName;
  final double amount;
  final String currency;
  final String status;
  final DateTime? createdAt;
  final String? createdBy;
  final double? riskScore;
  final String? decisionSource;
  final String? decisionReason;
  final DateTime? scoredAt;
  final String? reviewedBy;
  final String? reviewNote;
  final DateTime? reviewedAt;

  Txn.fromJson(Map<String, dynamic> json)
      : id = json['id'] as String,
        cardHolderName = json['cardHolderName'] as String,
        merchantName = json['merchantName'] as String,
        amount = (json['amount'] as num).toDouble(),
        currency = json['currency'] as String,
        status = json['status'] as String,
        createdAt = _date(json['createdAt']),
        createdBy = json['createdBy'] as String?,
        riskScore = (json['riskScore'] as num?)?.toDouble(),
        decisionSource = json['decisionSource'] as String?,
        decisionReason = json['decisionReason'] as String?,
        scoredAt = _date(json['scoredAt']),
        reviewedBy = json['reviewedBy'] as String?,
        reviewNote = json['reviewNote'] as String?,
        reviewedAt = _date(json['reviewedAt']);

  bool get needsReview => status == 'FLAGGED_FOR_REVIEW';

  static DateTime? _date(Object? value) =>
      value == null ? null : DateTime.parse(value as String).toLocal();
}

class TxnPage {
  final List<Txn> items;
  final int page;
  final int totalElements;
  final int totalPages;

  TxnPage.fromJson(Map<String, dynamic> json)
      : items = (json['items'] as List)
            .map((e) => Txn.fromJson(e as Map<String, dynamic>))
            .toList(),
        page = json['page'] as int,
        totalElements = json['totalElements'] as int,
        totalPages = json['totalPages'] as int;
}

class DailyCount {
  final String date;
  final int total;
  final int flagged;

  DailyCount.fromJson(Map<String, dynamic> json)
      : date = json['date'] as String,
        total = json['total'] as int,
        flagged = json['flagged'] as int;
}

class Stats {
  final int total;
  final Map<String, int> byStatus;
  final double flaggedAmount;
  final List<DailyCount> days;

  Stats.fromJson(Map<String, dynamic> json)
      : total = json['total'] as int,
        byStatus = Map<String, int>.from(json['byStatus'] as Map),
        flaggedAmount = (json['flaggedAmount'] as num).toDouble(),
        days = (json['lastSevenDays'] as List)
            .map((e) => DailyCount.fromJson(e as Map<String, dynamic>))
            .toList();
}
