import 'dart:ui';

/// Tracks only a deliberate downward pull that began with a single pointer.
class VaultPull {
  static const threshold = 112.0;
  final Set<int> _pointers = <int>{};
  Offset? _origin;

  void down(int pointer, Offset position, {required bool eligible}) {
    _pointers.add(pointer);
    _origin = _pointers.length == 1 && eligible ? position : null;
  }

  void move(int pointer, Offset position) {
    final start = _origin;
    if (start == null || !_pointers.contains(pointer)) return;
    final delta = position - start;
    if (delta.dx.abs() > 56 || delta.dy < -18) _origin = null;
  }

  bool up(int pointer, Offset position, {required bool eligible}) {
    final start = _origin;
    final single = _pointers.length == 1 && _pointers.contains(pointer);
    cancel(pointer);
    if (start == null || !single || !eligible) return false;
    final delta = position - start;
    return delta.dy >= threshold &&
        delta.dx.abs() <= 56 &&
        delta.dy > delta.dx.abs() * 1.6;
  }

  void reset() {
    _pointers.clear();
    _origin = null;
  }

  void cancel(int pointer) {
    _pointers.remove(pointer);
    _origin = null;
  }
}
