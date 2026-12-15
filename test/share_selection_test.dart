import 'package:flutter_test/flutter_test.dart';
import 'package:nuvia/media/gallery_selection.dart';

void main() {
  for (final files in ['jpg', 'mp4', 'gif', 'webp', 'jpg mp4 gif webp']) {
    test('share handoff clears only the originating selection ($files)', () {
      final selection = GallerySelection();
      final batch =
          files
              .split(' ')
              .map(
                (ext) => (
                  uri: 'content://media/example.$ext',
                  added: 1,
                  generation: 2,
                ),
              )
              .toList();
      selection.addAll(batch);
      final first = selection.revision;
      for (final status in ['cancelled', 'sanitizeFailed', 'failed']) {
        expect(selection.finishShare(first, status, 0), isFalse);
        expect(selection.count, batch.length);
      }
      selection.clear();
      selection.addAll(batch);
      expect(selection.finishShare(first, 'shared', batch.length), isFalse);
      final next = selection.revision;
      expect(selection.finishShare(next, 'shared', batch.length), isTrue);
      expect(selection.isEmpty, isTrue);
      expect(selection.finishShare(next, 'shared', batch.length), isFalse);
    });
  }
}
