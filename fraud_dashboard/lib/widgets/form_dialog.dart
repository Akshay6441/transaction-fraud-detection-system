import 'package:flutter/material.dart';

/// Asks for text values. Returns null if cancelled. Fields whose label contains
/// "password" are hidden while typing.
Future<List<String>?> askFor(
  BuildContext context, {
  required String title,
  required List<String> labels,
  String action = 'Save',
}) {
  final values = List.filled(labels.length, '');
  return showDialog<List<String>>(
    context: context,
    builder: (context) => AlertDialog(
      title: Text(title),
      content: SizedBox(
        width: 360,
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              for (var i = 0; i < labels.length; i++)
                Padding(
                  padding: const EdgeInsets.only(top: 12),
                  child: TextField(
                    autofocus: i == 0,
                    obscureText: labels[i].toLowerCase().contains('password'),
                    decoration: InputDecoration(labelText: labels[i]),
                    onChanged: (v) => values[i] = v,
                  ),
                ),
            ],
          ),
        ),
      ),
      actions: [
        TextButton(
            onPressed: () => Navigator.pop(context),
            child: const Text('Cancel')),
        FilledButton(
            onPressed: () => Navigator.pop(context, values),
            child: Text(action)),
      ],
    ),
  );
}
