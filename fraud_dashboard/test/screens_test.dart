import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:fraud_dashboard/screens/home_screen.dart';
import 'package:fraud_dashboard/screens/login_screen.dart';
import 'package:fraud_dashboard/services/api_client.dart';
import 'package:fraud_dashboard/theme/app_theme.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

final txn = {
  'id': '3f1c9a4e-0000-4000-8000-123456789012',
  'cardHolderName': 'A very long cardholder name that must be shortened',
  'merchantName': 'A very long merchant name that must also be shortened',
  'amount': 98765432.5,
  'currency': 'INR',
  'status': 'FLAGGED_FOR_REVIEW',
  'createdAt': '2026-01-01T10:00:00Z',
  'merchantCategory': 'CRYPTO',
  'riskScore': 0.83,
  'decisionReason': 'Triggered: High amount',
  'scoredAt': '2026-01-01T10:00:05Z',
  'decisionDetails': jsonEncode({
    'rules': [
      {'name': 'High amount', 'detail': 'Amount is above INR 50000'}
    ],
    'factors': [
      {'label': 'New device', 'impact': 1.4}
    ],
  }),
};

Object respond(String path) {
  if (path.endsWith('/auth/me')) {
    return {'username': 'admin', 'roles': ['ADMIN']};
  }
  if (path.endsWith('/stats')) {
    return {
      'total': 3,
      'byStatus': {
        'PENDING': 0, 'APPROVED': 2, 'REJECTED': 0, 'FLAGGED_FOR_REVIEW': 1
      },
      'flaggedAmount': 98765432.5,
      'lastSevenDays': [
        for (var d = 1; d <= 7; d++)
          {'date': '2026-01-0$d', 'total': d, 'flagged': 1}
      ],
    };
  }
  if (path.endsWith('/search')) {
    return {
      'items': [txn], 'page': 0, 'size': 10,
      'totalElements': 1, 'totalPages': 1
    };
  }
  if (path.endsWith('/rules')) {
    return [
      {
        'code': 'HIGH_AMOUNT', 'name': 'High amount',
        'description': 'Payment amount is above this value (INR)',
        'enabled': true, 'threshold': 50000
      }
    ];
  }
  return txn;
}

void main() {
  for (final size in const [Size(1440, 900), Size(390, 844)]) {
    testWidgets('every page lays out at ${size.width.toInt()} wide',
        (tester) async {
      tester.view.physicalSize = size;
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.reset);

      final api = ApiClient(
        username: 'admin',
        password: 'pw',
        client: MockClient((request) async => http.Response(
            jsonEncode(respond(request.url.path)), 200)),
      );
      await api.signIn();
      await tester.pumpWidget(MaterialApp(
        theme: buildAppTheme(Brightness.light),
        home: HomeScreen(api: api, onSignOut: () {}, onToggleTheme: () {}),
      ));
      await tester.pumpAndSettle();
      expect(find.text('Review queue'), findsOneWidget);

      for (final page in ['Cases', 'Rules', 'New payment']) {
        await tester.tap(find.text(page).first);
        await tester.pumpAndSettle();
        expect(tester.takeException(), isNull, reason: page);
      }

      await tester.tap(find.text('Cases').first);
      await tester.pumpAndSettle();
      await tester.tap(find.text(txn['merchantName']! as String));
      await tester.pumpAndSettle();
      expect(find.text('Why this decision'), findsOneWidget);
      expect(tester.takeException(), isNull);
    });

    testWidgets('sign-in page lays out at ${size.width.toInt()} wide',
        (tester) async {
      tester.view.physicalSize = size;
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.reset);

      await tester.pumpWidget(MaterialApp(
        theme: buildAppTheme(Brightness.light),
        home: LoginScreen(onSignedIn: (_) {}),
      ));
      await tester.pumpAndSettle();

      expect(find.text('Welcome back'), findsOneWidget);
      expect(tester.takeException(), isNull);
    });
  }
}
