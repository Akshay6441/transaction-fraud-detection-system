import 'dart:convert';
import 'package:http/http.dart' as http;
import '../models/case_transaction.dart';

class ScoreResult {
  final double fraudProbability;
  final bool isFraud;

  ScoreResult({required this.fraudProbability, required this.isFraud});

  factory ScoreResult.fromJson(Map<String, dynamic> json) {
    return ScoreResult(
      fraudProbability: (json['fraud_probability'] as num).toDouble(),
      isFraud: json['is_fraud'] as bool,
    );
  }
}

class FraudApiException implements Exception {
  final String message;
  FraudApiException(this.message);
  @override
  String toString() => message;
}

class FraudApi {
  /// Override with: flutter run --dart-define=FRAUD_API_URL=http://localhost:8000
  static const String baseUrl = String.fromEnvironment(
    'FRAUD_API_URL',
    defaultValue:
        'https://0fearpzjm2.execute-api.us-east-1.amazonaws.com/prod',
  );

  static Future<ScoreResult> score(CaseTransaction tx) async {
    final uri = Uri.parse('$baseUrl/score');
    try {
      final response = await http
          .post(
            uri,
            headers: {'Content-Type': 'application/json'},
            body: jsonEncode(tx.toApiPayload()),
          )
          .timeout(const Duration(seconds: 15));

      if (response.statusCode != 200) {
        throw FraudApiException(
          'Desk API returned ${response.statusCode}: ${response.body}',
        );
      }
      return ScoreResult.fromJson(jsonDecode(response.body));
    } on FraudApiException {
      rethrow;
    } catch (e) {
      throw FraudApiException('Could not reach the fraud desk API: $e');
    }
  }
}