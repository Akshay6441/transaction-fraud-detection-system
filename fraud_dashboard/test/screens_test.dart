import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:fraud_dashboard/screens/home_screen.dart';
import 'package:fraud_dashboard/screens/login_screen.dart';
import 'package:fraud_dashboard/services/api_client.dart';
import 'package:fraud_dashboard/services/sso_service.dart';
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
  if (path.endsWith('/users')) {
    return [
      {'username': 'admin', 'role': 'ADMIN', 'enabled': true},
      {
        'username': 'a-very-long-username-that-must-be-shortened-here',
        'role': 'ANALYST',
        'enabled': false
      },
    ];
  }
  if (path.endsWith('/audit')) {
    return {
      'items': [
        {
          'createdAt': '2026-01-01T10:00:00Z',
          'actor': 'admin',
          'action': 'USER_CREATED',
          'target': 'a-very-long-username-that-must-be-shortened-here',
          'detail': 'Role ANALYST'
        }
      ],
      'page': 0, 'size': 20, 'totalElements': 1, 'totalPages': 1
    };
  }
  if (path.endsWith('/lists')) {
    return [
      {
        'id': 1,
        'listType': 'BLOCK',
        'subjectType': 'DEVICE',
        'subjectValue': 'a-very-long-device-identifier-that-must-be-shortened',
        'reason': 'Reported stolen',
        'createdBy': 'admin'
      }
    ];
  }
  if (path.endsWith('/notes')) {
    return [
      {
        'author': 'analyst',
        'note': 'Called the customer',
        'createdAt': '2026-01-01T10:00:00Z'
      }
    ];
  }
  if (path.endsWith('/preview')) {
    return {
      'days': 30,
      'examined': 12,
      'currentFlagged': 1,
      'proposedFlagged': 4
    };
  }
  if (path.endsWith('/custom-rules')) {
    return [
      {
        'id': 1,
        'name': 'A very long custom rule name that has to wrap on a phone',
        'action': 'REJECT',
        'enabled': true,
        'createdBy': 'admin',
        'conditions': [
          {'field': 'AMOUNT', 'operator': 'GT', 'value': '1000'},
          {'field': 'MERCHANT', 'operator': 'CONTAINS', 'value': 'coin'},
        ]
      }
    ];
  }
  if (path.endsWith('/alerts')) {
    return {
      'open': 3,
      'items': [
        {
          'id': 1,
          'transactionId': txn['id'],
          'severity': 'HIGH',
          'message': 'INR 98765432 at a very long merchant name. Triggered: High amount',
          'createdAt': '2026-01-01T10:00:00Z',
        }
      ]
    };
  }
  if (path.endsWith('/evidence')) {
    return [
      {
        'id': 1,
        'fileName': 'a-very-long-evidence-file-name-that-must-be-shortened.pdf',
        'sizeBytes': 20480,
        'uploadedBy': 'analyst'
      }
    ];
  }
  if (path.endsWith('/sanctions')) {
    return [
      {'id': 1, 'name': 'ivan example petrov', 'source': 'SAMPLE'}
    ];
  }
  if (path.endsWith('/model')) {
    return {
      'fraudExamples': 12,
      'genuineExamples': 30,
      'model': {
        'source': 'retrained',
        'trained_at': '2026-01-01T10:00:00+00:00',
        'examples': 42
      }
    };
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

      Future<void> open(String page) async {
        // Narrow screens keep the menu in a drawer.
        if (size.width < 860) {
          await tester.tap(find.byTooltip('Open navigation menu'));
          await tester.pumpAndSettle();
        }
        await tester.tap(find.widgetWithText(ListTile, page));
        await tester.pumpAndSettle();
        expect(tester.takeException(), isNull, reason: page);
      }

      for (final page in [
        'Alerts', 'Cases', 'Rules', 'Lists', 'Screening', 'Model', 'New payment', 'Users', 'Audit log',
        'Cases'
      ]) {
        await open(page);
      }

      await open('Rules');
      await tester.ensureVisible(find.text('Create rule'));
      await tester.tap(find.text('Create rule'));
      await tester.pumpAndSettle();
      expect(find.text('Save rule'), findsOneWidget);
      expect(tester.takeException(), isNull);
      await tester.tap(find.text('Cancel'));
      await tester.pumpAndSettle();
      await tester.ensureVisible(find.byType(ActionChip).first);
      await tester.pumpAndSettle();
      await tester.tap(find.byType(ActionChip).first);
      await tester.pumpAndSettle();
      await tester.tap(find.text('Preview effect'));
      await tester.pumpAndSettle();
      expect(find.textContaining('would flag 4'), findsOneWidget);
      expect(tester.takeException(), isNull);
      await tester.tap(find.text('Cancel'));
      await tester.pumpAndSettle();

      await open('Cases');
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
        home: LoginScreen(
          onSignedIn: (_) {},
          sso: SsoService(
            page: Uri.parse('http://localhost:5000/'),
            client: MockClient(
                (_) async => http.Response('{"enabled":true}', 200)),
          ),
        ),
      ));
      await tester.pumpAndSettle();

      expect(find.text('Welcome back'), findsOneWidget);
      expect(find.text('Sign in with company account'), findsOneWidget);
      expect(tester.takeException(), isNull);
    });
  }
}
