import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import '../theme/desk_theme.dart';

String money(double amount, String currency) =>
    '$currency ${NumberFormat('#,##0.00').format(amount)}';

String when(DateTime? time) =>
    time == null ? '-' : DateFormat('d MMM yyyy, HH:mm').format(time);

String statusLabel(String status) => switch (status) {
      'FLAGGED_FOR_REVIEW' => 'FLAGGED',
      _ => status,
    };

class StatusStamp extends StatelessWidget {
  final String status;
  const StatusStamp(this.status, {super.key});

  @override
  Widget build(BuildContext context) {
    final color = switch (status) {
      'APPROVED' => DeskColors.stampGreen,
      'PENDING' => DeskColors.inkFaded,
      _ => DeskColors.stampRed,
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      decoration: BoxDecoration(border: Border.all(color: color, width: 2)),
      child: Text(statusLabel(status),
          style: DeskType.mono(size: 11, weight: FontWeight.w700, color: color)),
    );
  }
}

/// Shows loading, error (with retry) or the loaded content.
class AsyncView<T> extends StatelessWidget {
  final Future<T> future;
  final VoidCallback onRetry;
  final Widget Function(T data) builder;

  const AsyncView({
    super.key,
    required this.future,
    required this.onRetry,
    required this.builder,
  });

  @override
  Widget build(BuildContext context) {
    return FutureBuilder<T>(
      future: future,
      builder: (context, snapshot) {
        if (snapshot.connectionState != ConnectionState.done) {
          return const Center(child: CircularProgressIndicator());
        }
        if (snapshot.hasError) {
          return Center(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Text('${snapshot.error}', textAlign: TextAlign.center),
                const SizedBox(height: 12),
                OutlinedButton(onPressed: onRetry, child: const Text('Retry')),
              ],
            ),
          );
        }
        return builder(snapshot.data as T);
      },
    );
  }
}
