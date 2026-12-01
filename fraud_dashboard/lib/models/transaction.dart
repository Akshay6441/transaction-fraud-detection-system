import 'dart:convert';

class RuleHit {
  final String name;
  final String detail;
  const RuleHit(this.name, this.detail);
}

class RiskFactor {
  final String label;
  final double impact;
  const RiskFactor(this.label, this.impact);
}

class FraudRule {
  final String code;
  final String name;
  final String description;
  final bool enabled;
  final double threshold;
  final String? updatedBy;

  FraudRule.fromJson(Map<String, dynamic> json)
      : code = json['code'] as String,
        name = json['name'] as String,
        description = json['description'] as String,
        enabled = json['enabled'] as bool,
        threshold = (json['threshold'] as num).toDouble(),
        updatedBy = json['updatedBy'] as String?;
}

class AppUser {
  final String username;
  final String role;
  final bool enabled;

  AppUser.fromJson(Map<String, dynamic> json)
      : username = json['username'] as String,
        role = json['role'] as String,
        enabled = json['enabled'] as bool;
}

class AuditEntry {
  final DateTime? createdAt;
  final String actor;
  final String action;
  final String target;
  final String? detail;

  AuditEntry.fromJson(Map<String, dynamic> json)
      : createdAt =
            DateTime.tryParse(json['createdAt'] as String? ?? '')?.toLocal(),
        actor = json['actor'] as String,
        action = json['action'] as String,
        target = json['target'] as String,
        detail = json['detail'] as String?;
}

class AuditPage {
  final List<AuditEntry> items;
  final int page;
  final int totalPages;

  AuditPage.fromJson(Map<String, dynamic> json)
      : items = [
          for (final item in json['items'] as List)
            AuditEntry.fromJson(item as Map<String, dynamic>),
        ],
        page = json['page'] as int,
        totalPages = json['totalPages'] as int;
}

class ListItem {
  final int id;
  final String listType;
  final String subjectType;
  final String value;
  final String? reason;
  final String createdBy;

  ListItem.fromJson(Map<String, dynamic> json)
      : id = json['id'] as int,
        listType = json['listType'] as String,
        subjectType = json['subjectType'] as String,
        value = json['subjectValue'] as String,
        reason = json['reason'] as String?,
        createdBy = json['createdBy'] as String;
}

class CaseNote {
  final String author;
  final String note;
  final DateTime? createdAt;

  CaseNote.fromJson(Map<String, dynamic> json)
      : author = json['author'] as String,
        note = json['note'] as String,
        createdAt =
            DateTime.tryParse(json['createdAt'] as String? ?? '')?.toLocal();
}

class RulePreview {
  final int days;
  final int examined;
  final int currentFlagged;
  final int proposedFlagged;

  RulePreview.fromJson(Map<String, dynamic> json)
      : days = json['days'] as int,
        examined = json['examined'] as int,
        currentFlagged = json['currentFlagged'] as int,
        proposedFlagged = json['proposedFlagged'] as int;
}

class RuleCondition {
  final String field;
  final String operator;
  final String value;
  const RuleCondition(this.field, this.operator, this.value);

  Map<String, String> toJson() =>
      {'field': field, 'operator': operator, 'value': value};
}

class CustomRule {
  final int id;
  final String name;
  final String action;
  final bool enabled;
  final List<RuleCondition> conditions;

  CustomRule.fromJson(Map<String, dynamic> json)
      : id = json['id'] as int,
        name = json['name'] as String,
        action = json['action'] as String,
        enabled = json['enabled'] as bool,
        conditions = [
          for (final c in json['conditions'] as List)
            RuleCondition(c['field'] as String, c['operator'] as String,
                c['value'] as String),
        ];
}

class FraudAlert {
  final int id;
  final String transactionId;
  final String severity;
  final String message;
  final bool open;
  final DateTime? createdAt;

  FraudAlert.fromJson(Map<String, dynamic> json)
      : id = json['id'] as int,
        transactionId = json['transactionId'] as String,
        severity = json['severity'] as String,
        message = json['message'] as String,
        open = json['acknowledgedAt'] == null,
        createdAt =
            DateTime.tryParse(json['createdAt'] as String? ?? '')?.toLocal();
}

class AlertList {
  final int open;
  final List<FraudAlert> items;

  AlertList.fromJson(Map<String, dynamic> json)
      : open = json['open'] as int,
        items = [
          for (final item in json['items'] as List)
            FraudAlert.fromJson(item as Map<String, dynamic>),
        ];
}

class EvidenceItem {
  final int id;
  final String fileName;
  final int sizeBytes;
  final String uploadedBy;

  EvidenceItem.fromJson(Map<String, dynamic> json)
      : id = json['id'] as int,
        fileName = json['fileName'] as String,
        sizeBytes = json['sizeBytes'] as int,
        uploadedBy = json['uploadedBy'] as String;
}

class ScreeningName {
  final int id;
  final String name;
  final String source;

  ScreeningName.fromJson(Map<String, dynamic> json)
      : id = json['id'] as int,
        name = json['name'] as String,
        source = json['source'] as String;
}

class ModelStatus {
  final int fraudExamples;
  final int genuineExamples;
  /// False when the model service cannot be reached.
  final bool available;
  final bool retrained;
  final String? trainedAt;
  final int examplesUsed;

  ModelStatus.fromJson(Map<String, dynamic> json)
      : fraudExamples = json['fraudExamples'] as int,
        genuineExamples = json['genuineExamples'] as int,
        available = json['model'] != null,
        retrained = json['model']?['source'] == 'retrained',
        trainedAt = json['model']?['trained_at'] as String?,
        examplesUsed = (json['model']?['examples'] ?? 0) as int;
}

class Txn {
  final String? email;
  final String? phone;
  final String? ipAddress;
  final String? assignedTo;
  final String? customerId;
  final String? merchantCategory;
  final String? deviceId;
  final String? country;
  final String? decisionDetails;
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
      : email = json['email'] as String?,
        phone = json['phone'] as String?,
        ipAddress = json['ipAddress'] as String?,
        assignedTo = json['assignedTo'] as String?,
        customerId = json['customerId'] as String?,
        merchantCategory = json['merchantCategory'] as String?,
        deviceId = json['deviceId'] as String?,
        country = json['country'] as String?,
        decisionDetails = json['decisionDetails'] as String?,
        id = json['id'] as String,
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

  Map<String, dynamic> get _details => decisionDetails == null
      ? const {}
      : jsonDecode(decisionDetails!) as Map<String, dynamic>;

  List<RuleHit> get ruleHits => [
        for (final rule in (_details['rules'] as List?) ?? const [])
          RuleHit(rule['name'] as String, rule['detail'] as String),
      ];

  List<RiskFactor> get riskFactors => [
        for (final f in (_details['factors'] as List?) ?? const [])
          RiskFactor(f['label'] as String, (f['impact'] as num).toDouble()),
      ];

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
