import '../l10n/localization.dart';

enum GallerySort {
  takenNewest(true),
  takenOldest(true),
  addedNewest(true),
  addedOldest(true),
  nameAscending(false),
  nameDescending(false),
  sizeLargest(false),
  sizeSmallest(false);

  const GallerySort(this.isDate);
  String label(AppLocalizations text) => switch (this) {
    takenNewest => text.dateTakenNewestFirst,
    takenOldest => text.dateTakenOldestFirst,
    addedNewest => text.dateAddedNewestFirst,
    addedOldest => text.dateAddedOldestFirst,
    nameAscending => text.filenameAToZ,
    nameDescending => text.filenameZToA,
    sizeLargest => text.fileSizeLargestFirst,
    sizeSmallest => text.fileSizeSmallestFirst,
  };
  final bool isDate;
  bool get usesCaptureDate => this == takenNewest || this == takenOldest;
}

enum GalleryGrouping {
  none,
  day,
  month,
  year;

  String label(AppLocalizations text) => switch (this) {
    none => text.none,
    day => text.day,
    month => text.month,
    year => text.year,
  };
}
