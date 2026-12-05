import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/media/gallery_client.dart';
import 'package:nuvia/media/gallery_selection.dart';

MediaIdentity source(String uri, {int generation = 1}) => (
  uri: uri,
  added: 1,
  generation: generation,
);

void main() {
  final first = source('first');
  final second = source('second');
  final unrelated = source('unrelated');
  late GallerySelection selection;
  late GalleryVaultTransfer transfer;

  setUp(() {
    selection = GallerySelection()..addAll([first, second, unrelated]);
    transfer = GalleryVaultTransfer(42, 'vaultMove', [first, second]);
  });

  Map<String, Object> receipt({
    int request = 42,
    String operation = 'vaultMove',
    String status = 'complete',
    List<String> confirmed = const [],
    List<String> unavailable = const [],
  }) => {
    'request': request,
    'operation': operation,
    'status': status,
    'confirmed': confirmed,
    'unavailable': unavailable,
  };

  test('a confirmed move clears the batch and leaves unrelated selection', () {
    transfer.reconcile(
      selection,
      receipt(confirmed: ['first', 'second', 'unrelated']),
    );
    expect(selection.batch(3), [unrelated]);
  });

  test('partial and cancelled moves apply only known effects', () {
    transfer.reconcile(
      selection,
      receipt(status: 'cancelled', confirmed: ['first']),
    );
    expect(selection.batch(3), [second, unrelated]);
  });

  test('declined consent leaves the originating selection available', () {
    transfer.reconcile(selection, receipt(status: 'declined'));
    expect(selection.batch(3), [first, second, unrelated]);
  });

  test(
    'an uncertain move may reconcile an independently observed bin item',
    () {
      transfer.reconcile(
        selection,
        receipt(status: 'unknown', unavailable: ['second']),
      );
      expect(selection.batch(3), [first, unrelated]);
    },
  );

  test('a copy clears only confirmed copy selection', () {
    final copy = GalleryVaultTransfer(42, 'vault', [first, second]);
    copy.reconcile(
      selection,
      receipt(
        operation: 'vault',
        confirmed: ['first'],
        unavailable: ['second'],
      ),
    );
    expect(selection.batch(3), [second, unrelated]);
  });

  test(
    'unrelated, duplicate and stale identity results cannot clear a selection',
    () {
      transfer.reconcile(selection, receipt(request: 41, confirmed: ['first']));
      transfer.reconcile(
        selection,
        receipt(operation: 'vault', confirmed: ['first']),
      );
      expect(selection.batch(3), [first, second, unrelated]);
      final replacement = source('first', generation: 2);
      selection.addAll([replacement]);
      transfer.reconcile(selection, receipt(confirmed: ['first', 'second']));
      selection.addAll([second]);
      transfer.reconcile(selection, receipt(confirmed: ['first', 'second']));
      expect(selection.batch(3), [replacement, unrelated, second]);
    },
  );
}
