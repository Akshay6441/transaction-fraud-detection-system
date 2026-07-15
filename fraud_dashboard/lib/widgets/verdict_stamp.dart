import 'package:flutter/material.dart';
import '../theme/desk_theme.dart';

class VerdictStamp extends StatefulWidget {
  final bool isFraud;
  final double probability;

  const VerdictStamp({
    super.key,
    required this.isFraud,
    required this.probability,
  });

  @override
  State<VerdictStamp> createState() => _VerdictStampState();
}

class _VerdictStampState extends State<VerdictStamp>
    with SingleTickerProviderStateMixin {
  late final AnimationController _controller;
  late final Animation<double> _scale;
  late final Animation<double> _opacity;

  @override
  void initState() {
    super.initState();
    _controller = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 260),
    );
    _scale = TweenSequence<double>([
      TweenSequenceItem(
        tween: Tween(begin: 2.2, end: 0.92)
            .chain(CurveTween(curve: Curves.easeOut)),
        weight: 70,
      ),
      TweenSequenceItem(
        tween: Tween(begin: 0.92, end: 1.0)
            .chain(CurveTween(curve: Curves.easeOut)),
        weight: 30,
      ),
    ]).animate(_controller);
    _opacity = CurvedAnimation(
      parent: _controller,
      curve: const Interval(0.0, 0.4, curve: Curves.easeIn),
    );
    _controller.forward();
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final color = widget.isFraud ? DeskColors.stampRed : DeskColors.stampGreen;
    final label = widget.isFraud ? 'FLAGGED' : 'CLEARED';
    final tilt = widget.isFraud ? -0.09 : 0.07;

    return AnimatedBuilder(
      animation: _controller,
      builder: (context, child) {
        return Opacity(
          opacity: _opacity.value,
          child: Transform.rotate(
            angle: tilt,
            child: Transform.scale(scale: _scale.value, child: child),
          ),
        );
      },
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
        decoration: BoxDecoration(
          border: Border.all(color: color, width: 3),
          borderRadius: BorderRadius.circular(4),
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              margin: const EdgeInsets.only(bottom: 2),
              padding: const EdgeInsets.symmetric(horizontal: 4),
              decoration: BoxDecoration(
                border: Border.all(color: color.withValues(alpha: 0.55), width: 1),
              ),
              child: Text(
                label,
                style: DeskType.display(size: 18, color: color),
              ),
            ),
            Text(
              '${(widget.probability * 100).toStringAsFixed(1)}% CONF.',
              style: DeskType.mono(
                size: 10,
                weight: FontWeight.w600,
                color: color.withValues(alpha: 0.85),
              ),
            ),
          ],
        ),
      ),
    );
  }
}